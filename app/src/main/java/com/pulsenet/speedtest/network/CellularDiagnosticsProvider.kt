package com.pulsenet.speedtest.network

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.telephony.CellIdentityGsm
import android.telephony.CellIdentityLte
import android.telephony.CellIdentityNr
import android.telephony.CellIdentityWcdma
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthGsm
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.CellSignalStrengthWcdma
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.pulsenet.speedtest.data.CellularInfo
import com.pulsenet.speedtest.data.SignalQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * API-safe, one-shot Cellular Radio & Tower diagnostics reader running strictly on Dispatchers.IO.
 * Handles Dual-SIM active data subscriptions, Bangladesh carriers (MCC 470), 5G NR / 4G+ / 4G / 3G / 2G,
 * API 30+ bands with EARFCN/NRARFCN fallback, signal ratings, Cell ID / PCI / TAC, and strict LTE Timing Advance distance.
 */
object CellularDiagnosticsProvider {

    private const val UNAVAILABLE_INT = Int.MAX_VALUE
    private const val UNAVAILABLE_LONG = Long.MAX_VALUE

    private val bdCarrierByMccMnc = mapOf(
        "470-01" to "Grameenphone",
        "470-02" to "Robi",
        "470-03" to "Banglalink",
        "470-04" to "Teletalk",
        "470-05" to "Citycell",
        "470-06" to "Airtel",
        "470-07" to "Airtel",
        "470-09" to "Banglalink"
    )

    @SuppressLint("MissingPermission")
    suspend fun read(
        context: Context,
        isCellularActive: Boolean
    ): CellularInfo = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val baseTm = appCtx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return@withContext CellularInfo(isAvailable = false, isCellularActive = isCellularActive)

        val hasPhoneState = ContextCompat.checkSelfPermission(
            appCtx,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        val hasLocation = ContextCompat.checkSelfPermission(
            appCtx,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val locationEnabled = lm != null && LocationManagerCompat.isLocationEnabled(lm)

        // Resolve active data subscription safely for Dual-SIM devices
        val dataSubId = runCatching {
            SubscriptionManager.getDefaultDataSubscriptionId()
        }.getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)

        val tm = if (dataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            runCatching { baseTm.createForSubscriptionId(dataSubId) }.getOrDefault(baseTm)
        } else {
            baseTm
        }

        var simSlotLabel = ""
        var subCarrierFallback = ""
        if (hasPhoneState && dataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            runCatching {
                val sm = appCtx.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                val subInfo = sm?.getActiveSubscriptionInfo(dataSubId)
                if (subInfo != null) {
                    if (subInfo.simSlotIndex >= 0) simSlotLabel = "SIM ${subInfo.simSlotIndex + 1}"
                    subCarrierFallback = subInfo.carrierName?.toString().orEmpty()
                }
            }
        }

        val rawOpCode = runCatching { tm.networkOperator }.getOrNull().orEmpty()
            .ifBlank { runCatching { tm.simOperator }.getOrNull().orEmpty() }
        var mccMnc = formatMccMnc(rawOpCode)

        val rawOpName = runCatching { tm.networkOperatorName }.getOrNull().orEmpty()
            .ifBlank { subCarrierFallback }
            .ifBlank { runCatching { tm.simOperatorName }.getOrNull().orEmpty() }

        // Read live data network type (API 24+, requires READ_PHONE_STATE on API 30+)
        val dataNetType = if (hasPhoneState || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            runCatching { tm.dataNetworkType }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)
        } else {
            TelephonyManager.NETWORK_TYPE_UNKNOWN
        }

        // One-shot DisplayInfo read (API 31+, zero background polling) for 4G+ / CA and 5G NSA
        val displayOverride = if (hasPhoneState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            readDisplayOverrideOnce(tm)
        } else {
            0
        }

        // Fetch fresh CellInfo when Location permission + Location toggle are available
        val cellInfoList: List<CellInfo> = if (hasLocation && locationEnabled) {
            fetchAllCellInfo(tm)
        } else {
            emptyList()
        }

        val registeredCells = cellInfoList.filter { it.isRegistered }
        val primaryCell = pickPrimaryCell(registeredCells, dataNetType, displayOverride)
        val hasSecondaryLte = registeredCells.count { it is CellInfoLte } > 1
        val hasRegisteredNr = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            registeredCells.any { it is CellInfoNr }

        // Determine network generation & CA flag
        val (networkGen, shortGen, isCa) = resolveNetworkGeneration(
            dataNetType = dataNetType,
            displayOverride = displayOverride,
            primaryCell = primaryCell,
            hasSecondaryLte = hasSecondaryLte,
            hasRegisteredNr = hasRegisteredNr
        )

        var bandDisplay = if (hasLocation && locationEnabled) "Hidden by modem" else "—"
        var bandBandwidthMhz: Int? = null
        var channelLabel = "EARFCN"
        var channelNumber: Int? = null
        var primarySignalLabel = "RSRP"
        var primarySignalDbm: Int? = null
        var secondarySignalLabel = "RSRQ"
        var secondarySignalDb: Int? = null
        var sinrLabel = "SINR"
        var sinrDb: Double? = null
        var signalQuality = SignalQuality.UNKNOWN
        var cellIdLabel = "Cell ID"
        var cellIdDisplay = "—"
        var pciLabel = "PCI"
        var pciDisplay = "—"
        var tacLabel = "TAC"
        var tacDisplay = "—"
        var timingAdvance: Int? = null
        var estimatedDistanceMeters: Int? = null

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && primaryCell is CellInfoNr -> {
                val id = primaryCell.cellIdentity as? CellIdentityNr
                val sig = primaryCell.cellSignalStrength as? CellSignalStrengthNr
                if (id != null) {
                    if (mccMnc == "—") {
                        val cellOp = "${id.mccString.orEmpty()}${id.mncString.orEmpty()}"
                        mccMnc = formatMccMnc(cellOp)
                    }
                    channelLabel = "NRARFCN"
                    val nrarfcn = id.nrarfcn.takeIf { it != UNAVAILABLE_INT && it > 0 }
                    channelNumber = nrarfcn
                    bandDisplay = resolveNrBand(id, nrarfcn)

                    cellIdLabel = "NCI"
                    val nci = id.nci.takeIf { it != UNAVAILABLE_LONG && it > 0L }
                    cellIdDisplay = nci?.toString() ?: "—"

                    pciLabel = "PCI"
                    pciDisplay = id.pci.takeIf { it != UNAVAILABLE_INT && it >= 0 }?.toString() ?: "—"

                    tacLabel = "TAC"
                    tacDisplay = id.tac.takeIf { it != UNAVAILABLE_INT && it > 0 }?.toString() ?: "—"
                }
                if (sig != null) {
                    primarySignalLabel = "SS-RSRP"
                    val rsrp = sig.ssRsrp.takeIf { it != UNAVAILABLE_INT && it in -156..-31 }
                        ?: sig.csiRsrp.takeIf { it != UNAVAILABLE_INT && it in -156..-31 }
                        ?: sig.dbm.takeIf { it != UNAVAILABLE_INT && it in -156..-31 }
                    primarySignalDbm = rsrp

                    secondarySignalLabel = "SS-RSRQ"
                    secondarySignalDb = sig.ssRsrq.takeIf { it != UNAVAILABLE_INT && it in -43..20 }
                        ?: sig.csiRsrq.takeIf { it != UNAVAILABLE_INT && it in -43..20 }

                    sinrLabel = "SS-SINR"
                    val rawSinr = sig.ssSinr.takeIf { it != UNAVAILABLE_INT && it in -23..40 }
                        ?: sig.csiSinr.takeIf { it != UNAVAILABLE_INT && it in -23..40 }
                    sinrDb = rawSinr?.toDouble()
                    signalQuality = rateRsrp(rsrp)
                }
            }

            primaryCell is CellInfoLte -> {
                val id = primaryCell.cellIdentity
                val sig = primaryCell.cellSignalStrength
                if (mccMnc == "—") {
                    mccMnc = extractLteMccMnc(id)
                }
                channelLabel = "EARFCN"
                val earfcn = id.earfcn.takeIf { it != UNAVAILABLE_INT && it > 0 }
                channelNumber = earfcn
                bandDisplay = resolveLteBand(id, earfcn)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val bwKhz = id.bandwidth
                    if (bwKhz != UNAVAILABLE_INT && bwKhz >= 1000) {
                        bandBandwidthMhz = bwKhz / 1000
                    }
                }

                cellIdLabel = "CID / eNB"
                val ci = id.ci.takeIf { it != UNAVAILABLE_INT && it > 0 }
                cellIdDisplay = if (ci != null) {
                    val enb = ci shr 8
                    val sector = ci and 0xFF
                    "$ci (eNB $enb · S$sector)"
                } else "—"

                pciLabel = "PCI"
                pciDisplay = id.pci.takeIf { it != UNAVAILABLE_INT && it >= 0 }?.toString() ?: "—"

                tacLabel = "TAC"
                tacDisplay = id.tac.takeIf { it != UNAVAILABLE_INT && it > 0 }?.toString() ?: "—"

                primarySignalLabel = "RSRP"
                val rsrp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    sig.rsrp.takeIf { it != UNAVAILABLE_INT && it in -140..-44 }
                        ?: sig.dbm.takeIf { it != UNAVAILABLE_INT && it in -140..-44 }
                } else {
                    sig.dbm.takeIf { it != UNAVAILABLE_INT && it in -140..-44 }
                }
                primarySignalDbm = rsrp

                secondarySignalLabel = "RSRQ"
                secondarySignalDb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    sig.rsrq.takeIf { it != UNAVAILABLE_INT && it in -34..3 }
                } else null

                sinrLabel = "SINR"
                sinrDb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    normalizeLteRssnr(sig.rssnr)
                } else null

                signalQuality = rateRsrp(rsrp)

                // LTE Timing Advance -> estimated distance ONLY when TA is valid (ignore idle TA=0 on Wi-Fi standby)
                val ta = sig.timingAdvance
                if (ta != UNAVAILABLE_INT && ta in 0..1282 && (ta > 0 || isCellularActive)) {
                    timingAdvance = ta
                    estimatedDistanceMeters = ta * 78
                }
            }

            primaryCell is CellInfoWcdma -> {
                val id = primaryCell.cellIdentity
                val sig = primaryCell.cellSignalStrength
                if (mccMnc == "—") {
                    mccMnc = extractWcdmaMccMnc(id)
                }
                channelLabel = "UARFCN"
                val uarfcn = id.uarfcn.takeIf { it != UNAVAILABLE_INT && it > 0 }
                channelNumber = uarfcn
                bandDisplay = uarfcn?.let(::uarfcnToBand) ?: "Hidden by modem"

                cellIdLabel = "CID"
                cellIdDisplay = id.cid.takeIf { it != UNAVAILABLE_INT && it > 0 }?.toString() ?: "—"

                pciLabel = "PSC"
                pciDisplay = id.psc.takeIf { it != UNAVAILABLE_INT && it >= 0 }?.toString() ?: "—"

                tacLabel = "LAC"
                tacDisplay = id.lac.takeIf { it != UNAVAILABLE_INT && it > 0 }?.toString() ?: "—"

                primarySignalLabel = "RSCP"
                val rscp = sig.dbm.takeIf { it != UNAVAILABLE_INT && it in -125..-25 }
                primarySignalDbm = rscp
                secondarySignalLabel = ""
                sinrLabel = ""
                signalQuality = rate3gRscp(rscp)
            }

            primaryCell is CellInfoGsm -> {
                val id = primaryCell.cellIdentity
                val sig = primaryCell.cellSignalStrength
                if (mccMnc == "—") {
                    mccMnc = extractGsmMccMnc(id)
                }
                channelLabel = "ARFCN"
                val arfcn = id.arfcn.takeIf { it != UNAVAILABLE_INT && it >= 0 }
                channelNumber = arfcn
                bandDisplay = arfcn?.let(::arfcnToBand) ?: "Hidden by modem"

                cellIdLabel = "CID"
                cellIdDisplay = id.cid.takeIf { it != UNAVAILABLE_INT && it >= 0 }?.toString() ?: "—"

                pciLabel = "BSIC"
                pciDisplay = id.bsic.takeIf { it != UNAVAILABLE_INT && it >= 0 }?.toString() ?: "—"

                tacLabel = "LAC"
                tacDisplay = id.lac.takeIf { it != UNAVAILABLE_INT && it >= 0 }?.toString() ?: "—"

                primarySignalLabel = "RSSI"
                val rssi = sig.dbm.takeIf { it != UNAVAILABLE_INT && it in -115..-45 }
                primarySignalDbm = rssi
                secondarySignalLabel = ""
                sinrLabel = ""
                signalQuality = rate2gRssi(rssi)
            }

            else -> {
                // Fallback to TelephonyManager.signalStrength (API 29+) when CellInfo is unavailable/restricted
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching {
                        val strengths = tm.signalStrength?.cellSignalStrengths.orEmpty()
                        val nrSig = strengths.filterIsInstance<CellSignalStrengthNr>().firstOrNull()
                        val lteSig = strengths.filterIsInstance<CellSignalStrengthLte>().firstOrNull()
                        val wcdmaSig = strengths.filterIsInstance<CellSignalStrengthWcdma>().firstOrNull()
                        val gsmSig = strengths.filterIsInstance<CellSignalStrengthGsm>().firstOrNull()
                        when {
                            nrSig != null -> {
                                primarySignalLabel = "SS-RSRP"
                                primarySignalDbm = nrSig.ssRsrp.takeIf { it != UNAVAILABLE_INT && it in -156..-31 }
                                    ?: nrSig.dbm.takeIf { it != UNAVAILABLE_INT && it in -156..-31 }
                                secondarySignalLabel = "SS-RSRQ"
                                secondarySignalDb = nrSig.ssRsrq.takeIf { it != UNAVAILABLE_INT && it in -43..20 }
                                sinrLabel = "SS-SINR"
                                sinrDb = nrSig.ssSinr.takeIf { it != UNAVAILABLE_INT && it in -23..40 }?.toDouble()
                                signalQuality = rateRsrp(primarySignalDbm)
                            }
                            lteSig != null -> {
                                primarySignalLabel = "RSRP"
                                primarySignalDbm = lteSig.rsrp.takeIf { it != UNAVAILABLE_INT && it in -140..-44 }
                                    ?: lteSig.dbm.takeIf { it != UNAVAILABLE_INT && it in -140..-44 }
                                secondarySignalLabel = "RSRQ"
                                secondarySignalDb = lteSig.rsrq.takeIf { it != UNAVAILABLE_INT && it in -34..3 }
                                sinrLabel = "SINR"
                                sinrDb = normalizeLteRssnr(lteSig.rssnr)
                                signalQuality = rateRsrp(primarySignalDbm)
                                val ta = lteSig.timingAdvance
                                if (ta != UNAVAILABLE_INT && ta in 0..1282 && (ta > 0 || isCellularActive)) {
                                    timingAdvance = ta
                                    estimatedDistanceMeters = ta * 78
                                }
                            }
                            wcdmaSig != null -> {
                                primarySignalLabel = "RSCP"
                                primarySignalDbm = wcdmaSig.dbm.takeIf { it != UNAVAILABLE_INT && it in -125..-25 }
                                secondarySignalLabel = ""
                                sinrLabel = ""
                                signalQuality = rate3gRscp(primarySignalDbm)
                            }
                            gsmSig != null -> {
                                primarySignalLabel = "RSSI"
                                primarySignalDbm = gsmSig.dbm.takeIf { it != UNAVAILABLE_INT && it in -115..-45 }
                                secondarySignalLabel = ""
                                sinrLabel = ""
                                signalQuality = rate2gRssi(primarySignalDbm)
                            }
                        }
                    }
                }
            }
        }

        val resolvedCarrier = resolveCarrierName(rawOpName, mccMnc)
        val hasRadioOrSim = isCellularActive ||
            resolvedCarrier != "—" ||
            mccMnc != "—" ||
            primaryCell != null ||
            primarySignalDbm != null

        CellularInfo(
            isAvailable = hasRadioOrSim,
            isCellularActive = isCellularActive,
            carrierName = resolvedCarrier,
            mccMnc = mccMnc,
            simSlotLabel = simSlotLabel,
            networkGeneration = networkGen,
            shortGeneration = shortGen,
            isCarrierAggregation = isCa,
            bandDisplay = bandDisplay,
            bandBandwidthMhz = bandBandwidthMhz,
            channelLabel = channelLabel,
            channelNumber = channelNumber,
            primarySignalLabel = primarySignalLabel,
            primarySignalDbm = primarySignalDbm,
            secondarySignalLabel = secondarySignalLabel,
            secondarySignalDb = secondarySignalDb,
            sinrLabel = sinrLabel,
            sinrDb = sinrDb,
            signalQuality = signalQuality,
            cellIdLabel = cellIdLabel,
            cellIdDisplay = cellIdDisplay,
            pciLabel = pciLabel,
            pciDisplay = pciDisplay,
            tacLabel = tacLabel,
            tacDisplay = tacDisplay,
            timingAdvance = timingAdvance,
            estimatedDistanceMeters = estimatedDistanceMeters,
            hasPhoneStatePermission = hasPhoneState,
            hasLocationPermission = hasLocation,
            locationServicesEnabled = locationEnabled,
            cellInfoAvailable = primaryCell != null
        )
    }

    @RequiresApi(Build.VERSION_CODES.S)
    @SuppressLint("MissingPermission")
    private suspend fun readDisplayOverrideOnce(tm: TelephonyManager): Int {
        return withTimeoutOrNull(380L) {
            suspendCancellableCoroutine { cont ->
                var callback: TelephonyCallback? = null
                val listener = object : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
                    override fun onDisplayInfoChanged(telephonyDisplayInfo: TelephonyDisplayInfo) {
                        val cb = callback
                        if (cb != null) runCatching { tm.unregisterTelephonyCallback(cb) }
                        if (cont.isActive) cont.resume(telephonyDisplayInfo.overrideNetworkType)
                    }
                }
                callback = listener
                cont.invokeOnCancellation {
                    runCatching { tm.unregisterTelephonyCallback(listener) }
                }
                try {
                    tm.registerTelephonyCallback(Dispatchers.IO.asExecutor(), listener)
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE)
                }
            }
        } ?: TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchAllCellInfo(tm: TelephonyManager): List<CellInfo> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fresh = withTimeoutOrNull(700L) {
                suspendCancellableCoroutine<List<CellInfo>?> { cont ->
                    try {
                        tm.requestCellInfoUpdate(
                            Dispatchers.IO.asExecutor(),
                            object : TelephonyManager.CellInfoCallback() {
                                override fun onCellInfo(cellInfo: MutableList<CellInfo>) {
                                    if (cont.isActive) cont.resume(cellInfo.toList())
                                }

                                override fun onError(errorCode: Int, detail: Throwable?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    } catch (_: Throwable) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (!fresh.isNullOrEmpty()) return fresh
        }
        return runCatching { tm.allCellInfo.orEmpty() }.getOrDefault(emptyList())
    }

    private fun pickPrimaryCell(
        registered: List<CellInfo>,
        dataNetType: Int,
        displayOverride: Int
    ): CellInfo? {
        if (registered.isEmpty()) return null
        val preferNr = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && dataNetType == TelephonyManager.NETWORK_TYPE_NR) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && (
                displayOverride == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        displayOverride == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED)
                ))
        if (preferNr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            registered.firstOrNull { it is CellInfoNr }?.let { return it }
        }
        if (dataNetType == TelephonyManager.NETWORK_TYPE_LTE) {
            registered.firstOrNull { it is CellInfoLte }?.let { return it }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            registered.firstOrNull { it is CellInfoNr }?.let { return it }
        }
        return registered.firstOrNull { it is CellInfoLte }
            ?: registered.firstOrNull { it is CellInfoWcdma }
            ?: registered.firstOrNull { it is CellInfoGsm }
            ?: registered.firstOrNull()
    }

    @Suppress("DEPRECATION")
    private fun resolveNetworkGeneration(
        dataNetType: Int,
        displayOverride: Int,
        primaryCell: CellInfo?,
        hasSecondaryLte: Boolean,
        hasRegisteredNr: Boolean
    ): Triple<String, String, Boolean> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            displayOverride == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED
        ) {
            return Triple("5G+ NR", "5G+", true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (displayOverride) {
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA -> return Triple("5G NSA", "5G", true)
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO -> return Triple("4G+ LTE-A", "4G+", true)
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA -> return Triple("4G+ LTE (CA)", "4G+", true)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && dataNetType == TelephonyManager.NETWORK_TYPE_NR) {
            return Triple("5G NR", "5G", false)
        }

        return when (dataNetType) {
            TelephonyManager.NETWORK_TYPE_LTE,
            TelephonyManager.NETWORK_TYPE_IWLAN -> {
                when {
                    hasRegisteredNr -> Triple("5G NSA", "5G", true)
                    hasSecondaryLte -> Triple("4G+ LTE (CA)", "4G+", true)
                    else -> Triple("4G LTE", "4G", false)
                }
            }
            TelephonyManager.NETWORK_TYPE_HSPAP -> Triple("3G (HSPA+)", "3G", false)
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA -> Triple("3G (HSPA)", "3G", false)
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_TD_SCDMA,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_EHRPD -> Triple("3G (WCDMA)", "3G", false)
            TelephonyManager.NETWORK_TYPE_EDGE -> Triple("2G (EDGE)", "2G", false)
            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_GSM,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_IDEN -> Triple("2G (GSM)", "2G", false)
            else -> {
                // Fallback from registered CellInfo when READ_PHONE_STATE is denied
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && primaryCell is CellInfoNr ->
                        Triple("5G NR", "5G", false)
                    primaryCell is CellInfoLte ->
                        if (hasSecondaryLte) Triple("4G+ LTE (CA)", "4G+", true) else Triple("4G LTE", "4G", false)
                    primaryCell is CellInfoWcdma -> Triple("3G (WCDMA)", "3G", false)
                    primaryCell is CellInfoGsm -> Triple("2G (GSM)", "2G", false)
                    else -> Triple("—", "", false)
                }
            }
        }
    }

    private fun resolveLteBand(id: CellIdentityLte, earfcn: Int?): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bands = runCatching { id.bands }.getOrNull()
            if (bands != null && bands.isNotEmpty()) {
                return bands.distinct().joinToString(" + ") { lteBandLabel(it) }
            }
        }
        return earfcn?.let(::earfcnToBand) ?: "Hidden by modem"
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun resolveNrBand(id: CellIdentityNr, nrarfcn: Int?): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bands = runCatching { id.bands }.getOrNull()
            if (bands != null && bands.isNotEmpty()) {
                return bands.distinct().joinToString(" + ") { nrBandLabel(it) }
            }
        }
        return nrarfcn?.let(::nrarfcnToBand) ?: "Hidden by modem"
    }

    private fun lteBandLabel(band: Int): String = when (band) {
        1 -> "B1 · 2100 MHz"
        2 -> "B2 · 1900 MHz"
        3 -> "B3 · 1800 MHz"
        4 -> "B4 · 1700 MHz"
        5 -> "B5 · 850 MHz"
        7 -> "B7 · 2600 MHz"
        8 -> "B8 · 900 MHz"
        20 -> "B20 · 800 MHz"
        28 -> "B28 · 700 MHz"
        38 -> "B38 · 2600 MHz"
        40 -> "B40 · 2300 MHz"
        41 -> "B41 · 2500 MHz"
        else -> "B$band"
    }

    private fun nrBandLabel(band: Int): String = when (band) {
        1 -> "n1 · 2100 MHz"
        3 -> "n3 · 1800 MHz"
        5 -> "n5 · 850 MHz"
        7 -> "n7 · 2600 MHz"
        8 -> "n8 · 900 MHz"
        28 -> "n28 · 700 MHz"
        40 -> "n40 · 2300 MHz"
        41 -> "n41 · 2500 MHz"
        77 -> "n77 · 3700 MHz"
        78 -> "n78 · 3500 MHz"
        else -> "n$band"
    }

    private fun earfcnToBand(earfcn: Int): String = when (earfcn) {
        in 0..599 -> "B1 · 2100 MHz"
        in 600..1199 -> "B2 · 1900 MHz"
        in 1200..1949 -> "B3 · 1800 MHz"
        in 1950..2399 -> "B4 · 1700 MHz"
        in 2400..2649 -> "B5 · 850 MHz"
        in 2750..3449 -> "B7 · 2600 MHz"
        in 3450..3799 -> "B8 · 900 MHz"
        in 6150..6449 -> "B20 · 800 MHz"
        in 9210..9659 -> "B28 · 700 MHz"
        in 37750..38249 -> "B38 · 2600 MHz"
        in 38650..39649 -> "B40 · 2300 MHz"
        in 39650..41589 -> "B41 · 2500 MHz"
        else -> "EARFCN $earfcn"
    }

    private fun nrarfcnToBand(nrarfcn: Int): String = when (nrarfcn) {
        in 151600..160600 -> "n28 · 700 MHz"
        in 173800..178800 -> "n5 · 850 MHz"
        in 185000..192000 -> "n8 · 900 MHz"
        in 361000..376000 -> "n3 · 1800 MHz"
        in 422000..434000 -> "n1 · 2100 MHz"
        in 460000..480000 -> "n40 · 2300 MHz"
        in 499200..537999 -> "n41 · 2500 MHz"
        in 620000..653333 -> "n78 · 3500 MHz"
        in 653334..680000 -> "n77 · 3700 MHz"
        else -> "NRARFCN $nrarfcn"
    }

    private fun uarfcnToBand(uarfcn: Int): String = when (uarfcn) {
        in 10562..10838 -> "B1 · 2100 MHz"
        in 2937..3088 -> "B8 · 900 MHz"
        in 4357..4458 -> "B5 · 850 MHz"
        else -> "UARFCN $uarfcn"
    }

    private fun arfcnToBand(arfcn: Int): String = when (arfcn) {
        in 0..124, in 975..1023 -> "GSM 900"
        in 512..885 -> "DCS 1800"
        else -> "ARFCN $arfcn"
    }

    private fun normalizeLteRssnr(raw: Int): Double? {
        if (raw == UNAVAILABLE_INT) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return raw.takeIf { it in -20..30 }?.toDouble()
        }
        return when {
            raw in -20..30 -> raw.toDouble()
            raw in -200..300 -> raw / 10.0
            else -> null
        }
    }

    private fun rateRsrp(rsrp: Int?): SignalQuality = when {
        rsrp == null -> SignalQuality.UNKNOWN
        rsrp >= -85 -> SignalQuality.GREAT
        rsrp >= -100 -> SignalQuality.GOOD
        rsrp >= -112 -> SignalQuality.FAIR
        else -> SignalQuality.WEAK
    }

    private fun rate3gRscp(rscp: Int?): SignalQuality = when {
        rscp == null -> SignalQuality.UNKNOWN
        rscp >= -75 -> SignalQuality.GREAT
        rscp >= -90 -> SignalQuality.GOOD
        rscp >= -105 -> SignalQuality.FAIR
        else -> SignalQuality.WEAK
    }

    private fun rate2gRssi(rssi: Int?): SignalQuality = when {
        rssi == null -> SignalQuality.UNKNOWN
        rssi >= -70 -> SignalQuality.GREAT
        rssi >= -85 -> SignalQuality.GOOD
        rssi >= -100 -> SignalQuality.FAIR
        else -> SignalQuality.WEAK
    }

    private fun formatMccMnc(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.length < 5) return "—"
        return "${digits.substring(0, 3)}-${digits.substring(3)}"
    }

    private fun resolveCarrierName(rawName: String, mccMnc: String): String {
        val trimmed = rawName.trim()
        val mapped = bdCarrierByMccMnc[mccMnc]
        return when {
            trimmed.isNotBlank() && !trimmed.all { it.isDigit() || it == '-' } -> trimmed
            mapped != null -> mapped
            else -> "—"
        }
    }

    @Suppress("DEPRECATION")
    private fun extractLteMccMnc(id: CellIdentityLte): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            formatMccMnc("${id.mccString.orEmpty()}${id.mncString.orEmpty()}")
        } else {
            val mcc = id.mcc.takeIf { it != UNAVAILABLE_INT && it > 0 } ?: return "—"
            val mnc = id.mnc.takeIf { it != UNAVAILABLE_INT && it >= 0 } ?: return "—"
            "%03d-%02d".format(mcc, mnc)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractWcdmaMccMnc(id: CellIdentityWcdma): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            formatMccMnc("${id.mccString.orEmpty()}${id.mncString.orEmpty()}")
        } else {
            val mcc = id.mcc.takeIf { it != UNAVAILABLE_INT && it > 0 } ?: return "—"
            val mnc = id.mnc.takeIf { it != UNAVAILABLE_INT && it >= 0 } ?: return "—"
            "%03d-%02d".format(mcc, mnc)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractGsmMccMnc(id: CellIdentityGsm): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            formatMccMnc("${id.mccString.orEmpty()}${id.mncString.orEmpty()}")
        } else {
            val mcc = id.mcc.takeIf { it != UNAVAILABLE_INT && it > 0 } ?: return "—"
            val mnc = id.mnc.takeIf { it != UNAVAILABLE_INT && it >= 0 } ?: return "—"
            "%03d-%02d".format(mcc, mnc)
        }
    }
}

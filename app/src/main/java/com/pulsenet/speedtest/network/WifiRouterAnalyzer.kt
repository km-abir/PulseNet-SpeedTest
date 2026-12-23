package com.pulsenet.speedtest.network

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.pulsenet.speedtest.data.ChannelUsage
import com.pulsenet.speedtest.data.SsidStatus
import com.pulsenet.speedtest.data.WifiRouterAnalysis
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

object WifiRouterAnalyzer {

    fun freqToChannel(freqMhz: Int): Int = when {
        freqMhz == 2484 -> 14
        freqMhz in 2412..2472 -> (freqMhz - 2407) / 5
        freqMhz in 5160..5885 -> (freqMhz - 5000) / 5
        freqMhz in 5955..7115 -> (freqMhz - 5950) / 5
        else -> 0
    }

    fun channelWidthMhz(sr: ScanResult): Int {
        return when (sr.channelWidth) {
            ScanResult.CHANNEL_WIDTH_20MHZ -> 20
            ScanResult.CHANNEL_WIDTH_40MHZ -> 40
            ScanResult.CHANNEL_WIDTH_80MHZ -> 80
            ScanResult.CHANNEL_WIDTH_160MHZ -> 160
            ScanResult.CHANNEL_WIDTH_80MHZ_PLUS_MHZ -> 160
            else -> 20
        }
    }

    @SuppressLint("MissingPermission")
    fun analyze(
        context: Context,
        caps: NetworkCapabilities?,
        gatewayIp: String,
        triggerActiveScan: Boolean = false
    ): WifiRouterAnalysis {
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        if (!isWifi) {
            return WifiRouterAnalysis(isWifiConnected = false)
        }

        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return WifiRouterAnalysis(isWifiConnected = true)

        @Suppress("DEPRECATION")
        val info: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (caps.transportInfo as? WifiInfo) ?: wm.connectionInfo
        } else {
            wm.connectionInfo
        }

        // Check BOTH runtime permission AND system Location Services (GPS toggle)
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasNearby = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val isLocationEnabled = lm != null && LocationManagerCompat.isLocationEnabled(lm)

        val rawSsid = info?.ssid?.removePrefix("\"")?.removeSuffix("\"") ?: ""
        val (ssidStatus, ssid) = when {
            rawSsid.isNotBlank() && rawSsid != "<unknown ssid>" -> SsidStatus.AVAILABLE to rawSsid
            !hasFine -> SsidStatus.PERMISSION_DENIED to "Grant Location Permission"
            !isLocationEnabled -> SsidStatus.LOCATION_SERVICES_OFF to "Enable Location Toggle"
            else -> SsidStatus.HIDDEN_NETWORK to "Hidden SSID"
        }

        val bssid = info?.bssid ?: "—"
        val freq = info?.frequency ?: 0
        val currentCh = freqToChannel(freq)
        val band = when {
            freq in 2400..2500 -> "2.4 GHz"
            freq in 4900..5900 -> "5 GHz"
            freq >= 5925 -> "6 GHz"
            else -> "—"
        }
        val linkSpeed = (info?.linkSpeed ?: 0).coerceAtLeast(0)
        val rxLinkSpeed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (info?.rxLinkSpeedMbps ?: linkSpeed).coerceAtLeast(0)
        } else linkSpeed
        val rssi = info?.rssi ?: -100
        val signalPct = rssiToPercent(rssi)

        val standard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (info?.wifiStandard) {
                4 -> "Wi-Fi 4 (802.11n)"
                5 -> "Wi-Fi 5 (802.11ac)"
                6 -> "Wi-Fi 6 (802.11ax)"
                7 -> "Wi-Fi 6E"
                8 -> "Wi-Fi 7 (802.11be)"
                else -> "Wi-Fi"
            }
        } else "Wi-Fi"

        val gatewayPingMs = measureGatewayPing(gatewayIp)

        var scanResults: List<ScanResult> = emptyList()
        var scanAvailable = false
        if ((hasFine || hasNearby) && isLocationEnabled) {
            runCatching {
                if (triggerActiveScan) {
                    @Suppress("DEPRECATION")
                    wm.startScan()
                }
                scanResults = wm.scanResults ?: emptyList()
                scanAvailable = scanResults.isNotEmpty()
            }
        }

        // Determine active channel width from matching BSSID scan result
        val matchingAp = scanResults.firstOrNull { it.BSSID.equals(bssid, ignoreCase = true) }
        val chWidth = matchingAp?.let { channelWidthMhz(it) } ?: if (band == "5 GHz") 80 else 20

        // Filter scan results to the same band as current router (excluding own BSSID for overlap count)
        val is24 = band == "2.4 GHz"
        val is5 = band == "5 GHz"
        val sameBandAps = scanResults.filter { sr ->
            val f = sr.frequency
            when {
                is24 -> f in 2400..2500
                is5 -> f in 4900..5900
                else -> true
            }
        }

        val candidateChannels = when {
            is24 -> listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)
            is5 -> listOf(36, 40, 44, 48, 149, 153, 157, 161)
            else -> listOf(currentCh).filter { it > 0 }
        }

        val preferredCandidates = when {
            is24 -> listOf(1, 6, 11)
            is5 -> listOf(36, 40, 44, 48, 149, 153, 157, 161)
            else -> listOf(currentCh).filter { it > 0 }
        }

        // Compute weighted interference score per candidate channel
        val otherBandAps = sameBandAps.filterNot { it.BSSID.equals(bssid, ignoreCase = true) }
        val interferenceByChannel = mutableMapOf<Int, Double>()
        preferredCandidates.forEach { ch ->
            var penalty = 0.0
            otherBandAps.forEach { ap ->
                val apCh = freqToChannel(ap.frequency)
                val dist = abs(apCh - ch)
                val weight = if (is24) {
                    when (dist) {
                        0 -> 1.0
                        1 -> 0.75
                        2 -> 0.5
                        3 -> 0.25
                        else -> 0.0
                    }
                } else {
                    if (dist == 0) 1.0 else 0.0
                }
                if (weight > 0.0) {
                    val strengthFactor = ((ap.level + 100).coerceIn(10, 75)) / 50.0
                    penalty += weight * strengthFactor
                }
            }
            interferenceByChannel[ch] = penalty
        }

        val recommendedCh = interferenceByChannel.minByOrNull { it.value }?.key ?: currentCh

        val sameChannelOverlap = otherBandAps.count { ap ->
            val apCh = freqToChannel(ap.frequency)
            if (is24) abs(apCh - currentCh) <= 2 else apCh == currentCh
        }

        val usages = candidateChannels.map { ch ->
            val onCh = sameBandAps.filter { freqToChannel(it.frequency) == ch }
            ChannelUsage(
                channel = ch,
                count = onCh.size,
                strongestRssi = onCh.maxOfOrNull { it.level } ?: -100,
                isCurrent = ch == currentCh,
                isRecommended = ch == recommendedCh
            )
        }

        // Compute Router Quality Score (0-100)
        val signalScore = when {
            rssi >= -55 -> 100
            rssi >= -65 -> 88
            rssi >= -72 -> 72
            rssi >= -80 -> 50
            else -> 25
        }
        val bandScore = when (band) {
            "6 GHz" -> 100
            "5 GHz" -> 95
            "2.4 GHz" -> 58
            else -> 50
        }
        val linkScore = when {
            linkSpeed >= 433 -> 100
            linkSpeed >= 150 -> 88
            linkSpeed >= 72 -> 68
            linkSpeed >= 40 -> 48
            else -> 25
        }
        val congestionScore = when {
            !scanAvailable -> 78
            sameChannelOverlap == 0 -> 100
            sameChannelOverlap <= 2 -> 82
            sameChannelOverlap <= 5 -> 62
            else -> 38
        }
        val gwScore = when {
            gatewayPingMs < 0 -> 75
            gatewayPingMs <= 4.0 -> 100
            gatewayPingMs <= 10.0 -> 85
            gatewayPingMs <= 25.0 -> 62
            else -> 35
        }

        val totalScore = (
            signalScore * 0.28 +
                bandScore * 0.22 +
                linkScore * 0.22 +
                congestionScore * 0.16 +
                gwScore * 0.12
            ).roundToInt().coerceIn(0, 100)

        val isGigabitReady = (band == "5 GHz" || band == "6 GHz") && linkSpeed >= 200

        return WifiRouterAnalysis(
            isWifiConnected = true,
            ssid = ssid,
            bssid = bssid,
            standard = standard,
            band = band,
            frequencyMhz = freq,
            currentChannel = currentCh,
            channelWidthMhz = chWidth,
            linkSpeedMbps = linkSpeed,
            rxLinkSpeedMbps = rxLinkSpeed,
            rssiDbm = rssi,
            signalPercent = signalPct,
            gatewayPingMs = gatewayPingMs,
            nearbyTotalCount = sameBandAps.size,
            sameChannelOverlap = sameChannelOverlap,
            recommendedChannel = recommendedCh,
            channelUsages = usages,
            routerQualityScore = totalScore,
            routerGrade = QualityScorer.scoreToGrade(totalScore),
            isGigabitReady = isGigabitReady,
            scanAvailable = scanAvailable,
            ssidStatus = ssidStatus,
            locationPermissionGranted = hasFine,
            locationServicesEnabled = isLocationEnabled
        )
    }

    private fun rssiToPercent(rssi: Int): Int {
        return when {
            rssi <= -100 -> 0
            rssi >= -50 -> 100
            else -> 2 * (rssi + 100)
        }.coerceIn(0, 100)
    }

    private fun measureGatewayPing(gatewayIp: String): Double {
        if (gatewayIp == "—" || gatewayIp.isBlank()) return -1.0
        // Try fast TCP port 80 / 53 on router gateway first, fallback to ICMP isReachable
        for (port in listOf(80, 53, 443)) {
            runCatching {
                val start = System.nanoTime()
                Socket().use { sock ->
                    sock.connect(InetSocketAddress(gatewayIp, port), 600)
                }
                return (System.nanoTime() - start) / 1_000_000.0
            }
        }
        return runCatching {
            val start = System.nanoTime()
            val ok = InetAddress.getByName(gatewayIp).isReachable(900)
            if (ok) (System.nanoTime() - start) / 1_000_000.0 else -1.0
        }.getOrDefault(-1.0)
    }
}

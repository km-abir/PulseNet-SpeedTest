package com.pulsenet.speedtest.network

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.pulsenet.speedtest.data.ActiveTransport
import com.pulsenet.speedtest.data.CellularInfo
import com.pulsenet.speedtest.data.NetworkInfo
import com.pulsenet.speedtest.data.PrivateDnsMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit

class NetworkInfoProvider(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    @SuppressLint("MissingPermission")
    fun detectActiveTransport(): ActiveTransport {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return ActiveTransport.OFFLINE
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            ?: return ActiveTransport.OFFLINE
        val isConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        return when {
            !isConnected -> ActiveTransport.OFFLINE
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ActiveTransport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ActiveTransport.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ActiveTransport.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> ActiveTransport.VPN_ONLY
            else -> ActiveTransport.OTHER
        }
    }

    suspend fun refreshCellularOnly(): CellularInfo {
        val transport = detectActiveTransport()
        return CellularDiagnosticsProvider.read(
            context = context,
            isCellularActive = transport == ActiveTransport.CELLULAR
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchNetworkInfo(triggerWifiScan: Boolean = false): NetworkInfo = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

        val isConnected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

        val activeTransport = when {
            !isConnected -> ActiveTransport.OFFLINE
            isWifi -> ActiveTransport.WIFI
            isEthernet -> ActiveTransport.ETHERNET
            isCellular -> ActiveTransport.CELLULAR
            isVpn -> ActiveTransport.VPN_ONLY
            else -> ActiveTransport.OTHER
        }

        val connectionType = when (activeTransport) {
            ActiveTransport.OFFLINE -> "Offline"
            ActiveTransport.WIFI -> "Wi-Fi"
            ActiveTransport.ETHERNET -> "Ethernet"
            ActiveTransport.CELLULAR -> "Mobile Data"
            ActiveTransport.VPN_ONLY -> "VPN"
            ActiveTransport.OTHER -> "Connected"
        }

        val dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList()
        val (privateDnsMode, privateDnsHost) = detectPrivateDns(linkProps)
        val hasIpv6 = detectIpv6()
        val localIp = findLocalIpv4()

        var gateway = "—"
        linkProps?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress?.let {
            gateway = it
        }

        // System proxy check
        val proxyInfo = linkProps?.httpProxy
        val proxyHost = proxyInfo?.host ?: System.getProperty("http.proxyHost") ?: ""
        val proxyPort = proxyInfo?.port ?: (System.getProperty("http.proxyPort")?.toIntOrNull() ?: 0)
        val isProxyActive = proxyHost.isNotBlank() && proxyPort > 0
        val proxyAddress = if (isProxyActive) "$proxyHost:$proxyPort" else ""

        // Analyze Wi-Fi router & channel quality (unchanged when on Wi-Fi)
        val routerAnalysis = WifiRouterAnalyzer.analyze(
            context = context,
            caps = caps,
            gatewayIp = gateway,
            triggerActiveScan = triggerWifiScan
        )

        // Read Cellular radio & tower diagnostics on Dispatchers.IO
        val cellularInfo = CellularDiagnosticsProvider.read(
            context = context,
            isCellularActive = activeTransport == ActiveTransport.CELLULAR
        )

        var publicIp = "—"
        var ispName = when {
            !isConnected -> "Offline"
            activeTransport == ActiveTransport.CELLULAR && cellularInfo.carrierName != "—" -> cellularInfo.carrierName
            else -> "Unknown ISP"
        }
        var asn = "—"
        var city = "—"
        var country = "—"
        var dohReachable: Boolean? = null

        if (isConnected) {
            val ipData = fetchFromIpWhoIs() ?: fetchFromIpInfo()
            if (ipData != null) {
                publicIp = ipData.ip
                ispName = ipData.isp
                asn = ipData.asn
                city = ipData.city
                country = ipData.country
            }
            dohReachable = checkCloudflareDohReachable()
        }

        val isCgnatLikely = detectCgnatHeuristic(localIp, publicIp)

        NetworkInfo(
            connectionType = connectionType,
            activeTransport = activeTransport,
            isConnected = isConnected,
            isVpnActive = isVpn,
            isProxyActive = isProxyActive,
            proxyAddress = proxyAddress,
            publicIp = publicIp,
            ispName = ispName,
            asn = asn,
            city = city,
            country = country,
            localIp = localIp,
            gateway = gateway,
            dnsServers = dnsServers,
            isCgnatLikely = isCgnatLikely,
            hasIpv6 = hasIpv6,
            dohReachable = dohReachable,
            privateDnsMode = privateDnsMode,
            privateDnsHost = privateDnsHost,
            router = routerAnalysis,
            cellular = cellularInfo
        )
    }

    private fun detectPrivateDns(linkProps: LinkProperties?): Pair<PrivateDnsMode, String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return PrivateDnsMode.UNSUPPORTED to ""
        }
        val globalMode = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_mode")
        }.getOrNull()
        val globalHost = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_specifier")
        }.getOrNull().orEmpty()
        val lpHost = linkProps?.privateDnsServerName.orEmpty()
        val host = lpHost.ifBlank { globalHost }

        return when {
            globalMode == "hostname" || lpHost.isNotBlank() -> PrivateDnsMode.CUSTOM to host
            globalMode == "off" -> PrivateDnsMode.OFF to ""
            globalMode == "opportunistic" || globalMode == null || linkProps?.isPrivateDnsActive == true ->
                PrivateDnsMode.AUTOMATIC to ""
            else -> PrivateDnsMode.AUTOMATIC to ""
        }
    }

    private fun checkCloudflareDohReachable(): Boolean = runCatching {
        val req = Request.Builder()
            .url("https://cloudflare-dns.com/dns-query?name=example.com&type=A")
            .header("Accept", "application/dns-json")
            .build()
        client.newCall(req).execute().use { it.isSuccessful }
    }.getOrDefault(false)

    private data class PublicIpData(
        val ip: String,
        val isp: String,
        val asn: String,
        val city: String,
        val country: String
    )

    private fun fetchFromIpWhoIs(): PublicIpData? = runCatching {
        val req = Request.Builder().url("https://ipwho.is/").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val json = JSONObject(body)
            if (!json.optBoolean("success", true)) return null
            val conn = json.optJSONObject("connection")
            PublicIpData(
                ip = json.optString("ip", "—"),
                isp = conn?.optString("isp")?.takeIf { it.isNotBlank() }
                    ?: conn?.optString("org")?.takeIf { it.isNotBlank() }
                    ?: "Unknown ISP",
                asn = conn?.optInt("asn", 0)?.let { if (it > 0) "AS$it" else "—" } ?: "—",
                city = json.optString("city", "—").ifBlank { "—" },
                country = json.optString("country", "—").ifBlank { "—" }
            )
        }
    }.getOrNull()

    private fun fetchFromIpInfo(): PublicIpData? = runCatching {
        val req = Request.Builder().url("https://ipinfo.io/json").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val json = JSONObject(body)
            val org = json.optString("org", "")
            val asn = if (org.startsWith("AS")) org.substringBefore(" ") else "—"
            val isp = if (org.startsWith("AS")) org.substringAfter(" ", org) else org.ifBlank { "Unknown ISP" }
            PublicIpData(
                ip = json.optString("ip", "—"),
                isp = isp,
                asn = asn,
                city = json.optString("city", "—").ifBlank { "—" },
                country = json.optString("country", "—").ifBlank { "—" }
            )
        }
    }.getOrNull()

    private fun findLocalIpv4(): String = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "—"
        for (intf in interfaces) {
            if (!intf.isUp || intf.isLoopback) continue
            for (addr in intf.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    return addr.hostAddress ?: "—"
                }
            }
        }
        "—"
    }.getOrDefault("—")

    private fun detectIpv6(): Boolean = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return false
        for (intf in interfaces) {
            if (!intf.isUp || intf.isLoopback) continue
            for (addr in intf.inetAddresses) {
                if (addr is Inet6Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                    return true
                }
            }
        }
        false
    }.getOrDefault(false)

    private fun detectCgnatHeuristic(localIp: String, publicIp: String): Boolean {
        if (localIp == "—" || publicIp == "—") return false
        if (publicIp.startsWith("100.")) {
            val second = publicIp.split(".").getOrNull(1)?.toIntOrNull() ?: return false
            if (second in 64..127) return true
        }
        val localIsPrivate = localIp.startsWith("192.168.") || localIp.startsWith("10.") || localIp.startsWith("172.")
        return localIsPrivate && localIp != publicIp
    }
}

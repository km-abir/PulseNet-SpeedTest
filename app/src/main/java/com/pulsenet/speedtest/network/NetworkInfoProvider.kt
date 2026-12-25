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
import com.pulsenet.speedtest.data.NatStatus
import com.pulsenet.speedtest.data.NetworkInfo
import com.pulsenet.speedtest.data.PrivateDnsMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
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

        // Read IPv4 and IPv6 strictly from active network's LinkProperties first so standby SIM IPv6 never leaks onto Wi-Fi
        val localIp = findActiveLocalIpv4(linkProps)
        val hasIpv6 = detectActiveIpv6(linkProps)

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

        // Run local Wi-Fi, Cellular, Public IP GeoIP, and DoH checks concurrently for fast startup (isolated against OEM exceptions)
        val (routerAnalysis, cellularInfo, ipData, dohReachable) = coroutineScope {
            val routerDef = async {
                runCatching {
                    WifiRouterAnalyzer.analyze(
                        context = context,
                        caps = caps,
                        gatewayIp = gateway,
                        triggerActiveScan = triggerWifiScan
                    )
                }.getOrDefault(com.pulsenet.speedtest.data.WifiRouterAnalysis(isWifiConnected = isWifi))
            }
            val cellDef = async {
                runCatching {
                    CellularDiagnosticsProvider.read(
                        context = context,
                        isCellularActive = activeTransport == ActiveTransport.CELLULAR
                    )
                }.getOrDefault(CellularInfo(isCellularActive = activeTransport == ActiveTransport.CELLULAR))
            }
            val ipDef = async {
                if (isConnected) {
                    runCatching {
                        fetchFromIpWhoIs() ?: fetchFromIpInfo() ?: fetchFromCloudflareTrace()
                    }.getOrNull()
                } else null
            }
            val dohDef = async {
                if (isConnected) {
                    runCatching { checkCloudflareDohReachable() }.getOrNull()
                } else null
            }
            Quad(routerDef.await(), cellDef.await(), ipDef.await(), dohDef.await())
        }

        val publicIp = ipData?.ip ?: "—"
        val ispName = when {
            !isConnected -> "Offline"
            ipData != null && ipData.isp != "Unknown ISP" -> ipData.isp
            activeTransport == ActiveTransport.CELLULAR && cellularInfo.carrierName != "—" -> cellularInfo.carrierName
            else -> ipData?.isp ?: "Unknown ISP"
        }
        val asn = ipData?.asn ?: "—"
        val city = ipData?.city ?: "—"
        val country = ipData?.country ?: "—"

        val natStatus = detectNatStatus(activeTransport, localIp, publicIp)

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
            natStatus = natStatus,
            hasIpv6 = hasIpv6,
            dohReachable = dohReachable,
            privateDnsMode = privateDnsMode,
            privateDnsHost = privateDnsHost,
            router = routerAnalysis,
            cellular = cellularInfo
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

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

    private fun checkCloudflareDohReachable(): Boolean {
        val urls = listOf(
            "https://1.1.1.1/dns-query?name=example.com&type=A",
            "https://cloudflare-dns.com/dns-query?name=example.com&type=A"
        )
        for (url in urls) {
            val ok = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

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

    private fun fetchFromCloudflareTrace(): PublicIpData? = runCatching {
        val req = Request.Builder().url("https://1.1.1.1/cdn-cgi/trace").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val map = body.lineSequence()
                .mapNotNull { line ->
                    val idx = line.indexOf('=')
                    if (idx > 0) line.substring(0, idx) to line.substring(idx + 1) else null
                }
                .toMap()
            val ip = map["ip"]?.takeIf { it.isNotBlank() } ?: return null
            val loc = map["loc"]?.takeIf { it.isNotBlank() } ?: "—"
            PublicIpData(
                ip = ip,
                isp = "Unknown ISP",
                asn = "—",
                city = "—",
                country = loc
            )
        }
    }.getOrNull()

    private fun findActiveLocalIpv4(linkProps: LinkProperties?): String {
        val fromLink = linkProps?.linkAddresses
            ?.mapNotNull { it.address as? Inet4Address }
            ?.firstOrNull { !it.isLoopbackAddress }
            ?.hostAddress
        if (!fromLink.isNullOrBlank()) return fromLink

        return runCatching {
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
    }

    private fun detectActiveIpv6(linkProps: LinkProperties?): Boolean {
        if (linkProps != null) {
            return linkProps.linkAddresses.any { la ->
                val addr = la.address
                addr is Inet6Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress
            }
        }
        return runCatching {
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
    }

    private fun isRfc6598Cgnat(ip: String): Boolean {
        val parts = ip.split(".")
        if (parts.size != 4) return false
        return parts[0].toIntOrNull() == 100 && (parts[1].toIntOrNull() ?: -1) in 64..127
    }

    private fun isRfc1918Private(ip: String): Boolean {
        val parts = ip.split(".")
        if (parts.size != 4) return false
        val a = parts[0].toIntOrNull() ?: return false
        val b = parts[1].toIntOrNull() ?: return false
        return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
    }

    private fun detectNatStatus(transport: ActiveTransport, localIp: String, publicIp: String): NatStatus {
        if (localIp == "—" || publicIp == "—") return NatStatus.UNKNOWN
        if (isRfc6598Cgnat(publicIp) || isRfc1918Private(publicIp)) return NatStatus.CGNAT_SHARED
        if (localIp == publicIp) return NatStatus.DIRECT_PUBLIC_IP
        return when (transport) {
            ActiveTransport.CELLULAR -> {
                if (isRfc6598Cgnat(localIp) || isRfc1918Private(localIp)) NatStatus.CGNAT_SHARED
                else NatStatus.DIRECT_PUBLIC_IP
            }
            ActiveTransport.WIFI, ActiveTransport.ETHERNET -> {
                if (isRfc6598Cgnat(localIp)) NatStatus.CGNAT_SHARED
                else if (isRfc1918Private(localIp)) NatStatus.BEHIND_ROUTER_NAT
                else NatStatus.DIRECT_PUBLIC_IP
            }
            else -> NatStatus.UNKNOWN
        }
    }
}

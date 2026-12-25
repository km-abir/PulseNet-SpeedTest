package com.pulsenet.speedtest.data

object PulseCatalog {

    private fun intl10gServer(
        id: String,
        name: String,
        location: String,
        sponsor: String,
        countryCode: String,
        region: String,
        host: String,
        manualOnly: Boolean = false
    ) = SpeedServer(
        id = id,
        name = name,
        location = location,
        category = SpeedCategory.RAW_INTL,
        pingUrl = "https://$host/",
        downloadUrl = "https://$host/download?size=50000000",
        fallbackDownloadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/downloading",
        uploadUrl = "https://$host/upload",
        sponsor = sponsor,
        countryCode = countryCode,
        region = region,
        manualOnly = manualOnly
    )

    private fun ovhOstServer(
        id: String,
        name: String,
        location: String,
        countryCode: String,
        region: String,
        host: String,
        fallbackDownloadUrl: String,
        manualOnly: Boolean = false
    ) = SpeedServer(
        id = id,
        name = name,
        location = location,
        category = SpeedCategory.RAW_INTL,
        pingUrl = "https://$host/",
        downloadUrl = "https://$host/speedtest/downloading",
        fallbackDownloadUrl = fallbackDownloadUrl,
        uploadUrl = "https://$host/speedtest/upload",
        sponsor = "OVHcloud",
        countryCode = countryCode,
        region = region,
        manualOnly = manualOnly
    )

    // Live-verified Tier-1 uncached Raw International servers (6-stream HTTP 200 verified).
    // Singapore nodes are the default Auto benchmark for BD ISPs; long-haul nodes are manual-only.
    val rawInternationalServers = listOf(
        ovhOstServer(
            id = "ovh_sg",
            name = "Singapore · OVHcloud",
            location = "Singapore · Submarine Cable (Raw Intl)",
            countryCode = "SG",
            region = "Asia",
            host = "sin1-sgp.speedtest.network.ovh.net",
            fallbackDownloadUrl = "https://sgp.download.datapacket.com/100mb.bin"
        ),
        SpeedServer(
            id = "dp_sg",
            name = "Singapore · DataPacket",
            location = "Singapore · Submarine Cable (Raw Intl)",
            category = SpeedCategory.RAW_INTL,
            pingUrl = "https://sgp.download.datapacket.com/",
            downloadUrl = "https://sgp.download.datapacket.com/100mb.bin",
            fallbackDownloadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/downloading",
            uploadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/upload",
            sponsor = "DataPacket",
            countryCode = "SG",
            region = "Asia"
        ),
        intl10gServer(
            id = "singtel_sg",
            name = "Singapore · Singtel",
            location = "Singapore · Submarine Cable (Raw Intl)",
            sponsor = "Singtel",
            countryCode = "SG",
            region = "Asia",
            host = "speedtest.singnet.com.sg.prod.hosts.ooklaserver.net:8080"
        ),
        ovhOstServer(
            id = "ovh_bom",
            name = "Mumbai · OVHcloud",
            location = "India · Regional Fallback",
            countryCode = "IN",
            region = "Asia",
            host = "bom1-ynm1.speedtest.network.ovh.net",
            fallbackDownloadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/downloading"
        ),
        intl10gServer(
            id = "tata_chn",
            name = "Chennai · Tata Play",
            location = "India · Regional Fallback",
            sponsor = "Tata Play",
            countryCode = "IN",
            region = "Asia",
            host = "speedtestchennai.tataplayfiber.co.in.prod.hosts.ooklaserver.net:8080"
        ),
        intl10gServer(
            id = "jio_bom",
            name = "Mumbai · Jio",
            location = "India · Regional Fallback",
            sponsor = "Jio",
            countryCode = "IN",
            region = "Asia",
            host = "nvmbooklaspeed1.jioconnect.com.prod.hosts.ooklaserver.net:8080"
        ),
        intl10gServer(
            id = "airtel_kol",
            name = "Kolkata · Bharti Airtel",
            location = "India · Terrestrial Link (ITC)",
            sponsor = "Bharti Airtel",
            countryCode = "IN",
            region = "Asia",
            host = "speedtestinf.airtel.in.prod.hosts.ooklaserver.net:8080"
        ),
        SpeedServer(
            id = "dp_hk",
            name = "Hong Kong · DataPacket",
            location = "Hong Kong · East Asia",
            category = SpeedCategory.RAW_INTL,
            pingUrl = "https://hkg.download.datapacket.com/",
            downloadUrl = "https://hkg.download.datapacket.com/100mb.bin",
            fallbackDownloadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/downloading",
            uploadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/upload",
            sponsor = "DataPacket",
            countryCode = "HK",
            region = "Asia",
            manualOnly = true
        ),
        SpeedServer(
            id = "dp_jp",
            name = "Tokyo · DataPacket",
            location = "Japan · East Asia",
            category = SpeedCategory.RAW_INTL,
            pingUrl = "https://tyo.download.datapacket.com/",
            downloadUrl = "https://tyo.download.datapacket.com/100mb.bin",
            fallbackDownloadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/downloading",
            uploadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/upload",
            sponsor = "DataPacket",
            countryCode = "JP",
            region = "Asia",
            manualOnly = true
        ),
        ovhOstServer(
            id = "ovh_lon",
            name = "London · OVHcloud",
            location = "United Kingdom · Europe",
            countryCode = "GB",
            region = "Europe",
            host = "lon1-eri.speedtest.network.ovh.net",
            fallbackDownloadUrl = "https://fra.download.datapacket.com/100mb.bin",
            manualOnly = true
        ),
        SpeedServer(
            id = "dp_eu",
            name = "Frankfurt · DataPacket",
            location = "Germany · Central Europe",
            category = SpeedCategory.RAW_INTL,
            pingUrl = "https://fra.download.datapacket.com/",
            downloadUrl = "https://fra.download.datapacket.com/100mb.bin",
            fallbackDownloadUrl = "https://lon1-eri.speedtest.network.ovh.net/speedtest/downloading",
            uploadUrl = "https://lon1-eri.speedtest.network.ovh.net/speedtest/upload",
            sponsor = "DataPacket",
            countryCode = "DE",
            region = "Europe",
            manualOnly = true
        ),
        SpeedServer(
            id = "dp_nl",
            name = "Amsterdam · DataPacket",
            location = "Netherlands · Europe",
            category = SpeedCategory.RAW_INTL,
            pingUrl = "https://ams.download.datapacket.com/",
            downloadUrl = "https://ams.download.datapacket.com/100mb.bin",
            fallbackDownloadUrl = "https://lon1-eri.speedtest.network.ovh.net/speedtest/downloading",
            uploadUrl = "https://lon1-eri.speedtest.network.ovh.net/speedtest/upload",
            sponsor = "DataPacket",
            countryCode = "NL",
            region = "Europe",
            manualOnly = true
        ),
        ovhOstServer(
            id = "ovh_syd",
            name = "Sydney · OVHcloud",
            location = "Australia · Oceania",
            countryCode = "AU",
            region = "Oceania",
            host = "syd1-sy2.speedtest.network.ovh.net",
            fallbackDownloadUrl = "https://sin1-sgp.speedtest.network.ovh.net/speedtest/downloading",
            manualOnly = true
        ),
        ovhOstServer(
            id = "ovh_was",
            name = "US East · OVHcloud",
            location = "USA · Virginia",
            countryCode = "US",
            region = "Americas",
            host = "was1-vin.speedtest.network.ovh.net",
            fallbackDownloadUrl = "https://nyc.download.datapacket.com/100mb.bin",
            manualOnly = true
        ),
        SpeedServer(
            id = "dp_nyc",
            name = "New York · DataPacket",
            location = "USA · East Coast",
            category = SpeedCategory.RAW_INTL,
            pingUrl = "https://nyc.download.datapacket.com/",
            downloadUrl = "https://nyc.download.datapacket.com/100mb.bin",
            fallbackDownloadUrl = "https://was1-vin.speedtest.network.ovh.net/speedtest/downloading",
            uploadUrl = "https://was1-vin.speedtest.network.ovh.net/speedtest/upload",
            sponsor = "DataPacket",
            countryCode = "US",
            region = "Americas",
            manualOnly = true
        )
    )

    private fun bdIspServer(id: String, sponsor: String, city: String, host: String) = SpeedServer(
        id = id,
        name = sponsor,
        location = "$city · BD",
        category = SpeedCategory.CACHE_BDIX,
        pingUrl = "https://$host/",
        downloadUrl = "https://$host/download?size=25000000",
        fallbackDownloadUrl = "http://$host/download?size=25000000",
        uploadUrl = "https://$host/upload",
        sponsor = sponsor,
        countryCode = "BD",
        region = city
    )

    // Curated live-verified major Bangladesh ISP dedicated speedtest servers + Cloudflare Dhaka Edge
    val cacheBdixServers = listOf(
        SpeedServer(
            id = "cf_dac_bdix",
            name = "Cloudflare Dhaka (DAC)",
            location = "Dhaka · Local Edge & BDIX",
            category = SpeedCategory.CACHE_BDIX,
            pingUrl = "https://speed.cloudflare.com/__down?bytes=0",
            downloadUrl = "https://speed.cloudflare.com/__down?bytes=50000000",
            fallbackDownloadUrl = "https://speed.cloudflare.com/__down?bytes=25000000",
            uploadUrl = "https://speed.cloudflare.com/__up",
            sponsor = "Cloudflare",
            countryCode = "BD",
            region = "Dhaka"
        ),
        bdIspServer("bd_skyview", "Skyview Online Ltd", "Dhaka", "ookla.skyviewonline.com.prod.hosts.ooklaserver.net:8080"),
        bdIspServer("bd_amberit", "AmberIT Ltd", "Dhaka", "speedtest.amberit.com.bd:8080"),
        bdIspServer("bd_link3", "Link3 Technologies Ltd.", "Dhaka", "st.link3.net.prod.hosts.ooklaserver.net:8080"),
        bdIspServer("bd_carnival", "Carnival Internet", "Dhaka", "speedtest-dhk.carnival.com.bd.prod.hosts.ooklaserver.net:8080"),
        bdIspServer("bd_mime", "MiME Broadband", "Dhaka", "st.mimebd.com.prod.hosts.ooklaserver.net:8080"),
        bdIspServer("bd_summit_dhk", "Summit Communications Ltd", "Dhaka", "speedtest.summitiig.net:8080"),
        bdIspServer("bd_xeonbd", "XeonBD", "Dhaka", "speed.xeonbd.com:8080"),
        bdIspServer("bd_mazeda", "Mazeda Networks Ltd", "Dhaka", "speedtest.mazeda.net.prod.hosts.ooklaserver.net:8080"),
        bdIspServer("bd_banglalink", "Banglalink Digital", "Gazipur", "speedtest1.banglalink.net:8080"),
        bdIspServer("bd_grameencyber", "Grameen CyberNet Ltd", "Dhaka", "speedtest.grameencybernet.net.prod.hosts.ooklaserver.net:8080"),
        bdIspServer("bd_exord", "Exord Online", "Dhaka", "speedtest.exordonline.com.prod.hosts.ooklaserver.net:8080"),
        bdIspServer("bd_bbts", "BBTS", "Dhaka", "speedtest.bbts-online.net.prod.hosts.ooklaserver.net:8080"),
        bdIspServer("bd_summit_ctg", "Summit Communications Ltd", "Chattogram", "speedtest.ctg.summitiig.net:8080"),
        bdIspServer("bd_colbd", "Chittagong Online (COLBD)", "Chattogram", "speedtest.colbd.com:8080"),
        bdIspServer("bd_solbd", "SOL-BD", "Sylhet", "speedtest.sol-bd.com.prod.hosts.ooklaserver.net:8080")
    )

    // Verified live Bangladesh BDIX, local IXP, CDN & FTP nodes
    val bdixAndCacheNodes = listOf(
        BdixNodeStatus("Cloudflare Dhaka (DAC)", "speed.cloudflare.com", "Dhaka Edge Cache"),
        BdixNodeStatus("YouTube (GGC)", "www.youtube.com", "Google Global Cache"),
        BdixNodeStatus("Play Store (GGC)", "dl.google.com", "Play Store GGC"),
        BdixNodeStatus("Facebook / IG (FNA)", "www.facebook.com", "Meta Local Cache"),
        BdixNodeStatus("Netflix Open Connect", "www.netflix.com", "OCA Cache"),
        BdixNodeStatus("BDIX Core Node", "speed.bdix.net", "BDIX IXP"),
        BdixNodeStatus("CircleFTP Server", "circleftp.net", "BDIX FTP"),
        BdixNodeStatus("FTPBD Server", "ftpbd.net", "BDIX FTP"),
        BdixNodeStatus("SunPlex Media", "sunplex.net", "Movie CDN / BDIX"),
        BdixNodeStatus("XeonBD Mirror", "mirror.xeonbd.com", "BDIX Mirror"),
        BdixNodeStatus("BUET / BdREN", "www.buet.ac.bd", "Local BD Route"),
        BdixNodeStatus("Prothom Alo (BD)", "www.prothomalo.com", "Local Route")
    )

    // Live-verified game distribution CDN & LanCache domains
    val gameCacheTargets = listOf(
        GameCacheTarget(
            id = "gc_steam",
            platform = "Steam",
            domains = listOf(
                "lancache.steamcontent.com",
                "steampipe.akamaized.net",
                "cdn.cloudflare.steamstatic.com"
            )
        ),
        GameCacheTarget(
            id = "gc_epic",
            platform = "Epic Games",
            domains = listOf(
                "epicgames-download1.akamaized.net",
                "fastly-download.epicgames.com"
            )
        ),
        GameCacheTarget(
            id = "gc_riot",
            platform = "Riot / Valorant",
            domains = listOf(
                "valorant.dyn.riotcdn.net",
                "riotgamespatcher-a.akamaihd.net"
            )
        ),
        GameCacheTarget(
            id = "gc_ea",
            platform = "EA",
            domains = listOf(
                "origin-a.akamaihd.net",
                "eaassets-a.akamaihd.net"
            )
        )
    )

    // Complete 41 Bangladesh Essential Apps & Websites Checklist
    val defaultBdAppsList = listOf(
        SiteTarget("s_fb", "Facebook", "www.facebook.com", AppCategory.SOCIAL_VOIP,
            "Dominant BD platform; checks local FNA/CDN cache.",
            "বাংলাদেশের শীর্ষ প্ল্যাটফর্ম; লোকাল FNA ক্যাশ যাচাই করে।"),
        SiteTarget("s_msg", "Messenger", "www.messenger.com", AppCategory.SOCIAL_VOIP,
            "Heavy VoIP calls & media traffic.",
            "ভয়েস/ভিডিও কল ও মিডিয়া ট্র্যাফিক চেক করে।"),
        SiteTarget("s_wa", "WhatsApp", "web.whatsapp.com", AppCategory.SOCIAL_VOIP,
            "#1 messaging & VoIP calling app in BD.",
            "বাংলাদেশের ১ নম্বর চ্যাট ও কলিং অ্যাপ।"),
        SiteTarget("s_tg", "Telegram", "web.telegram.org", AppCategory.SOCIAL_VOIP,
            "Frequently throttled, slow on media, or blocked by BD ISPs.",
            "অনেক আইএসপিতে টেলিগ্রাম স্লো, থ্রটলড বা ব্লকড থাকে।"),
        SiteTarget("s_imo", "imo", "imo.im", AppCategory.SOCIAL_VOIP,
            "Massively popular voice/video call app across BD.",
            "বাংলাদেশে ভয়েস ও ভিডিও কলের জন্য ব্যাপক জনপ্রিয়।"),
        SiteTarget("s_ig", "Instagram", "www.instagram.com", AppCategory.SOCIAL_VOIP,
            "Reels & stories stress-test Meta CDN routing.",
            "রিলস ও ভিডিও স্ট্রিমিংয়ে CDN স্পিড যাচাই করে।"),
        SiteTarget("s_tt", "TikTok", "www.tiktok.com", AppCategory.SOCIAL_VOIP,
            "High-bandwidth short video; checks buffering & past blocks.",
            "শর্ট ভিডিও বাফারিং ও ব্যান্ডউইথ যাচাই করে।"),
        SiteTarget("s_x", "X (Twitter)", "x.com", AppCategory.SOCIAL_VOIP,
            "Often sensitive to ISP DNS & routing issues.",
            "অনেক সময় DNS ও রাউটিং সমস্যায় ধীর হয়।"),
        SiteTarget("s_snap", "Snapchat", "www.snapchat.com", AppCategory.SOCIAL_VOIP,
            "Media messaging & camera platform reachability.",
            "স্ন্যাপচ্যাট সার্ভার কানেক্টিভিটি যাচাই করে।"),
        SiteTarget("s_reddit", "Reddit", "www.reddit.com", AppCategory.SOCIAL_VOIP,
            "Historically blocked on mobile & several BD ISPs — top censorship check.",
            "অনেক মোবাইল ডেটা ও আইএসপিতে ব্লকড থাকে — সেরা সেন্সরশিপ চেক।"),
        SiteTarget("s_discord", "Discord", "discord.com", AppCategory.SOCIAL_VOIP,
            "Essential for gamers; checks TLS & voice gateway reachability.",
            "গেমারদের ভয়েস ও চ্যাট সার্ভার রেসপন্স চেক করে।"),

        SiteTarget("a_google", "Google", "www.google.com", AppCategory.AI_SEARCH,
            "Top visited site in BD; checks DNS & GGC local edge.",
            "সর্বাধিক ভিজিটেড সাইট; DNS ও GGC ক্যাশ চেক করে।"),
        SiteTarget("a_chatgpt", "ChatGPT", "chatgpt.com", AppCategory.AI_SEARCH,
            "Top-5 traffic driver in Bangladesh; tests international route.",
            "বাংলাদেশে শীর্ষ AI সাইট; আন্তর্জাতিক রাউটিং যাচাই করে।"),
        SiteTarget("a_gemini", "Google Gemini", "gemini.google.com", AppCategory.AI_SEARCH,
            "Google AI web/app endpoint latency & availability.",
            "গুগল জেমিনি সার্ভার স্পিড ও অ্যাক্সেস যাচাই করে।"),
        SiteTarget("a_claude", "Claude AI", "claude.ai", AppCategory.AI_SEARCH,
            "Developer & student AI platform; checks international TLS route.",
            "ডেভেলপার ও শিক্ষার্থীদের জনপ্রিয় AI প্ল্যাটফর্ম।"),
        SiteTarget("a_github", "GitHub", "github.com", AppCategory.AI_SEARCH,
            "Critical for devs; budget ISPs often have slow international GitHub speeds.",
            "ডেভেলপারদের জন্য জরুরি; অনেক আইএসপিতে GitHub ডাউনলোড ধীর থাকে।"),
        SiteTarget("a_cf", "Cloudflare 1.1.1.1", "one.one.one.one", AppCategory.AI_SEARCH,
            "Checks whether ISP blocks or throttles DoH/DoT or WARP.",
            "আইএসপি DoH/DoT বা WARP ব্লক করছে কি না তা যাচাই করে।"),

        SiteTarget("v_yt", "YouTube", "www.youtube.com", AppCategory.STREAMING,
            "#2 site in BD; checks local GGC 4K cache latency.",
            "বাংলাদেশের ২য় শীর্ষ সাইট; লোকাল GGC ক্যাশ যাচাই করে।"),
        SiteTarget("v_nf", "Netflix", "www.netflix.com", AppCategory.STREAMING,
            "Checks Open Connect Appliance (OCA) peering.",
            "নেটফ্লিক্স OCA পিয়ারিং ও স্ট্রিমিং রেসপন্স চেক করে।"),
        SiteTarget("v_sp", "Spotify", "open.spotify.com", AppCategory.STREAMING,
            "Audio streaming latency & reachability.",
            "অডিও স্ট্রিমিং ল্যাটেন্সি যাচাই করে।"),
        SiteTarget("v_tw", "Twitch", "www.twitch.tv", AppCategory.STREAMING,
            "Live streaming — frequently buffers on budget BD ISPs.",
            "লাইভ স্ট্রিমিং; দুর্বল আইএসপিতে প্রায়ই বাফার করে।"),
        SiteTarget("v_hoichoi", "Hoichoi", "www.hoichoi.tv", AppCategory.STREAMING,
            "Popular Bengali OTT platform; regional CDN check.",
            "জনপ্রিয় বাংলা OTT প্ল্যাটফর্ম; রিজিওনাল CDN চেক।"),
        SiteTarget("v_chorki", "Chorki", "chorki.com", AppCategory.STREAMING,
            "Popular local Bangladeshi OTT platform (BDIX/local check).",
            "জনপ্রিয় বাংলাদেশি OTT; লোকাল/BDIX রাউটিং চেক।"),

        SiteTarget("g_ff", "Free Fire (Garena)", "ff.garena.com", AppCategory.GAMING,
            "Massively popular in BD; previously banned — verifies VPN-free access.",
            "বাংলাদেশে ব্যাপক জনপ্রিয়; আগে ব্যান ছিল — ভিপিএন ছাড়া চলছে কি না দেখুন।"),
        SiteTarget("g_pubg", "PUBG Mobile", "www.pubgmobile.com", AppCategory.GAMING,
            "Checks Singapore/Asia game routing & ISP ban status.",
            "সিঙ্গাপুর/এশিয়া রাউটিং ও আইএসপি ব্লক যাচাই করে।"),
        SiteTarget("g_efootball", "eFootball™ (Konami)", "www.konami.com", AppCategory.GAMING,
            "Highly sensitive to jitter & packet loss in BD.",
            "জিটার ও প্যাকেট লস হলে eFootball-এ ল্যাগ হয়।"),
        SiteTarget("g_roblox", "Roblox", "www.roblox.com", AppCategory.GAMING,
            "Multiplayer gaming platform reachability & latency.",
            "রবলক্স গেম সার্ভার ও ল্যাটেন্সি চেক।"),
        SiteTarget("g_codm", "Call of Duty: Mobile", "www.callofduty.com", AppCategory.GAMING,
            "FPS server route & latency check.",
            "FPS গেমিং সার্ভার কানেক্টিভিটি ও পিং চেক।"),
        SiteTarget("g_steam", "Steam", "store.steampowered.com", AppCategory.GAMING,
            "PC gaming store — verifies true download speed vs advertised plan.",
            "পিসি গেম ডাউনলোডে আসল প্যাকেজ স্পিড যাচাই করে।"),

        SiteTarget("f_bkash", "bKash", "www.bkash.com", AppCategory.FINTECH_SHOP,
            "#1 BD fintech app; critical local reachability test.",
            "বাংলাদেশের শীর্ষ ফিনটেক সেবা; লোকাল কানেক্টিভিটি চেক।"),
        SiteTarget("f_nagad", "Nagad", "nagad.com.bd", AppCategory.FINTECH_SHOP,
            "Major BD mobile banking gateway reachability.",
            "নগদ মোবাইল ব্যাংকিং সার্ভার কানেকশন চেক।"),
        SiteTarget("f_daraz", "Daraz", "www.daraz.com.bd", AppCategory.FINTECH_SHOP,
            "#1 BD e-commerce platform (Alibaba/Akamai CDN).",
            "শীর্ষ ই-কমার্স সাইট (Alibaba/Akamai CDN চেক)।"),
        SiteTarget("f_chaldal", "Chaldal", "chaldal.com", AppCategory.FINTECH_SHOP,
            "Top online grocery delivery in Bangladesh.",
            "জনপ্রিয় অনলাইন গ্রোসারি ডেলিভারি সাইট।"),
        SiteTarget("f_fp", "Foodpanda", "www.foodpanda.com.bd", AppCategory.FINTECH_SHOP,
            "Food delivery app/site latency check.",
            "ফুডপ্যান্ডা লোকাল রেসপন্স টাইম চেক।"),
        SiteTarget("f_rokomari", "Rokomari", "www.rokomari.com", AppCategory.FINTECH_SHOP,
            "Bangladesh's leading online bookstore & shop.",
            "বাংলাদেশের শীর্ষ অনলাইন বইয়ের দোকান।"),
        SiteTarget("f_bikroy", "Bikroy", "bikroy.com", AppCategory.FINTECH_SHOP,
            "Popular local classifieds marketplace.",
            "জনপ্রিয় লোকাল কেনাবেচার প্ল্যাটফর্ম।"),
        SiteTarget("f_startech", "Star Tech", "www.startech.com.bd", AppCategory.FINTECH_SHOP,
            "High-traffic BD tech & PC retailer.",
            "দেশের জনপ্রিয় পিসি ও টেক শপ।"),
        SiteTarget("f_ryans", "Ryans Computers", "www.ryans.com", AppCategory.FINTECH_SHOP,
            "Major BD PC hardware store & local routing check.",
            "জনপ্রিয় কম্পিউটার শপ; লোকাল রাউটিং চেক।"),

        SiteTarget("n_palo", "Prothom Alo", "www.prothomalo.com", AppCategory.NEWS_LOCAL,
            "Most visited local news portal; tests BD DNS & uptime.",
            "সর্বাধিক পঠিত বাংলা নিউজ পোর্টাল; লোকাল DNS ও আপটাইম চেক।"),
        SiteTarget("n_tds", "The Daily Star", "www.thedailystar.net", AppCategory.NEWS_LOCAL,
            "Leading English news portal in Bangladesh.",
            "শীর্ষ ইংরেজি দৈনিক; বাংলাদেশ রাউট চেক।"),
        SiteTarget("n_bd24", "bdnews24", "bdnews24.com", AppCategory.NEWS_LOCAL,
            "Major 24/7 local news portal reachability.",
            "জনপ্রিয় অনলাইন নিউজ পোর্টাল চেক।")
    )

    val speedConversionRows = listOf(
        1 to "0.125 MB/s (125 KB/s)",
        5 to "0.625 MB/s",
        8 to "1.0 MB/s",
        10 to "1.25 MB/s",
        16 to "2.0 MB/s",
        24 to "3.0 MB/s",
        40 to "5.0 MB/s",
        100 to "12.5 MB/s",
        1000 to "125 MB/s"
    )

    val gigabitHardwareTipsEn = listOf(
        "Dual-Band Gigabit Router" to "Wi-Fi 5 or Wi-Fi 6 router with 1000 Mbps WAN & LAN ports (needed for >100 Mbps BDIX/Cache).",
        "1GE XPON / GPON ONU" to "An original Gigabit optical ONU — cheap 100 Mbps FE ONUs cap your entire line below 95 Mbps.",
        "Cat6 Gigabit Ethernet Cable" to "Use genuine Cat6 cable between ONU, router, and PC/laptop.",
        "5 GHz Wi-Fi & 1DM+ Tip" to "Phone speed depends on Wi-Fi Link Speed. Connect to 5 GHz, and use 1DM+ instead of Chrome for multi-threaded fast downloads."
    )

    val gigabitHardwareTipsBn = listOf(
        "Dual-Band Gigabit রাউটার" to "Wi-Fi 5 বা Wi-Fi 6 Gigabit রাউটার (যার WAN/LAN পোর্ট 1000 Mbps সাপোর্টেড) ছাড়া 100+ Mbps BDIX/Cache স্পিড পাওয়া যায় না।",
        "1GE XPON / GPON Gigabit ONU" to "অরিজিনাল Gigabit ONU ব্যবহার করুন — 100 Mbps সাধারণ ONU-তে স্পিড 95 Mbps-এ আটকে যায়।",
        "অরিজিনাল CAT6 ক্যাবল" to "ONU থেকে রাউটার এবং PC/Laptop সংযোগের জন্য অরিজিনাল Gigabit CAT6 ক্যাবল ব্যবহার করুন।",
        "5 GHz Wi-Fi ও 1DM+ টিপস" to "মোবাইলে Wi-Fi Link Speed-এর ওপর স্পিড নির্ভর করে। 5 GHz ব্যান্ড ব্যবহার করুন এবং ফাস্ট ডাউনলোডের জন্য Chrome-এর বদলে 1DM+ অ্যাপ ব্যবহার করুন।"
    )

    val fullGuideEn = listOf(
        "1. Real Package Speed (Raw) vs Cache/BDIX" to "Raw International speed is your true internet plan for browsing, VoIP calls, VPN & global websites. Avoid Fast.com (it shows Netflix OCA Cache). Use Singapore, Hong Kong, Tokyo, OVH (proof.ovh.net), or Canada servers.",
        "2. Bangladesh Cache & BDIX Boost" to "Many BD ISPs deliver 100–1000 Mbps on BDIX FTP, YouTube/Play Store (GGC), Facebook/IG (FNA), and movie CDNs (MLWBD, Cinefreak, MLSBD, HDhub4U) even on a 10–20 Mbps Raw plan. Use Auto mode to measure both automatically.",
        "3. Evening Peak Hours (8 PM – 11 PM)" to "Budget ISPs often look fast in the morning/late night but congest in the evening. Compare tests across hours in the Report tab.",
        "4. Wi-Fi Router & Channel Quality" to "2.4 GHz Wi-Fi caps real speeds around 30–50 Mbps due to neighbor interference. Use the Quality tab's Channel Analyzer to switch to 5 GHz or the cleanest channel.",
        "5. Censorship, DNS & DPI Blocks" to "Run 'Scan All' in the Apps tab to verify Reddit, Telegram, Free Fire, PUBG, Discord, bKash, ChatGPT & GitHub. For DNS blocks, set Private DNS to 1dot1dot1dot1.cloudflare-dns.com."
    )

    val fullGuideBn = listOf(
        "1. আসল প্যাকেজ স্পিড (Raw) বনাম Cache/BDIX" to "ব্রাউজিং, ভয়েস/ভিডিও কল, VPN ও আন্তর্জাতিক সাইটের জন্য Raw স্পিডই আপনার আসল প্যাকেজ। Fast.com এড়িয়ে চলুন (এটি Netflix Cache স্পিড দেখায়)। Singapore, Hong Kong, Tokyo, OVH বা Canada সার্ভার দিয়ে Raw টেস্ট করুন।",
        "2. বাংলাদেশে Cache ও BDIX স্পিড" to "অনেক ISP 10–20 Mbps Raw প্যাকেজেও YouTube, Play Store (GGC), Facebook (FNA), BDIX FTP ও মুভি সাইটে (MLWBD, Cinefreak, MLSBD, HDhub4U) 100–1000 Mbps Cache স্পিড দেয়। Auto মোড চালিয়ে দুটোর পার্থক্য একসাথে দেখুন।",
        "3. পিক আওয়ার (8 PM – 11 PM) যাচাই" to "অনেক ISP সকালে বা গভীর রাতে ভালো স্পিড দিলেও সন্ধ্যায় স্লো হয়ে যায়। দিনের বিভিন্ন সময় টেস্ট করে Report ট্যাবে তুলনা করুন।",
        "4. রাউটার মান ও Channel নির্বাচন" to "2.4 GHz-এ আশেপাশের রাউটারের ভিড়ে স্পিড 30–50 Mbps-এ আটকে থাকে। Quality ট্যাবে Channel স্ক্যান করে 5 GHz বা সবচেয়ে ফাঁকা Channel বেছে নিন।",
        "5. সাইট/অ্যাপ ব্লক, DNS ও Proxy চেক" to "Apps ট্যাবে Reddit, Telegram, Free Fire, PUBG, Discord, bKash, ChatGPT ও GitHub চেক করুন। DNS ব্লক থাকলে ফোনের Private DNS-এ 1dot1dot1dot1.cloudflare-dns.com দিলেই VPN ছাড়া চলবে।"
    )
}

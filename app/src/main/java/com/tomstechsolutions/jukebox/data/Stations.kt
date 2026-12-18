package com.tomstechsolutions.jukebox.data

import com.tomstechsolutions.jukebox.t

/**
 * Built-in stations (checked 5/12/2026). Each one is looked up live on Radio Browser (radio-browser.info) by name when played,
 * so a station that changes its stream address keeps working; one that can't be found is shown as "Tạm Ngưng".
 */
object Stations {
    /** SBS Việt ngữ is a daily programme on SBS Radio 1 (SBS's own stream server). */
    val sbsViet = Station("SBS Tiếng Việt (SBS Radio 1)", "SBS Radio 1", "AU", "AUVN", "viet", "https://sbs-ice.streamguys1.com/sbs1-sbs-web", 0, "AAC")

    private val builtIn: List<Station> = listOf(
        sbsViet,
        Station("ABC NewsRadio", "ABC NewsRadio", "AU", "NAT", "news"),
        Station("ABC Radio National", "ABC Radio National", "AU", "NAT", "news"),
        Station("triple j", "triple j", "AU", "NAT", "pop"),
        Station("Double J", "Double J", "AU", "NAT", "pop"),
        Station("triple j Unearthed", "triple j Unearthed", "AU", "NAT", "pop"),
        Station("ABC Classic", "ABC Classic", "AU", "NAT", "classic"),
        Station("ABC Classic 2", "ABC Classic 2", "AU", "NAT", "classic"),
        Station("ABC Jazz", "ABC Jazz", "AU", "NAT", "jazz"),
        Station("ABC Country", "ABC Country", "AU", "NAT", "country"),
        Station("ABC Kids Listen", "ABC Kids listen", "AU", "NAT", "kids"),
        Station("SBS Radio 1", "SBS Radio 1", "AU", "NAT", "talk"),
        Station("SBS PopAsia", "SBS PopAsia", "AU", "NAT", "pop"),
        Station("SBS Chill", "SBS Chill", "AU", "NAT", "pop"),
        Station("ABC Sport", "ABC Sport", "AU", "NAT", "sport"),
        Station("ABC Melbourne 774", "ABC Radio Melbourne", "AU", "VIC", "talk"),
        Station("3AW 693", "3AW", "AU", "VIC", "talk"),
        Station("Gold 104.3", "Gold 104.3", "AU", "VIC", "classic"),
        Station("smoothfm 91.5", "Smooth FM 91.5", "AU", "VIC", "classic"),
        Station("3MBS 103.5", "3MBS", "AU", "VIC", "classic"),
        Station("Nova 100", "Nova 100", "AU", "VIC", "hits"),
        Station("KIIS 101.1", "KIIS 101.1", "AU", "VIC", "hits"),
        Station("Triple M 105.1", "Triple M Melbourne", "AU", "VIC", "hits"),
        Station("RSN 927", "RSN 927", "AU", "VIC", "sport"),
        Station("PBS 106.7", "PBS 106.7", "AU", "VIC", "community"),
        Station("Triple R 102.7", "3RRR", "AU", "VIC", "community"),
        Station("3CR 855", "3CR", "AU", "VIC", "community"),
        Station("3ZZZ 92.3", "3ZZZ", "AU", "VIC", "community"),
        Station("JOY 94.9", "JOY 94.9", "AU", "VIC", "community"),
        Station("ABC Ballarat", "ABC Ballarat", "AU", "VIC", "talk"),
        // 0.9.16 (như Tom's Car #460/#466): đủ các đài lớn của Melbourne
        Station("Fox FM 101.9", "Fox FM", "AU", "VIC", "hits"),
        Station("SEN 1116", "SEN 1116", "AU", "VIC", "sport"),
        Station("Magic 1278", "Magic 1278", "AU", "VIC", "classic"),
        Station("3MP 1377", "3MP", "AU", "VIC", "classic"),
        Station("Golden Days Radio 95.7", "Golden Days Radio", "AU", "VIC", "classic"),
        Station("RPP 98.7", "RPP FM", "AU", "VIC", "community"),
        Station("Eastern FM 98.1", "Eastern FM", "AU", "VIC", "community"),
        Station("Southern FM 88.3", "Southern FM", "AU", "VIC", "community"),
        Station("Vision Australia Radio 1179", "Vision Australia Radio", "AU", "VIC", "community"),
        Station("89.9 TheLight", "TheLight", "AU", "VIC", "community"),
        Station("SBS 1224 AM / 93.1 FM", "SBS Radio 2", "AU", "VIC", "talk"),
        Station("ABC Wimmera", "ABC Wimmera", "AU", "VIC", "talk"),
        Station("ABC Central Victoria", "ABC Central Victoria", "AU", "VIC", "talk"),
        Station("ABC South West Victoria", "ABC South West Victoria", "AU", "VIC", "talk"),
        Station("ABC Goulburn Murray", "ABC Goulburn Murray", "AU", "VIC", "talk"),
        Station("ABC Sydney 702", "702 ABC Sydney", "AU", "NSW", "talk"),
        Station("2GB 873", "2GB", "AU", "NSW", "talk"),
        Station("KIIS 1065", "KIIS 1065", "AU", "NSW", "hits"),
        Station("Nova 96.9", "Nova 96.9", "AU", "NSW", "hits"),
        Station("Triple M Sydney", "Triple M Sydney", "AU", "NSW", "hits"),
        Station("2Day FM 104.1", "2Day FM", "AU", "NSW", "hits"),
        Station("smoothfm 95.3", "Smooth FM 95.3", "AU", "NSW", "classic"),
        Station("WSFM 101.7", "WSFM", "AU", "NSW", "classic"),
        Station("2SER 107.3", "2SER", "AU", "NSW", "community"),
        Station("Hope 103.2", "Hope 103.2", "AU", "NSW", "community"),
        Station("ABC Newcastle", "ABC Radio Newcastle", "AU", "NSW", "talk"),
        Station("ABC Brisbane 612", "612 ABC Brisbane", "AU", "QLD", "talk"),
        Station("4BC 882", "4BC", "AU", "QLD", "talk"),
        Station("ABC Gold Coast", "ABC Radio Gold Coast", "AU", "QLD", "talk"),
        Station("Nova 106.9", "Nova 106.9", "AU", "QLD", "hits"),
        Station("KIIS 97.3", "KIIS 97.3", "AU", "QLD", "hits"),
        Station("Triple M Brisbane", "Triple M Brisbane", "AU", "QLD", "hits"),
        Station("Hot Tomato", "Hot Tomato", "AU", "QLD", "hits"),
        Station("4ZZZ 102.1", "4ZZZ", "AU", "QLD", "community"),
        Station("4MBS Classic FM", "4MBS", "AU", "QLD", "community"),
        Station("ABC Adelaide 891", "ABC Radio Adelaide", "AU", "SA", "talk"),
        Station("FIVEaa 1395", "FIVEaa", "AU", "SA", "talk"),
        Station("Mix 102.3", "Mix 102.3", "AU", "SA", "hits"),
        Station("Nova 91.9", "Nova 91.9", "AU", "SA", "hits"),
        Station("Triple M Adelaide 104.7", "Triple M Adelaide", "AU", "SA", "hits"),
        Station("Gold 1323", "Gold 1323", "AU", "SA", "classic"),
        Station("Three D Radio", "Three D Radio", "AU", "SA", "community"),
        // 0.9.16 (như Tom's Car #466): Đài Adelaide
        Station("ABC NewsRadio 972", "ABC NewsRadio", "AU", "SA", "news"),
        Station("Radio Adelaide 101.5", "Radio Adelaide", "AU", "SA", "community"),
        Station("Coast FM 88.7", "Coast FM 88.7", "AU", "SA", "community"),
        Station("SEN SA 1629", "SEN SA", "AU", "SA", "sport"),
        Station("RPH Adelaide 1197", "RPH Adelaide", "AU", "SA", "community"),
        Station("Vision Christian Radio 1611", "Vision Christian Radio", "AU", "SA", "community"),
        Station("triple j Adelaide 105.5", "triple j", "AU", "SA", "pop"),
        Station("SBS Adelaide 106.3", "SBS Radio 1", "AU", "SA", "talk"),
        Station("ABC South East SA", "ABC South East SA", "AU", "SA", "talk"),
        Station("ABC Riverland", "ABC Riverland", "AU", "SA", "talk"),
        Station("ABC Perth 720", "ABC Radio Perth", "AU", "WA", "talk"),
        Station("6PR 882", "6PR", "AU", "WA", "talk"),
        Station("Mix 94.5", "Mix 94.5", "AU", "WA", "hits"),
        Station("Nova 93.7", "Nova 93.7", "AU", "WA", "hits"),
        Station("RTRFM 92.1", "RTR FM", "AU", "WA", "community"),
        Station("6iX", "6iX", "AU", "WA", "classic"),
        Station("ABC Hobart 936", "ABC Radio Hobart", "AU", "TAS", "talk"),
        Station("ABC Northern Tasmania", "ABC Radio Northern Tasmania", "AU", "TAS", "talk"),
        Station("Edge Radio 99.3", "Edge Radio", "AU", "TAS", "community"),
        Station("ABC Darwin 105.7", "ABC Radio Darwin", "AU", "NT", "talk"),
        Station("Hot 100 Darwin", "Hot 100", "AU", "NT", "hits"),
        Station("Mix 104.9 Darwin", "Mix 104.9", "AU", "NT", "hits"),
        Station("Territory FM", "Territory FM", "AU", "NT", "hits"),
        Station("ABC Canberra 666", "ABC Radio Canberra", "AU", "ACT", "talk"),
        Station("2CC 1206", "2CC", "AU", "ACT", "talk"),
        Station("Mix 106.3", "Mix 106.3", "AU", "ACT", "hits"),
        Station("ArtSound FM 92.7", "ArtSound", "AU", "ACT", "community"),
        Station("2XX 98.3", "2XX", "AU", "ACT", "community"),
        Station("VOV1 – Thời Sự", "VOV1", "VN", "VOV", "news"),
        Station("VOV2 – Văn Hoá Xã Hội", "VOV2", "VN", "VOV", "talk"),
        Station("VOV3 – Âm Nhạc", "VOV3", "VN", "VOV", "pop"),
        Station("VOV Giao Thông Hà Nội", "VOV Giao Thong Ha Noi", "VN", "VOV", "talk"),
        Station("VOV Giao Thông TP.HCM", "VOV GT HCM", "VN", "VOV", "talk", "https://play.vovgiaothong.vn/live/gthcm/playlist.m3u8", 0, "AAC"),
        Station("Hà Nội FM 90", "FM HANOI 90", "VN", "HN", "talk"),
        Station("Hà Nội FM 96", "FM HANOI 96", "VN", "HN", "talk"),
        Station("Hải Phòng FM 102.2", "Hai Phong FM", "VN", "PROV", "talk"),
        Station("3ZZZ (Có Giờ Tiếng Việt)", "3ZZZ", "OS", "AUVN", "viet"),
        Station("Little Saigon Radio", "Little Saigon Radio", "OS", "OS", "viet"),
        Station("SEN Track", "SEN Track", "AU", "VIC", "sport"),
        Station("ABC Gippsland", "ABC Radio Gippsland", "AU", "VIC", "talk"),
        Station("1170 SEN Sydney", "1170 SEN", "AU", "NSW", "sport"),
        Station("ABC Illawarra", "ABC Radio Illawarra", "AU", "NSW", "talk"),
        Station("SENQ", "SENQ", "AU", "QLD", "sport"),
        Station("Smooth FM Brisbane", "Smooth FM Brisbane", "AU", "QLD", "classic"),
        Station("ABC Sunshine Coast", "ABC Radio Sunshine Coast", "AU", "QLD", "talk"),
        Station("Smooth FM Adelaide", "Smooth FM Adelaide", "AU", "SA", "classic"),
        Station("Smooth FM Perth", "Smooth FM Perth", "AU", "WA", "classic"),
        Station("7HO FM Hobart", "7HOFM", "AU", "TAS", "classic"),
        Station("Ultra 106.5 Hobart", "ultra106five", "AU", "TAS", "hits"),
        Station("ABC Alice Springs", "ABC Radio Alice Springs", "AU", "NT", "talk"),
        Station("SBS PopDesi", "SBS PopDesi", "AU", "NAT", "pop"),
        Station("Hà Nội Community Radio", "Hà Nội Community", "VN", "HN", "community"),
        Station("RFI Tiếng Việt", "RFI Tiếng Việt", "OS", "OS", "news"),
        Station("RVA Tiếng Việt (Vatican)", "RVA Vietnamese", "OS", "OS", "talk"),
        Station("Bolsa Radio", "Bolsa Radio VN", "OS", "OS", "viet"),
        Station("Saigon Houston AM900", "Saigon Houston AM900", "OS", "OS", "viet"),
        Station("Saigon Radio 106.3 FM", "Saigon Radio 106.3", "OS", "OS", "viet"),
        Station("Viet Washington DC", "VIET WASHINGTON DC", "OS", "OS", "viet", "http://varadio.serverroom.net:7968/;", 96, "MP3"),
        Station("Viet Radio 1560", "VIET RADIO 1560", "OS", "OS", "viet"),
        Station("TNT Atlanta Radio", "TNT Atlanta Radio", "OS", "OS", "viet"),
        Station("Kali Saigon", "KALI SAIGON", "OS", "OS", "viet"),
        Station("Zing Bolero", "ZING BOLERO", "VN", "VNET", "viet"),
        Station("M Radio Vietnam", "M Radio Vietnam", "VN", "VNET", "pop"),
        // 0.9.8 – Tiếng Việt Ở Úc. 5/12/2026: 2 link của Cherry Radio giờ cùng chạy về 1 luồng, nên gộp lại 1 đài
        Station("Cherry Radio (Melbourne)", "Cherry Radio", "AU", "AUVN", "viet", "https://cherryradio.com.au/stream/tin-tuc.mp3", 128, "MP3"),
        // 0.9.11 – có giờ tiếng Việt (coi mục Giờ Tiếng Việt); link thử 5/12/2026
        Station("4EB 98.1 (Brisbane)", "4EB", "AU", "AUVN", "viet", "https://playerservices.streamtheworld.com/api/livestream-redirect/4EB.mp3", 128, "MP3"),
        Station("2TripleO 98.5 (Radio 2ooo, Sydney)", "2TripleO", "AU", "AUVN", "viet", "https://playerservices.streamtheworld.com/api/livestream-redirect/2OOO.mp3", 128, "MP3"),
        // 0.9.8 – đài miền Nam. 5/12/2026: bỏ VOH (4 đài) và Đài Vĩnh Long – chỉ nghe được trong Việt Nam
        Station("VOV Mê Kông", "VOV Mekong", "VN", "VOV", "talk", "https://play.vovgiaothong.vn/live/mekong/playlist.m3u8", 0, "AAC"),
        Station("Đài Cần Thơ", "Can Tho", "VN", "PROV", "talk", "https://live.canthotv.vn/live/radiocs2/playlist.m3u8", 0, "AAC"),
        // 0.9.8 – Kênh Nhạc
        Station("Nostalgie (Nhạc Pháp Xưa)", "Radio Nostalgie France", "WW", "MUSIC", "classic", "https://streaming.nrjaudio.fm/oug7girb92oc?origine=tingfm", 128, "MP3"),
        Station("ICI 100% Chansons Françaises", "ICI 100% Chansons", "WW", "MUSIC", "classic", "https://icecast.radiofrance.fr/fbchansonfrancaise-hifi.aac", 192, "AAC"),
        Station("Radio Swiss Jazz", "Radio Swiss Jazz", "WW", "MUSIC", "jazz", "https://stream.srg-ssr.ch/srgssr/rsj/aac/192", 128, "AAC"),
        Station("Smooth Chill (Thư Giãn)", "Smooth Chill", "WW", "MUSIC", "relax", "https://media-ssl.musicradio.com/ChillMP3", 128, "MP3"),
        Station("ABC Classic 2 (Thính Phòng)", "ABC Classic 2", "WW", "MUSIC", "classical", "https://mediaserviceslive.akamaized.net/hls/live/2038317/classic2/index.m3u8", 252, "AAC"),
        // 0.9.10 – Kênh Nhạc · Hi-Fi (lossless FLAC and AAC 320; checked from the build machine)
        Station("Radio Paradise – Main Mix (FLAC)", "Radio Paradise FLAC", "WW", "HIFI", "hits", "https://stream.radioparadise.com/flac", 1411, "FLAC"),
        Station("Radio Paradise – Mellow (FLAC)", "Radio Paradise Mellow FLAC", "WW", "HIFI", "relax", "https://stream.radioparadise.com/mellow-flac", 1411, "FLAC"),
        Station("Radio Paradise – Rock (FLAC)", "Radio Paradise Rock FLAC", "WW", "HIFI", "classic", "https://stream.radioparadise.com/rock-flac", 1411, "FLAC"),
        Station("Radio Paradise – Global (FLAC)", "Radio Paradise Global FLAC", "WW", "HIFI", "relax", "https://stream.radioparadise.com/global-flac", 1411, "FLAC"),
        Station("Radio Paradise – Main Mix (AAC 320)", "Radio Paradise AAC 320", "WW", "HIFI", "hits", "https://stream.radioparadise.com/aac-320", 320, "AAC"),
        Station("Rondo Classic Klasu (FLAC, Thính Phòng)", "Rondo Classic Klasu", "WW", "HIFI", "classical", "https://iradio.fi/klasu.flac", 1411, "FLAC"),
        Station("FIP Hi-Fi", "FIP", "WW", "HIFI", "hits", "https://icecast.radiofrance.fr/fip-hifi.aac", 192, "AAC"),
        Station("France Musique Hi-Fi (Thính Phòng)", "France Musique", "WW", "HIFI", "classical", "https://icecast.radiofrance.fr/francemusique-hifi.aac", 192, "AAC"),
        Station("FIP Jazz Hi-Fi", "FIP Jazz", "WW", "HIFI", "jazz", "https://icecast.radiofrance.fr/fipjazz-hifi.aac", 192, "AAC"),
        Station("FIP Groove Hi-Fi", "FIP Groove", "WW", "HIFI", "pop", "https://icecast.radiofrance.fr/fipgroove-hifi.aac", 192, "AAC"),
        // 0.9.10 – Thánh Ca (no Vietnamese-language hymn radio streams were found; the Vietnamese hymn channels are on the Podcast page)
        Station("Thánh Ca Gregorian (Calm Radio)", "Calm Radio - Gregorian", "WW", "HYMN", "hymn", "http://streams.calmradio.com/api/103/128/stream", 128, "MP3"),
        Station("Thánh Ca Gregorian (Radio Art)", "Radio Art - Gregorian Chants", "WW", "HYMN", "hymn", "http://air.radioart.com/fGregorian_chants.mp3", 96, "MP3"),
        Station("Iowa Catholic Radio – Sacred Music", "Iowa Catholic Radio: Sacred Music", "WW", "HYMN", "hymn", "https://streaming.live365.com/a39922", 128, "MP3"),
        Station("Classical Catholic Radio", "Classical Catholic Radio", "WW", "HYMN", "hymn", "https://streaming.live365.com/a64105", 128, "MP3"),
        Station("Ave Maria Radio", "Ave Maria Radio - Ann Arbor, MI", "WW", "HYMN", "hymn", "https://streaming.live365.com/a57262", 320, "MP3"),
        Station("EWTN Catholic Radio", "EWTN Catholic Radio", "WW", "HYMN", "talk", "https://ewtn-ice.streamguys1.com/english-aac", 0, "AAC"),
        // 0.9.15 – Công Giáo tiếng Việt: Chân Lý Á Châu (Radio Veritas Asia, Ban Việt Ngữ – vietnamese.rvasia.org) · Radio Lòng Chúa Thương Xót @Hoa Kỳ
        // (radioltxc.org, Dòng Đền Tạ, Fort Smith; trên Zeno là "Divine Mercy Vietnamese Radio", trực tiếp 7 giờ sáng – 3 giờ 30 chiều Melbourne, ngoài giờ phát lại)
        Station("Chân Lý Á Châu (Radio Veritas Asia)", "Radio Veritas Asia Vietnamese", "OS", "HYMN", "viet", "https://livestream.rvasia.org:8443/Vietnamese.mp3", 128, "MP3"),
        Station("Radio Lòng Chúa Thương Xót @Hoa Kỳ", "Divine Mercy Vietnamese Radio", "OS", "HYMN", "viet", "https://stream.zeno.fm/acwm8eq8uy5tv", 0, "MP3"),
        // 0.9.15 – Nhạc Nhẹ & Hòa Tấu (piano, guitar, thính phòng; link thử trên máy build 13/12/2026)
        Station("Radio Art – Piano & Guitar", "Radio Art - Piano & Guitar", "WW", "CALM", "relax", "http://air.radioart.com/fPiano_and_guitar.mp3", 96, "MP3"),
        Station("Radio Art – Piano", "Radio Art - Piano", "WW", "CALM", "relax", "http://air.radioart.com/fPiano.mp3", 96, "MP3"),
        Station("Radio Art – Solo Instruments (Độc Tấu)", "Radio Art - Solo Instruments", "WW", "CALM", "classical", "http://air.radioart.com/fSolo_instruments.mp3", 96, "MP3"),
        Station("Radio Art – Solo Guitar", "Radio Art - Solo Guitar", "WW", "CALM", "relax", "http://air.radioart.com/fSolo_guitar.mp3", 96, "MP3"),
        Station("Radio Art – Guitar", "Radio Art - Guitar", "WW", "CALM", "relax", "http://air-tunein.radioart.com/fGuitar.mp3", 96, "MP3"),
        Station("Radio Art – Piano Trios (Tam Tấu)", "Radio Art - Piano Trios", "WW", "CALM", "classical", "http://air.radioart.com/fPiano_trios.mp3", 96, "MP3"),
        Station("Radio Art – Chopin", "Radio Art - Chopin", "WW", "CALM", "classical", "http://air.radioart.com/fChopin.mp3", 96, "MP3"),
        Station("Calm Radio – Solo Piano", "Calm Radio - Solo Piano", "WW", "CALM", "relax", "http://streams.calmradio.com:1228/", 128, "MP3"),
        Station("Chopin (Epic Piano)", "CHOPIN by Epic Piano", "WW", "CALM", "classical", "https://stream.epic-piano.com/chopin", 192, "MP3"),
        Station("Liszt (Epic Piano)", "LISZT by Epic Piano", "WW", "CALM", "classical", "https://stream.epic-piano.com/liszt", 192, "MP3"),
        Station("Classical Radio – Liszt", "Classical Radio - Liszt", "WW", "CALM", "classical", "https://drive.uber.radio/uber/crliszt/icecast.audio", 128, "MP3"),
        Station("Baroque Sonatas Radio", "Baroque Sonatas Radio", "WW", "CALM", "classical", "http://stream.laut.fm/baroque_sonatas_radio", 128, "MP3"),
        Station("Radio Swiss Classic", "Radio Swiss Classic", "WW", "CALM", "classical", "https://stream.srg-ssr.ch/srgssr/rsc_de/mp3/128", 128, "MP3"),
    )

    /** Stations Tom added himself with "Tự Thêm Đài" (name + stream link), kept in Prefs.customStations. */
    private var customCache: Pair<String, List<Station>> = "" to emptyList()
    fun custom(): List<Station> {
        val raw = com.tomstechsolutions.jukebox.Prefs.customStations.value
        if (raw != customCache.first) customCache = raw to raw.split('\n').mapNotNull { l ->
            val p = l.split('\t'); if (p.size < 2 || p[1].isBlank()) null else Station(p[0], p[0], "WW", "MINE", "mine", p[1].trim())
        }
        return customCache.second
    }
    fun addCustom(name: String, url: String) {
        val p = com.tomstechsolutions.jukebox.Prefs.customStations
        p.value = (p.value.split('\n').filter { it.isNotBlank() && !it.startsWith(name + "\t") } + "$name\t$url").joinToString("\n")
    }
    fun removeCustom(name: String) {
        val p = com.tomstechsolutions.jukebox.Prefs.customStations
        p.value = p.value.split('\n').filter { it.isNotBlank() && !it.startsWith(name + "\t") }.joinToString("\n")
    }

    val all: List<Station> get() = builtIn + custom()

    val auStates = listOf("VIC", "NSW", "QLD", "SA", "WA", "TAS", "NT", "ACT")

    /** 0.9.16: old names → new names (favourites, recently played, number buttons keep working). */
    val renamed = mapOf("Cruise 1323" to "Gold 1323", "FIVEaa" to "FIVEaa 1395", "Triple M Adelaide" to "Triple M Adelaide 104.7", "Triple M Melbourne" to "Triple M 105.1")

    fun groupName(g: String): String = when (g) {
        "NAT" -> t("Australia-Wide", "Toàn Úc")
        "VOV" -> "VOV"
        "VOH" -> "VOH"
        "HN" -> t("Hanoi", "Hà Nội")
        "PROV" -> t("Provinces", "Các Tỉnh")
        "VNET" -> t("Online Stations", "Đài Trên Mạng")
        "VIC" -> t("Melbourne Stations", "Đài Melbourne")
        "SA" -> t("Adelaide Stations", "Đài Adelaide")
        "AUVN" -> t("Vietnamese In Australia", "Tiếng Việt Tại Úc")
        "OS" -> t("Vietnamese Overseas", "Người Việt Hải Ngoại")
        "MUSIC" -> t("Music Channels", "Kênh Nhạc")
        "HIFI" -> t("Music Channels · Hi-Fi", "Kênh Nhạc · Hi-Fi")
        "HYMN" -> t("Hymns & Prayer", "Thánh Ca & Giờ Kinh")
        "CALM" -> t("Easy Listening & Instrumental", "Nhạc Nhẹ & Hòa Tấu")
        "MINE" -> t("Added By Me", "Đài Tự Thêm")
        else -> g
    }

    fun genreName(g: String): String = when (g) {
        "news" -> t("News", "Tin Tức")
        "talk" -> t("Talk", "Nói Chuyện")
        "pop" -> t("Pop", "Nhạc Trẻ")
        "hits" -> t("Hits", "Nhạc Hits")
        "classic" -> t("Classic Hits", "Nhạc Xưa")
        "sport" -> t("Sport", "Thể Thao")
        "community" -> t("Community", "Cộng Đồng")
        "jazz" -> "Jazz"
        "country" -> t("Country", "Đồng Quê")
        "kids" -> t("Kids", "Thiếu Nhi")
        "viet" -> t("Vietnamese", "Tiếng Việt")
        "classical" -> t("Classical", "Thính Phòng")
        "relax" -> t("Relax", "Thư Giãn")
        "mine" -> t("My Station", "Đài Của Tôi")
        "hymn" -> t("Hymns", "Thánh Ca")
        else -> g
    }
}

package com.tomstechsolutions.jukebox.data

import android.content.Context
import com.tomstechsolutions.jukebox.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A group of suggested channels, by their Apple Podcasts id (checked with tools/check_podcasts.py at build time). */
data class PodGroup(val key: String, val en: String, val vi: String, val ids: List<String>, val news: Boolean = false,
                    /** 0.9.14: channels found by name (search term → words the title must contain, without accents) – a channel that is gone is just left out. */
                    val terms: List<Pair<String, String>> = emptyList(), val books: Boolean = false) { val name get() = t(en, vi) }

/** The suggested channel groups on the Podcast page. */
object PodcastGroups {
    val list = listOf(
        // RFI 60' · RFI Tạp chí Đặc Biệt · RFA Việt Nam Tuần Này · SBS Việt ngữ (+ Chân Trời Mới trên SoundCloud)   (BBC Tiếng Việt, SBTN: chưa có trên Apple Podcasts)
        // 0.9.15 (như Tom's Car #369): + VnExpress Hôm Nay · VnExpress Giải Mã · Podcast Tuổi Trẻ Online · Tuổi Trẻ Tin Tức · RFI Tạp chí Việt Nam · RFI Tiêu Điểm ·
        // RFI Kinh Tế · VOV Thời Sự · SBS Gặp Gỡ Người Việt Ở Úc  (VOA Tiếng Việt ngưng ra tập từ 3/2025; BBC Tiếng Việt không có podcast)
        PodGroup("vnnews", "Vietnamese News", "Tin Tức Tiếng Việt", listOf("1571503601", "1574624782", "1731182745", "161320292",
            "1751444063", "1751444197", "1627456657", "6827050864", "1574625714", "1495218666", "1574625220", "1448565355", "1831187810"), news = true,
            terms = listOf("Nước Úc trong tuần" to "nuoc uc trong tuan", "Chuyện Việt Nam SBS" to "chuyen viet nam")),   // 0.9.16 (Tom's Car #469)
        // Vatican News Tiếng Việt ×2 · Radio Công Giáo · Lời Chúa Mỗi Ngày · 365 Ngày Cầu Nguyện (Dòng Tên) · 40 Ngày Kinh Thánh · Suy Niệm Tin Mừng · Cà Phê Lời Chúa ·
        // Bible in a Year · Catholic Answers Live · EWTN News Nightly · Word on Fire · FaithND Daily Gospel · Vatican & World News   (Chân Lý Á Châu, VietCatholic, VietVatican: chưa có)
        PodGroup("catholic", "Catholic", "Công Giáo", listOf("1551917143", "1676412067", "1587296543", "1853452424", "1884241839", "1555201608", "1586455389", "1801959745",
            "1539568321", "129684370", "1151970163", "1065019039", "1709182712", "1649296291",
            // 0.9.8: Suy Niệm Kinh Mân Côi · Radio TGP Hà Nội · Truyền Thông Dòng Tên · Tỉnh Dòng Chúa Cứu Thế Việt Nam
            "1856817410", "1486076129", "1584487075", "1579160895"),
            terms = listOf("Bài Giảng Hằng Tuần" to "bai giang hang tuan", "Vatican News Word of the day" to "vatican")),   // 0.9.16 (Tom's Car #469)
        // 0.9.10 Thánh Ca & Giờ Kinh: Thánh ca Dòng Xitô · Hymns of the Christian Church · Daily TV Mass · WSFI Catholic Radio
        // (5/12/2026: bỏ "Tình Ca – Kinh Nguyện Mỗi Ngày", trang đã khoá, báo 401)
        // 0.9.15: + tìm theo tên (Thánh ca tiếng Việt trên podcast rất ít; kênh nào không còn thì tự bỏ)
        PodGroup("hymns", "Hymns & Prayer", "Thánh Ca & Giờ Kinh", listOf("1516748346", "1896670849", "1503989676", "1861572093"), terms = listOf(
            "Thánh ca Giáng Sinh" to "thanh ca", "Thánh ca Công Giáo Việt Nam" to "thanh ca", "Gregorian chant" to "gregorian", "Sacred music podcast" to "sacred music",
            "Choral Evensong" to "evensong", "Catholic hymns" to "hymn", "Taizé prayer songs" to "taize")),
        // 7News Just In · 9News · ABC News Daily · ABC AM · ABC PM · ABC The World Today · SBS News In Depth · The Morning Edition (The Age) ·
        // The Splash (Herald Sun) · That's ACA (A Current Affair) · LiSTNR Melbourne Local News · 3AW Mornings · The Conversation Hour (ABC Melbourne)
        // (10 News: không còn podcast tin tức nào đang cập nhật)
        PodGroup("aunews", "Australian News", "Tin Tức Úc", listOf("1713274928", "1896828280", "1349523628", "297778503", "297778504", "297778505", "73329715", "1527948302",
            "1436450976", "1444390972", "1821376327", "1775573992", "291212440", "92455788", "1470018028"), news = true,
            terms = listOf("The Quicky" to "quicky", "The Front The Australian" to "the front", "The Update Nova" to "the update", "ABC News Daily" to "abc news daily")),   // 0.9.16 (Tom's Car #469)
        // Hài Úc: Have You Been Paying Attention? (kênh 10) · The Stand 10 For 10 · ABC COMEDY Presents · Nat & Shaun with Joel Creasey · Get Around Me (Billy D'Arcy)
        // (SBS ONE và 10 Comedy là kênh truyền hình, không có podcast hay luồng nghe riêng)
        // 0.9.15: + Fitzy, Wippa & Kate · Will and Woody · Hamish & Andy · The Chrissie Swan Show · Stav, Abby & Matt · Champagne Comedy · The Midlifers
        PodGroup("comedy", "Australian Comedy", "Hài Kịch Úc", listOf("1121926361", "1852311207", "1459332175", "350709505", "1455446173",
            "259660153", "1332884101", "213334232", "1076207687", "251557133", "1528934202", "1751242707"), news = true),
        // triple j J Files · Like A Version · Double J · ABC The Music Show · ABC Classics · Song Exploder · SBS Giọng Ca Việt Úc · RFI Tạp chí Âm Nhạc · Thánh Ca Dòng Xitô
        PodGroup("music", "Music", "Âm Nhạc", listOf("919801673", "364978669", "1441212236", "156556864", "1535418229", "788236947", "1868596227", "1495217848", "1516748346")),
        // 0.9.15 – Nhạc Nhẹ & Hòa Tấu: Piano Music (Ronald Johns) · Relaxing Piano Playlist · Restnote Calming Piano · Keyzen Piano · Calm Pills · YourClassical Daily Download ·
        // Classical Podcasts · Classical New York · Classical Guitar LPs · Classical Guitar Insider · tonebase Classical Guitar · Hidden Guzheng Echoes (đàn tranh)
        PodGroup("calm", "Easy Listening & Instrumental", "Nhạc Nhẹ & Hòa Tấu", listOf("879841586", "1557483436", "1896901947", "1896867567", "1173559723", "1035295402",
            "381153201", "1504286727", "1533529528", "622648929", "1435939939", "1880008932")),
        // 0.9.16 (Tom's Car #469): Kinh Doanh · Công Nghệ (iTnews) · Lịch Sử (True Blue History) – found by name when the page opens
        PodGroup("business", "Business", "Kinh Doanh", emptyList(), news = true, terms = listOf("How We Got Here Chris Kohler" to "how we got here", "Alan Kohler" to "kohler",
            "Business Weekend Ross Greenwood" to "business weekend", "Australian Investors Podcast" to "australian investors")),
        PodGroup("tech", "Technology", "Công Nghệ", listOf("1564014141")),
        PodGroup("history", "History", "Lịch Sử", listOf("1508857453")),
        // ABC Kids Listen: Play School · Story Salad · Little Yarns · ABC Classic Kids · Noisy by Nature · Short & Curly ·
        // Truyện cổ tích · Kho Truyện Cổ Tích · Kể Truyện Cho Bé · Truyện cổ tích và hát ru · Mr Bedtime Stories · Wow in the World · Story Pirates
        PodGroup("kids", "Kids", "Thiếu Nhi", listOf("1851914571", "1674951226", "1468817120", "1376821352", "1491841381", "1093699006",
            "1450698399", "1532630528", "1610576181", "1454826120", "1257569536", "1233834541", "719585944")),
        // Fonos · Kho Sách Nói · Sách Nói Mỗi Ngày · Truyện Ngắn Chọn Lọc · Truyện Ngắn (Nghe Kể) · Truyện Ngắn Thế Giới · Đọc Truyện Đêm Khuya (VOV, Đài Hà Nội) ·
        // Bóng Đèn Kể Chuyện · Chị Sophie Kể Chuyện · Nguyễn Ngọc Ngạn · Vua Truyện
        PodGroup("stories", "Vietnamese Stories & Audiobooks", "Kể Chuyện & Sách Nói Tiếng Việt", listOf("1571282770", "1505235567", "1573541336", "1651180294", "1833727223",
            "1538340531", "6814196004", "1702660933", "1567914655", "1671433065", "1734826819", "1517025287",
            // 0.9.8: Sách Nói Chất Lượng Cao (Voiz FM) · Đọc Truyện Đêm Khuya (Tạp chí Người Hà Nội)
            "1557045854", "1885468467")),
        // 0.9.14 – Sách Nói Trọn Bộ: whole famous books read in many parts (part 1 first, plays on by itself)
        PodGroup("books", "Whole Audiobooks", "Sách Nói Trọn Bộ", emptyList(), books = true, terms = listOf(
            "Hôm nay tôi đọc" to "hom nay toi doc", "Sherlock Holmes sách nói" to "sherlock", "Tuyển tập Sách nói Harry Potter" to "harry potter",
            "Mật Mã Da Vinci" to "da vinci", "Nhà giả kim Paulo Coelho" to "gia kim", "Hoàng Tử Bé bản đầy đủ" to "hoang tu be",
            "Không Gia Đình" to "khong gia dinh", "Giết Con Chim Nhại" to "chim nhai", "Sách Nói Tiểu Thuyết" to "tieu thuyet",
            "Truyện Full Audio" to "truyen full", "Nghe Sách Mỗi Ngày" to "nghe sach", "Trạm Sách Audio" to "tram sach")),
        // 0.9.14 – Đọc Truyện: short stories and readings (Đài Hà Nội, VOV …)
        PodGroup("readstory", "Story Reading", "Đọc Truyện", listOf("1520504264"), terms = listOf(
            "Đài Hà Nội Đọc truyện đêm khuya" to "doc truyen dem khuya", "VOV Đọc truyện đêm khuya" to "doc truyen dem khuya",
            "Góc Sách Nói" to "goc sach noi", "Thích Nghe Truyện" to "thich nghe truyen", "Truyện Của Bà Ngoại" to "ba ngoai",
            "Đọc truyện kinh điển đêm khuya" to "kinh dien", "Nằm nghe đọc truyện Hathaya" to "hathaya", "Read with me Hạnh" to "read with me",
            "Truyện Dài Truyện Ngắn Lộc Lá" to "truyen dai")),
        // 0.9.8 – Tìm Hiểu Nước Úc (SBS) · Du Học "Không Filter" (SBS) · Podcast VietNamNet · VOV Tin Nhanh 24h · VOV Khoa Học Công Nghệ ·
        // Have A Sip · Vietnam Innovators (Tiếng Việt) · Sức Khỏe & Lối Sống · Luyện Nghe Tiếng Anh Hàng Ngày
        PodGroup("vnlife", "Life, Health & Tech (Vietnamese)", "Đời Sống, Sức Khỏe & Công Nghệ", listOf("1721476059", "1875832810", "1695535499", "1448603366", "1449746571",
            "1540283905", "1552132023", "6833558221", "1708937417")),
        // 0.9.8 – English: BBC Global News · The Daily · The Daily Aus · Today in Focus · ABC News Top Stories · Conversations (ABC) ·
        // Casefile True Crime · Darknet Diaries · Hamish & Andy · TED Talks Daily
        PodGroup("english", "In English", "Tiếng Anh", listOf("135067274", "1200361736", "1552309889", "1440133626", "1668721389", "94688506",
            "998568017", "1296350485", "213334232", "160904630")),
    )

    /** News channels whose newest episode is older than this are left out (a news show that stopped is no use). */
    private const val NEWS_MAX_AGE_MS = 60L * 24 * 3600_000
    private val stale = HashSet<String>()

    private suspend fun lookup(ids: List<String>, news: Boolean): List<Podcast> {
        val got = LinkedHashMap<String, Podcast>()
        for (country in listOf("", "&country=vn", "&country=au")) {
            val need = ids.filter { it !in got }
            if (need.isEmpty()) break
            val o = try { JSONObject(Net.get("https://itunes.apple.com/lookup?id=${need.joinToString(",")}$country", 15000)) } catch (_: Exception) { continue }
            val a = o.optJSONArray("results") ?: continue
            for (k in 0 until a.length()) { val r = a.getJSONObject(k); val id = r.optString("collectionId"); if (r.optString("feedUrl").isNotBlank() && id in need) {
                val rel = try { Podcasts.parseDate(r.optString("releaseDate")) } catch (_: Exception) { 0L }
                if (news && rel > 0 && System.currentTimeMillis() - rel > NEWS_MAX_AGE_MS) { stale += id; got[id] = Podcast("", "", "", "", id); continue }
                got[id] = Podcast(r.optString("collectionName"), r.optString("artistName"), r.optString("feedUrl"), r.optString("artworkUrl600"), id) } }
        }
        return ids.mapNotNull { got[it] }.filter { it.feed.isNotBlank() }
    }

    private fun norm(x: String) = java.text.Normalizer.normalize(x.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

    /** 0.9.14: finds channels by name in the Vietnamese then Australian store; a title must contain the given words. */
    private suspend fun byTerms(terms: List<Pair<String, String>>): List<Podcast> {
        val out = ArrayList<Podcast>()
        for ((term, must) in terms) {
            val hit = listOf("vn", "au", "us").firstNotNullOfOrNull { c ->
                try { Podcasts.searchIn(term, c, 8).firstOrNull { norm(it.title).contains(must) && it.feed.isNotBlank() } } catch (_: Exception) { null } }
            if (hit != null && out.none { it.feed == hit.feed }) out += hit
        }
        return out
    }

    /** Looks the groups up (one request per group), keeping the answer for a day so the page opens fast. */
    suspend fun load(ctx: Context, onGroup: (String, List<Podcast>) -> Unit) = withContext(Dispatchers.IO) {
        val sp = ctx.getSharedPreferences("pod_groups7", Context.MODE_PRIVATE)
        val fresh = System.currentTimeMillis() - sp.getLong("time", 0) < 24 * 3600_000L
        var all = true
        for (g in list) {
            val cached = if (fresh) sp.getString(g.key, null)?.let { fromJson(it) } else null
            val l = if (!cached.isNullOrEmpty()) cached else (lookup(g.ids, g.news) + byTerms(g.terms)).distinctBy { it.feed }.also { if (it.isNotEmpty()) sp.edit().putString(g.key, toJson(it)).apply() else all = false }
            if (g.books) Books.markAuto(l)
            val l2 = if (g.key == "vnnews") l + chanTroiMoi(sp) else l
            withContext(Dispatchers.Main) { onGroup(g.key, l2) }
        }
        if (!fresh && all) sp.edit().putLong("time", System.currentTimeMillis()).apply()
    }

    /** Chân Trời Mới on SoundCloud (checked 29/11/2026): soundcloud.com/radio-ctm has only 2 posts from 2015, so its row opens SoundCloud;
     *  "Chân Trời Mới Media" (soundcloud.com/chantroimoimedia) has an RSS feed with its programmes, newest 06/2024. */
    private fun chanTroiMoi(@Suppress("UNUSED_PARAMETER") sp: android.content.SharedPreferences): List<Podcast> = listOf(
        Podcast("Chân Trời Mới Media", "Chân Trời Mới (SoundCloud)", "https://feeds.soundcloud.com/users/soundcloud:users:228720654/sounds.rss", "", "sc:chantroimoimedia"),
        Podcast("Radio Chân Trời Mới", "Mở trên SoundCloud", "https://soundcloud.com/radio-ctm", "", "sc:radio-ctm"))

    private fun toJson(l: List<Podcast>) = JSONArray().apply { l.forEach { put(JSONObject().put("t", it.title).put("a", it.author).put("f", it.feed).put("i", it.image).put("id", it.id)) } }.toString()
    private fun fromJson(s: String) = try { val a = JSONArray(s); (0 until a.length()).map { a.getJSONObject(it) }.map { Podcast(it.optString("t"), it.optString("a"), it.optString("f"), it.optString("i"), it.optString("id")) } } catch (_: Exception) { emptyList() }
}

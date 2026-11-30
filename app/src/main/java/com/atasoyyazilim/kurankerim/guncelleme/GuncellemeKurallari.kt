package com.atasoyyazilim.kurankerim.guncelleme

import java.net.URI
import org.json.JSONArray
import org.json.JSONObject

internal object GuncellemeKurallari {
    /**
     * Yayın listesi. "latest" yerine liste okunur: depoda uygulama dışı yayınlar da vardır
     * (ör. meal-ses-v1 ses paketi). Yalnız vX.Y.Z etiketli, taslak/ön sürüm olmayan yayınlar aday olur.
     */
    const val API = "https://api.github.com/repos/mmaapps/Kuran/releases?per_page=30"
    const val MAX_APK = 500L * 1024 * 1024
    private val ad = Regex("KuranKerim-([1-9][0-9]{0,8})\\.apk")
    private val etiket = Regex("v[0-9]+\\.[0-9]+\\.[0-9]+")
    private val ozet = Regex("sha256:[0-9a-fA-F]{64}")
    fun kod(dosya: String): Long? = ad.matchEntire(dosya)?.groupValues?.get(1)?.toLongOrNull()
    fun gecerliOzet(digest: String) = ozet.matches(digest)
    fun surum(tag: String): String? = if (etiket.matches(tag)) tag.drop(1) else null
    fun kaynakGecerli(url: String, tag: String, dosya: String): Boolean =
        surum(tag) != null && kod(dosya) != null &&
            url == "https://github.com/mmaapps/Kuran/releases/download/$tag/$dosya"
    private fun parcalar(v: String) = v.split('.').map { it.toLong() }
    /** Uygulama yayınları içinden en yüksek sürüm (etiket, taslak, ön sürüm denetimi). */
    fun uygulamaYayini(yayinlar: JSONArray): JSONObject? {
        var en: JSONObject? = null
        var enSurum: List<Long>? = null
        for (i in 0 until yayinlar.length()) {
            val j = yayinlar.optJSONObject(i) ?: continue
            if (j.optBoolean("draft") || j.optBoolean("prerelease")) continue
            val v = surum(j.optString("tag_name")) ?: continue
            val p = parcalar(v)
            val once = enSurum
            if (once == null || (0..2).firstOrNull { p[it] != once[it] }?.let { p[it] > once[it] } == true) { en = j; enSurum = p }
        }
        return en
    }
    fun yonlendirmeGecerli(url: String): Boolean = runCatching {
        val u = URI(url)
        u.scheme == "https" && u.userInfo == null && (u.port == -1 || u.port == 443) &&
            u.host in setOf("api.github.com","github.com","release-assets.githubusercontent.com","objects.githubusercontent.com")
    }.getOrDefault(false)
}

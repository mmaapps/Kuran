package com.atasoyyazilim.kurankerim.data

/**
 * Sûrelerin Türkçe yazımı (Diyanet İşleri meal başlıklarındaki yaygın imla). Yalnız başlık etiketidir;
 * Kur'an metni ve Tanzil metadata'sı değiştirilmez. Sıra Tanzil sûre sırasıyla aynıdır (1..114).
 */
object SureAdlari {
    val liste: List<String> = listOf(
        "Fâtiha", "Bakara", "Âl-i İmrân", "Nisâ", "Mâide", "En'âm", "A'râf", "Enfâl", "Tevbe", "Yûnus",
        "Hûd", "Yûsuf", "Ra'd", "İbrâhîm", "Hicr", "Nahl", "İsrâ", "Kehf", "Meryem", "Tâhâ",
        "Enbiyâ", "Hac", "Mü'minûn", "Nûr", "Furkân", "Şuarâ", "Neml", "Kasas", "Ankebût", "Rûm",
        "Lokmân", "Secde", "Ahzâb", "Sebe'", "Fâtır", "Yâsîn", "Sâffât", "Sâd", "Zümer", "Mü'min",
        "Fussılet", "Şûrâ", "Zuhruf", "Duhân", "Câsiye", "Ahkâf", "Muhammed", "Fetih", "Hucurât", "Kâf",
        "Zâriyât", "Tûr", "Necm", "Kamer", "Rahmân", "Vâkıa", "Hadîd", "Mücâdele", "Haşr", "Mümtehine",
        "Saf", "Cuma", "Münâfikûn", "Teğâbün", "Talâk", "Tahrîm", "Mülk", "Kalem", "Hâkka", "Meâric",
        "Nûh", "Cin", "Müzzemmil", "Müddessir", "Kıyâme", "İnsan", "Mürselât", "Nebe'", "Nâziât", "Abese",
        "Tekvîr", "İnfitâr", "Mutaffifîn", "İnşikâk", "Bürûc", "Târık", "A'lâ", "Gâşiye", "Fecr", "Beled",
        "Şems", "Leyl", "Duhâ", "İnşirâh", "Tîn", "Alak", "Kadir", "Beyyine", "Zilzâl", "Âdiyât",
        "Kâria", "Tekâsür", "Asr", "Hümeze", "Fîl", "Kureyş", "Mâûn", "Kevser", "Kâfirûn", "Nasr",
        "Tebbet", "İhlâs", "Felak", "Nâs"
    )

    fun ad(sure: Int): String = liste.getOrNull(sure - 1) ?: sure.toString()

    /** Aramada şapka/nokta farkını yok sayan sade biçim (yalnız arama içindir). */
    fun sade(metin: String): String {
        val tablo = mapOf('â' to 'a', 'î' to 'i', 'û' to 'u', 'Â' to 'a', 'Î' to 'i', 'Û' to 'u',
            'ı' to 'i', 'İ' to 'i', 'I' to 'i', 'ş' to 's', 'Ş' to 's', 'ğ' to 'g', 'Ğ' to 'g',
            'ü' to 'u', 'Ü' to 'u', 'ö' to 'o', 'Ö' to 'o', 'ç' to 'c', 'Ç' to 'c')
        return metin.map { tablo[it] ?: it.lowercaseChar() }.filter { it.isLetterOrDigit() }.joinToString("")
    }
}

package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import com.atasoyyazilim.kurankerim.data.SesAyarlari

/**
 * Hadis, ilmihal, dua anlamı ve abdest/namaz "Sesli anlat" için Türkçe sesli okuma.
 * Telefonun kendi ses motorunu kullanır: dosya yok, internet yok.
 *
 * KURAL: Buraya YALNIZCA TÜRKÇE metin verilir. Kur'an'ın ve duaların Arapçası TTS ile okunmaz.
 */
class SesliOkuyucu(context: Context, private val hazir: (turkceVar: Boolean) -> Unit = {}) :
    TextToSpeech.OnInitListener {

    /** false ise ekranda: "Telefon ayarlarından Türkçe ses verisini açın" (uygulama bir şey indirmez). */
    var turkceVar: Boolean = false
        private set

    private val uygulama=context.applicationContext
    private val tts = TextToSpeech(context.applicationContext, this)

    override fun onInit(durum: Int) {
        if (durum == TextToSpeech.SUCCESS) {
            val sonuc = tts.setLanguage(Locale.forLanguageTag("tr-TR"))
            // Yalnız cihazda kurulu, ağ gerektirmeyen Türkçe ses.
            val yerel = tts.voices?.firstOrNull { it.locale.language == "tr" && !it.isNetworkConnectionRequired && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
            turkceVar = sonuc >= TextToSpeech.LANG_AVAILABLE && yerel != null && tts.setVoice(yerel) == TextToSpeech.SUCCESS
        }
        hazir(turkceVar)
    }

    fun oku(metin: String, kimlik: String = "okuma") {
        if (turkceVar) { tts.setSpeechRate(SesAyarlari.hiz(uygulama)); tts.speak(metin, TextToSpeech.QUEUE_FLUSH, null, kimlik) }
    }

    fun siraya(metin: String, kimlik: String) {
        if (turkceVar) { tts.setSpeechRate(SesAyarlari.hiz(uygulama)); tts.speak(metin, TextToSpeech.QUEUE_ADD, null, kimlik) }
    }

    fun hiz(oran: Float) {
        tts.setSpeechRate(oran)
    }

    fun durdur() {
        tts.stop()
    }

    fun kapat() {
        turkceVar=false
        tts.stop()
        tts.shutdown()
    }
}

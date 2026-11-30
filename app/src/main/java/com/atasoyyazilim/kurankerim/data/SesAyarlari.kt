package com.atasoyyazilim.kurankerim.data

import android.content.Context

/** TTS motoru, her okuma öncesinde senkron olarak cihazdaki tercihi alır. */
object SesAyarlari {
    val HIZLAR=listOf(.75f,1f,1.25f,1.5f)
    private fun depo(c:Context)=c.getSharedPreferences("ses_ayarlari",Context.MODE_PRIVATE)
    fun agliTurkce(c:Context)=depo(c).getBoolean("turkce_ag_izni",false)
    fun agliTurkceKaydet(c:Context,izin:Boolean){depo(c).edit().putBoolean("turkce_ag_izni",izin).apply()}
    fun hiz(c:Context)=depo(c).getFloat("turkce_hiz",1f).takeIf{it in HIZLAR}?:1f
    fun kaydet(c:Context,hiz:Float){require(hiz in HIZLAR);depo(c).edit().putFloat("turkce_hiz",hiz).apply()}
}

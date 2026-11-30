package com.atasoyyazilim.kurankerim.data

import android.content.Context
import com.atasoyyazilim.kurankerim.ses.Hafiz
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** TTS motoru ve tilâvet servisi her okuma öncesinde senkron olarak cihazdaki tercihi alır. */
object SesAyarlari {
    val HIZLAR=listOf(.75f,1f,1.25f,1.5f)
    private val _degisim=MutableStateFlow(0)
    /** Ekranların yeniden okuması için sayaç (hâfız/meal sesi tercihi değişince artar). */
    val degisim=_degisim.asStateFlow()
    private fun depo(c:Context)=c.getSharedPreferences("ses_ayarlari",Context.MODE_PRIVATE)
    fun agliTurkce(c:Context)=depo(c).getBoolean("turkce_ag_izni",false)
    fun agliTurkceKaydet(c:Context,izin:Boolean){depo(c).edit().putBoolean("turkce_ag_izni",izin).apply()}
    fun hiz(c:Context)=depo(c).getFloat("turkce_hiz",1f).takeIf{it in HIZLAR}?:1f
    fun kaydet(c:Context,hiz:Float){require(hiz in HIZLAR);depo(c).edit().putFloat("turkce_hiz",hiz).apply()}
    fun hafiz(c:Context):Hafiz=Hafiz.bul(depo(c).getString("hafiz",null))
    fun hafizKaydet(c:Context,h:Hafiz){depo(c).edit().putString("hafiz",h.kimlik).apply();_degisim.update{it+1}}
    /** "Âyet + meal sesli": her âyetin tilâvetinden sonra meal seslendirmesi (paket kuruluysa). */
    fun mealSesli(c:Context)=depo(c).getBoolean("meal_sesli",false)
    fun mealSesliKaydet(c:Context,acik:Boolean){depo(c).edit().putBoolean("meal_sesli",acik).apply();_degisim.update{it+1}}
}

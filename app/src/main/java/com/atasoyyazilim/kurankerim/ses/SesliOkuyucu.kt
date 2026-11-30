package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.widget.Toast
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.SesAyarlari
import kotlinx.coroutines.*

/** Turkish explanations only. Local best-quality voice by default, optional network engine voice. */
class SesliOkuyucu(context:Context,private val hazir:(Boolean)->Unit={}){
    private val c=context.applicationContext
    private val handler=Handler(Looper.getMainLooper())
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var motor:TextToSpeech?=null
    private var kapali=false
    private var baslatildi=false
    private var nesil=0L
    var turkceVar=false
        private set
    var seciliSes:TurkceSesAdayi?=null
        private set
    init{
        motor=TextToSpeech(c){durum->
            handler.post{
                if(kapali)return@post
                baslatildi=durum==TextToSpeech.SUCCESS
                val t=motor
                if(baslatildi&&t!=null){
                    t.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
                        override fun onStart(utteranceId:String?){}
                        override fun onDone(utteranceId:String?){}
                        @Deprecated("Android compatibility") override fun onError(utteranceId:String?){hata(utteranceId)}
                        override fun onError(utteranceId:String?,errorCode:Int){hata(utteranceId)}
                    })
                    sec()
                }
                hazir(turkceVar)
            }
        }
        scope.launch{EzanServisi.durum.collect{if(it!=null)durdur()}}
    }
    private fun sec():Boolean{
        val t=motor?:return false
        if(kapali||!baslatildi)return false
        val sesler=runCatching{t.voices.orEmpty()}.getOrDefault(emptySet())
        val adaylar=sesler.map{v->TurkceSesAdayi(v.name,v.locale.language,v.locale.country,v.quality,v.latency,
            v.isNetworkConnectionRequired,!v.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))}
        val izin=SesAyarlari.agliTurkce(c)
        val secim=TurkceSesKurali.sirala(adaylar,izin).firstOrNull{a->
            val v=sesler.firstOrNull{it.name==a.ad}?:return@firstOrNull false
            runCatching{t.setVoice(v)==TextToSpeech.SUCCESS}.getOrDefault(false)
        }
        seciliSes=secim;turkceVar=secim!=null
        return turkceVar
    }
    private fun mesaj(id:Int){if(!kapali)Toast.makeText(c,id,Toast.LENGTH_SHORT).show()}
    private fun hata(id:String?){
        handler.post{
            if(!kapali&&id?.startsWith("$nesil:")==true){
                durdur();mesaj(R.string.turkce_ses_hata)
            }
        }
    }
    private fun gonder(metin:String,kimlik:String,ekle:Boolean){
        if(kapali)return
        if(!TurkceSesKurali.uygun(metin)){mesaj(R.string.turkce_ses_metin_hata);return}
        if(EzanServisi.durum.value!=null)return
        val t=motor?:return
        if(!sec()){hazir(false);mesaj(R.string.turkce_ses_hata);return}
        if(!ekle)durdur()
        TilavetServisi.duraklat()
        val parcalar=TurkceSesKurali.parcalar(metin,TextToSpeech.getMaxSpeechInputLength().coerceAtMost(3500))
        val params=Bundle().apply{
            putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_TIMEOUT_MS,"10000")
            putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_RETRIES_COUNT,"1")
        }
        t.setSpeechRate(SesAyarlari.hiz(c))
        t.setPitch(1f)
        for((i,p) in parcalar.withIndex()){
            if(t.speak(p,if(i==0&&!ekle)TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,params,
                "$nesil:$kimlik:$i")!=TextToSpeech.SUCCESS){
                durdur();mesaj(R.string.turkce_ses_hata);break
            }
        }
    }
    fun oku(metin:String,kimlik:String="okuma")=gonder(metin,kimlik,false)
    fun siraya(metin:String,kimlik:String)=gonder(metin,kimlik,true)
    fun hiz(oran:Float){motor?.setSpeechRate(oran)}
    fun durdur(){nesil++;motor?.stop()}
    fun kapat(){
        if(kapali)return
        kapali=true;turkceVar=false;seciliSes=null
        scope.cancel();durdur();motor?.shutdown();motor=null
    }
}

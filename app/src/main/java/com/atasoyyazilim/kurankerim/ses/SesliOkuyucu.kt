package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.SesAyarlari
import kotlinx.coroutines.*

/**
 * Yalnız Türkçe açıklamalar. Önce derlemede üretilmiş paket içi doğal erkek sesi
 * (assets/ses/turkce/<anahtar>.mp3, tr-TR-AhmetNeural); kaydı olmayan bölümde yedek olarak
 * cihaz TTS'i (erkek ses tercihli). Arapça metin hiçbir yolda seslendirilmez.
 */
class SesliOkuyucu(context:Context,private val hazir:(Boolean)->Unit={}){
    private val c=context.applicationContext
    private val handler=Handler(Looper.getMainLooper())
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var motor:TextToSpeech?=null
    private var kapali=false
    private var baslatildi=false
    private var nesil=0L
    private var oyuncu:MediaPlayer?=null
    private val kuyruk=ArrayDeque<String>()
    private var calisiyor=false
    /** Paket içi Türkçe kayıt var mı (en az bir bölüm). */
    val paketli:Boolean=paketDosyalari(c).isNotEmpty()
    var turkceVar=paketli
        private set
    var seciliSes:TurkceSesAdayi?=null
        private set
    init{
        if(paketli)handler.post{if(!kapali)hazir(true)}
        motor=TextToSpeech(c){durum->
            handler.post{
                if(kapali)return@post
                baslatildi=durum==TextToSpeech.SUCCESS
                val t=motor
                if(baslatildi&&t!=null){
                    t.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
                        override fun onStart(utteranceId:String?){}
                        override fun onDone(utteranceId:String?){ttsBitti(utteranceId)}
                        @Deprecated("Android compatibility") override fun onError(utteranceId:String?){hata(utteranceId)}
                        override fun onError(utteranceId:String?,errorCode:Int){hata(utteranceId)}
                    })
                    sec()
                }
                if(!paketli)hazir(turkceVar)
            }
        }
        scope.launch{EzanServisi.durum.collect{if(it!=null)durdur()}}
    }
    private fun sec():Boolean{
        val t=motor?:return false
        if(kapali||!baslatildi)return false
        val sesler=runCatching{t.voices.orEmpty()}.getOrDefault(emptySet())
        val adaylar=sesler.map{v->val oz=v.features.orEmpty()
            TurkceSesAdayi(v.name,v.locale.language,v.locale.country,v.quality,v.latency,
            v.isNetworkConnectionRequired,!oz.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED),
            TurkceSesKurali.erkekMi(v.name,oz))}
        val izin=SesAyarlari.agliTurkce(c)
        val secim=TurkceSesKurali.sirala(adaylar,izin).firstOrNull{a->
            val v=sesler.firstOrNull{it.name==a.ad}?:return@firstOrNull false
            runCatching{t.setVoice(v)==TextToSpeech.SUCCESS}.getOrDefault(false)
        }
        seciliSes=secim;turkceVar=paketli||secim!=null
        return secim!=null
    }
    private fun mesaj(id:Int){if(!kapali)Toast.makeText(c,id,Toast.LENGTH_SHORT).show()}
    private fun hata(id:String?){
        handler.post{
            if(!kapali&&id?.startsWith("$nesil:")==true){
                durdur();mesaj(R.string.turkce_ses_hata)
            }
        }
    }
    private fun ttsBitti(id:String?){
        handler.post{
            if(!kapali&&id!=null&&id.startsWith("$nesil:")&&id.endsWith(":son"))sonraki(nesil)
        }
    }
    private fun gonder(bolumler:List<String>,kimlik:String,ekle:Boolean){
        if(kapali)return
        val temiz=bolumler.map(TurkceSesKurali::normalize).filter{it.isNotEmpty()}
        if(temiz.isEmpty()||!temiz.all(TurkceSesKurali::uygun)){mesaj(R.string.turkce_ses_metin_hata);return}
        if(EzanServisi.durum.value!=null)return
        if(!ekle)durdur()
        TilavetServisi.duraklat()
        kuyruk.addAll(temiz)
        if(!calisiyor){calisiyor=true;sonraki(nesil)}
    }
    private fun sonraki(n:Long){
        if(kapali||n!=nesil)return
        if(EzanServisi.durum.value!=null){durdur();return}
        val metin=kuyruk.removeFirstOrNull()?:run{calisiyor=false;return}
        val dosya=TurkceSesKurali.anahtar(metin)+".mp3"
        if(dosya in paketDosyalari(c))cal(metin,dosya,n) else cihazla(metin,n)
    }
    private fun birak(){
        val m=oyuncu?:return
        oyuncu=null
        runCatching{m.setOnCompletionListener(null);m.setOnErrorListener(null);m.setOnPreparedListener(null)}
        runCatching{m.stop()};runCatching{m.release()}
    }
    private fun hizUygula(m:MediaPlayer,oran:Float){
        if(oran==1f&&!m.isPlaying)return
        runCatching{m.playbackParams=m.playbackParams.setSpeed(oran)}
    }
    private fun cal(metin:String,dosya:String,n:Long){
        birak()
        val m=MediaPlayer()
        oyuncu=m
        val tamam=runCatching{
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            c.assets.openFd("$KLASOR/$dosya").use{m.setDataSource(it.fileDescriptor,it.startOffset,it.length)}
            m.setOnPreparedListener{p->
                if(kapali||n!=nesil||oyuncu!==p)return@setOnPreparedListener
                hizUygula(p,SesAyarlari.hiz(c))
                if(!p.isPlaying)p.start()
            }
            m.setOnCompletionListener{p->if(oyuncu===p){birak();sonraki(n)}}
            m.setOnErrorListener{p,_,_->
                if(oyuncu===p){birak();if(n==nesil)cihazla(metin,n)}
                true
            }
            m.prepareAsync()
        }.isSuccess
        if(!tamam){birak();cihazla(metin,n)}
    }
    /** Paket kaydı yoksa: cihaz TTS'i (erkek ses tercihli). */
    private fun cihazla(metin:String,n:Long){
        if(kapali||n!=nesil)return
        val t=motor
        if(t==null||!sec()){mesaj(R.string.turkce_ses_hata);sonraki(n);return}
        val parcalar=TurkceSesKurali.parcalar(metin,TextToSpeech.getMaxSpeechInputLength().coerceAtMost(3500))
        val params=Bundle().apply{
            putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_TIMEOUT_MS,"10000")
            putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_RETRIES_COUNT,"1")
        }
        t.setSpeechRate(SesAyarlari.hiz(c))
        t.setPitch(1f)
        for((i,p) in parcalar.withIndex()){
            val id="$n:tts:$i"+if(i==parcalar.lastIndex)":son" else ""
            if(t.speak(p,TextToSpeech.QUEUE_ADD,params,id)!=TextToSpeech.SUCCESS){
                durdur();mesaj(R.string.turkce_ses_hata);return
            }
        }
    }
    fun oku(bolumler:List<String>,kimlik:String="okuma")=gonder(bolumler,kimlik,false)
    fun oku(metin:String,kimlik:String="okuma")=gonder(listOf(metin),kimlik,false)
    fun siraya(bolumler:List<String>,kimlik:String)=gonder(bolumler,kimlik,true)
    fun siraya(metin:String,kimlik:String)=gonder(listOf(metin),kimlik,true)
    fun hiz(oran:Float){motor?.setSpeechRate(oran);oyuncu?.let{if(it.isPlaying)hizUygula(it,oran)}}
    fun durdur(){
        nesil++;kuyruk.clear();calisiyor=false
        birak();motor?.stop()
    }
    fun kapat(){
        if(kapali)return
        kapali=true;turkceVar=false;seciliSes=null
        scope.cancel();durdur();motor?.shutdown();motor=null
    }
    companion object{
        const val KLASOR="ses/turkce"
        @Volatile private var dosyalar:Set<String>?=null
        /** Paket içi Türkçe MP3 adları (bir kez okunur). */
        fun paketDosyalari(c:Context):Set<String> = dosyalar ?: runCatching{
            c.assets.list(KLASOR).orEmpty().filter{it.endsWith(".mp3")}.toSet()
        }.getOrDefault(emptySet()).also{dosyalar=it}
    }
}

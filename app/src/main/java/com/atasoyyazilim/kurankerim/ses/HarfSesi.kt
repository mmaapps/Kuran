package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaDataSource
import kotlinx.coroutines.*
import com.atasoyyazilim.kurankerim.data.Harf

/** Paket içindeki tek harf kaydı. Yeni dokunma önceki sesi keser. Ana iş parçacığında kullanılır. */
class HarfSesi(context: Context) {
    private val c=context.applicationContext
    private var p:MediaPlayer?=null
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var istek:Job?=null
    private fun yol(h:Harf):String?=h.sesDosyasi.takeIf{it.matches(Regex("[0-9]{2}_[a-z]+\\.m4a"))}?.let{"ses/harf/$it"}
    fun varMi(h:Harf):Boolean=runCatching{val path=yol(h)?:return false;c.assets.openFd(path).use{true}}.getOrDefault(false)
    fun durdur(){istek?.cancel();istek=null;val once=p;p=null;once?.release()}
    fun kapat(){durdur();scope.cancel()}
    // Her eşleştirme dosyası yalnızca doğrulanmış Tanzil kelimesine karşılık gelir.
    private fun kelimeYolu(sure:Int,ayet:Int,sira:Int,metin:String):String?=runCatching{
        val id=KelimeSesKurali.kimlik(sure,ayet,sira)?:return null
        val json=c.assets.open("ses/kelime/$id.json").bufferedReader(Charsets.UTF_8).use{org.json.JSONObject(it.readText())}
        val dosya=json.getString("dosya")
        if(!KelimeSesKurali.uygun(metin,json.getString("metin"),id,dosya))return null
        val path="ses/kelime/$dosya"
        c.assets.openFd(path).use{}
        path
    }.getOrNull()
    fun kelimeVar(sure:Int,ayet:Int,sira:Int,metin:String)=KelimeSesPaketi.varMi(c)||CevrimiciKelimeSesi.mevcut(c)||kelimeYolu(sure,ayet,sira,metin)!=null
    fun kelimeCal(sure:Int,ayet:Int,sira:Int,metin:String,durum:(Int)->Unit){
        durdur()
        durum(1)
        istek=scope.launch{
            val veri=withContext(Dispatchers.IO){
                KelimeSesPaketi.ses(c,sure,ayet,sira,metin)
                    ?: if(kelimeYolu(sure,ayet,sira,metin)==null) CevrimiciKelimeSesi.ses(c,sure,ayet,sira,metin) else null
            }
            ensureActive()
            if(veri==null){oynat(kelimeYolu(sure,ayet,sira,metin),durum);return@launch}
            val kaynak=object:MediaDataSource(){
                override fun getSize()=veri.size.toLong()
                override fun readAt(position:Long,buffer:ByteArray,offset:Int,size:Int):Int{
                    if(position<0||position>=veri.size)return -1
                    val n=minOf(size,veri.size-position.toInt())
                    veri.copyInto(buffer,offset,position.toInt(),position.toInt()+n)
                    return n
                }
                override fun close(){}
            }
            baslat(durum){it.setDataSource(kaynak)}
        }
    }
    fun cal(h:Harf,durum:(Int)->Unit)=oynat(yol(h),durum)
    private fun oynat(path:String?,durum:(Int)->Unit){
        durdur()
        if(path==null){durum(4);return}
        if(!runCatching{c.assets.openFd(path).use{true}}.getOrDefault(false)){durum(4);return}
        baslat(durum){yeni->c.assets.openFd(path).use{fd->yeni.setDataSource(fd.fileDescriptor,fd.startOffset,fd.length)}}
    }
    private fun baslat(durum:(Int)->Unit,kaynak:(MediaPlayer)->Unit){
        val yeni=MediaPlayer()
        p=yeni
        try{
            yeni.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            kaynak(yeni)
            yeni.setOnPreparedListener{if(p===yeni){try{yeni.start();durum(2)}catch(_:Exception){durdur();durum(3)}}}
            yeni.setOnCompletionListener{if(p===yeni){durdur();durum(0)}}
            yeni.setOnErrorListener{_,_,_->if(p===yeni){durdur();durum(3)};true}
            durum(1)
            yeni.prepareAsync()
        }catch(_:Exception){durdur();durum(3)}
    }
}

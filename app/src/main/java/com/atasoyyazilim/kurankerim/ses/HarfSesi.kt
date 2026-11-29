package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.atasoyyazilim.kurankerim.data.Harf

/** Paket içindeki tek harf kaydı. Yeni dokunma önceki sesi keser. Ana iş parçacığında kullanılır. */
class HarfSesi(context: Context) {
    private val c=context.applicationContext
    private var p:MediaPlayer?=null
    private fun yol(h:Harf):String?=h.sesDosyasi.takeIf{it.matches(Regex("[0-9]{2}_[a-z]+\\.m4a"))}?.let{"ses/harf/$it"}
    fun varMi(h:Harf):Boolean=runCatching{val path=yol(h)?:return false;c.assets.openFd(path).use{true}}.getOrDefault(false)
    fun durdur(){val once=p;p=null;once?.release()}
    fun cal(h:Harf,durum:(Int)->Unit){
        durdur()
        val path=yol(h)
        if(path==null||!varMi(h)){durum(4);return}
        val yeni=MediaPlayer()
        p=yeni
        try{
            yeni.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            c.assets.openFd(path).use{fd->yeni.setDataSource(fd.fileDescriptor,fd.startOffset,fd.length)}
            yeni.setOnPreparedListener{if(p===yeni){try{yeni.start();durum(2)}catch(_:Exception){durdur();durum(3)}}}
            yeni.setOnCompletionListener{if(p===yeni){durdur();durum(0)}}
            yeni.setOnErrorListener{_,_,_->if(p===yeni){durdur();durum(3)};true}
            durum(1)
            yeni.prepareAsync()
        }catch(_:Exception){durdur();durum(3)}
    }
}

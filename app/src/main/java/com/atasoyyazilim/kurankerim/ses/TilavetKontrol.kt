package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import com.atasoyyazilim.kurankerim.data.MushafVerisi
import java.util.Locale

/** Screen owns controls only, never the playback engine. */
class TilavetKontrol(context:Context,veri:MushafVerisi){
    private val c=context.applicationContext
    private val adetler=veri.sureler.map{it.ayetSayisi}
    val durum=TilavetServisi.durum
    fun oynat(s:Int,a:Int,ms:Long=0){TilavetServisi.oynat(c,s,a,ms)}
    fun kullanilabilir(s:Int,a:Int):Boolean{
        if(TilavetKurallari.genelNo(adetler,s,a)==null)return false
        if(TilavetOynatici.cevrimici(c))return true
        return runCatching{c.assets.openFd(String.format(Locale.ROOT,"tilavet/%03d%03d.opus",s,a)).use{true}}.getOrDefault(false)
    }
    fun degistir(){
        if(TilavetServisi.varMi())TilavetServisi.degistir()
        else durum.value.let{if(it.sure>0)oynat(it.sure,it.ayet,it.ms)}
    }
    fun onceki(){TilavetServisi.onceki()}
    fun sonraki(){TilavetServisi.sonraki()}
    fun duraklat(){TilavetServisi.duraklat()}
}

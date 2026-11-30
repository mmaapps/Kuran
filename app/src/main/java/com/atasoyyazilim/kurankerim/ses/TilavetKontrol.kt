package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import com.atasoyyazilim.kurankerim.data.MushafVerisi
import java.util.Locale

/** Screen owns controls only, never the playback engine. */
class TilavetKontrol(context:Context,veri:MushafVerisi){
    private val c=context.applicationContext
    private val adetler=veri.sureler.map{it.ayetSayisi}
    val durum=TilavetServisi.durum
    fun oynat(s:Int,a:Int,ms:Long=0,mod:OynatmaModu=OynatmaModu.TILAVET,tek:Boolean=false){TilavetServisi.oynat(c,s,a,ms,mod,tek)}
    fun mealOynat(s:Int,a:Int,tek:Boolean){TilavetServisi.oynat(c,s,a,0,OynatmaModu.MEAL,tek)}
    fun mealHazir(s:Int,a:Int)=MealSesPaketi.dosya(c,s,a)!=null
    fun kullanilabilir(s:Int,a:Int):Boolean{
        if(TilavetKurallari.genelNo(adetler,s,a)==null)return false
        if(TilavetOynatici.cevrimici(c))return true
        return runCatching{c.assets.openFd(String.format(Locale.ROOT,"tilavet/%03d%03d.opus",s,a)).use{true}}.getOrDefault(false)
    }
    fun degistir(){
        if(TilavetServisi.varMi())TilavetServisi.degistir()
        else durum.value.let{if(it.sure>0)oynat(it.sure,it.ayet,it.ms,it.mod)}
    }
    fun onceki(){TilavetServisi.onceki()}
    fun sonraki(){TilavetServisi.sonraki()}
    fun tekrar(){TilavetServisi.tekrar()}
    fun duraklat(){TilavetServisi.duraklat()}
}

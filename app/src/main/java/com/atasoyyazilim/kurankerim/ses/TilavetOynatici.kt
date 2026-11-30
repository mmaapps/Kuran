package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.atasoyyazilim.kurankerim.data.KaldigimYer
import com.atasoyyazilim.kurankerim.data.MushafVerisi
import com.atasoyyazilim.kurankerim.data.SesAyarlari
import com.atasoyyazilim.kurankerim.data.TilavetKonumu
import com.atasoyyazilim.kurankerim.ses.TilavetKurallari.Faz
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Oynatma isteği: TILAVET = Arapça tilâvet (ayara göre ardından meal), MEAL = yalnız meal seslendirmesi. */
enum class OynatmaModu { TILAVET, MEAL }

data class TilavetDurumu(val sure:Int=0,val ayet:Int=0,val ms:Long=0,val toplam:Long=0,
    val caliyor:Boolean=false,val hazirlaniyor:Boolean=false,val hata:Boolean=false,val tamamlandi:Boolean=false,
    val faz:Faz=Faz.TILAVET,val mod:OynatmaModu=OynatmaModu.TILAVET,val tekrar:Boolean=false,
    val hafiz:Hafiz=Hafiz.VARSAYILAN,val mealYok:Boolean=false)

/** Gerçek âyet kaydı (yerel dosya öncelikli) ve isteğe bağlı paket içi meal seslendirmesi. Konum saklanır. */
class TilavetOynatici(context:Context,veri:MushafVerisi,private val mealGrubu:(Int,Int)->IntRange?={_,_->null}){
    private val c=context.applicationContext
    private val adetler=veri.sureler.map{it.ayetSayisi}
    private val ayetler=veri.tumAyetler
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val _durum=MutableStateFlow(TilavetDurumu())
    val durum=_durum.asStateFlow()
    private var indeks=-1
    private var kapali=false
    private var hata=false
    private var mealYok=false
    private var bitti=false
    private var oynatmaBasladi=false
    private var faz=Faz.TILAVET
    private var mod=OynatmaModu.TILAVET
    private var tek=false
    private var tekrar=false
    private var hafiz=Hafiz.VARSAYILAN
    private val player=ExoPlayer.Builder(c)
        .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(c,
            DefaultHttpDataSource.Factory().setConnectTimeoutMs(10000).setReadTimeoutMs(15000).setAllowCrossProtocolRedirects(false))))
        .build().apply{
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),true)
            setHandleAudioBecomingNoisy(true)
            setWakeMode(C.WAKE_MODE_LOCAL)
        }
    init{
        player.addListener(object:Player.Listener{
            override fun onEvents(p:Player,events:Player.Events){
                if(kapali)return
                guncelle()
                if(events.contains(Player.EVENT_IS_PLAYING_CHANGED))kaydet()
                if(events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)&&p.playbackState==Player.STATE_ENDED&&!bitti)ayetSonu()
            }
            override fun onPlayerError(error:PlaybackException){hata=true;guncelle();kaydet()}
        })
        scope.launch{
            var sayac=0
            while(isActive){delay(250);guncelle();if(++sayac%20==0&&player.isPlaying)kaydet()}
        }
    }
    private fun ayetSonu(){
        val a=ayetler.getOrNull(indeks)?:return
        // Birlikte çevrilmiş âyetlerde meal grubun son âyetinden sonra bir kez okunur.
        val grup=mealGrubu(a.sure,a.no)
        val mealVar=MealSesPaketi.dosya(c,a.sure,a.no)!=null&&(grup==null||a.no==grup.last)
        val atla=if(faz==Faz.MEAL&&mod==OynatmaModu.MEAL&&grup!=null)grup.last-a.no else 0
        when(TilavetKurallari.ayetSonu(faz,mod==OynatmaModu.TILAVET&&SesAyarlari.mealSesli(c),mealVar,tekrar,tek,indeks+atla>=ayetler.lastIndex)){
            TilavetKurallari.Sonraki.MealCal->kaynakCal(indeks,Faz.MEAL,0L)
            TilavetKurallari.Sonraki.Tekrarla->baslat(indeks,0L)
            TilavetKurallari.Sonraki.Bitir->{bitti=true;guncelle();kaydet()}
            TilavetKurallari.Sonraki.SonrakiAyet->baslat(indeks+1+atla,0L)
        }
    }
    private fun guncelle(){
        if(kapali)return
        val a=ayetler.getOrNull(indeks)?:return
        _durum.value=TilavetDurumu(a.sure,a.no,player.currentPosition.coerceAtLeast(0),
            player.duration.coerceAtLeast(0),player.isPlaying,player.playWhenReady&&player.playbackState==Player.STATE_BUFFERING,
            hata,bitti,faz,mod,tekrar,hafiz,mealYok)
    }
    private fun kaydet(){
        if(kapali||indeks !in ayetler.indices||!oynatmaBasladi||faz!=Faz.TILAVET)return
        val a=ayetler[indeks]
        yaz(c,TilavetKonumu(a.sure,a.no,player.currentPosition.coerceAtLeast(0)))
    }
    private fun yerel(s:Int,a:Int):String?{
        if(hafiz!=Hafiz.ALAFASY)return null
        val yol=String.format(Locale.ROOT,"tilavet/%03d%03d.opus",s,a)
        return yol.takeIf{runCatching{c.assets.openFd(it).use{true}}.getOrDefault(false)}
    }
    /** Âyetin başlangıç fazı: mod MEAL ise meal, değilse tilâvet. */
    private fun baslat(i:Int,ms:Long){
        if(kapali||i !in ayetler.indices)return
        kaydet()
        hafiz=SesAyarlari.hafiz(c)
        kaynakCal(i,if(mod==OynatmaModu.MEAL)Faz.MEAL else Faz.TILAVET,ms)
    }
    private fun kaynakCal(i:Int,yeniFaz:Faz,ms:Long){
        val a=ayetler[i]
        val no=TilavetKurallari.genelNo(adetler,a.sure,a.no)?:return
        indeks=i;faz=yeniFaz;hata=false;mealYok=false;bitti=false;oynatmaBasladi=false
        player.stop();player.clearMediaItems()
        val uri:String?=if(yeniFaz==Faz.MEAL){
            MealSesPaketi.dosya(c,a.sure,a.no)?.let{Uri.fromFile(it).toString()}.also{if(it==null)mealYok=true}
        }else yerel(a.sure,a.no)?.let{"asset:///$it"}?:if(cevrimici(c))hafiz.adres(no,a.sure,a.no) else null
        if(uri==null){hata=true;guncelle();return}
        player.setMediaItem(MediaItem.fromUri(uri),ms.coerceAtLeast(0))
        oynatmaBasladi=true
        player.prepare();player.play()
        guncelle()
    }
    fun oynat(sure:Int,ayet:Int,ms:Long=0,yeniMod:OynatmaModu=OynatmaModu.TILAVET,tekAyet:Boolean=false){
        val i=TilavetKurallari.genelNo(adetler,sure,ayet)?.minus(1)?:return
        mod=yeniMod;tek=tekAyet
        baslat(i,ms)
    }
    fun kullanilabilir(sure:Int,ayet:Int):Boolean{
        if(TilavetKurallari.genelNo(adetler,sure,ayet)==null)return false
        if(cevrimici(c))return true
        return runCatching{c.assets.openFd(String.format(Locale.ROOT,"tilavet/%03d%03d.opus",sure,ayet)).use{true}}.getOrDefault(false)
    }
    fun degistir(){
        if(kapali||indeks<0)return
        if(hata||bitti){baslat(indeks,if(bitti)0 else player.currentPosition);return}
        if(player.playWhenReady){duraklat()}else{player.play();guncelle()}
    }
    fun devamEt(){if(!kapali&&indeks>=0){if(hata||bitti)baslat(indeks,if(bitti)0 else player.currentPosition) else {player.play();guncelle()}}}
    fun konumaGit(ms:Long){if(!kapali&&indeks>=0&&player.duration>0){player.seekTo(ms.coerceIn(0L,player.duration));guncelle();kaydet()}}
    fun onceki(){if(indeks>0){tek=false;baslat(indeks-1,0)}}
    fun sonraki(){if(indeks in 0 until ayetler.lastIndex){tek=false;baslat(indeks+1,0)}}
    fun tekrarDegistir(){tekrar=!tekrar;guncelle()}
    fun duraklat(){if(!kapali){player.pause();guncelle();kaydet()}}
    fun kapat(){if(!kapali){kaydet();kapali=true;scope.cancel();player.release()}}
    companion object{
        private val yazma=Channel<Pair<Context,TilavetKonumu>>(Channel.UNLIMITED)
        private val kayitScope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
        init{kayitScope.launch{for((c,k) in yazma){runCatching{KaldigimYer(c).tilavetKaydet(k)}}}}
        private fun yaz(c:Context,k:TilavetKonumu){yazma.trySend(c to k)}
        fun cevrimici(c:Context)=c.getSharedPreferences("ses_ayarlari",Context.MODE_PRIVATE).getBoolean("cevrimici_tilavet",true)
        fun ayarla(c:Context,acik:Boolean){c.getSharedPreferences("ses_ayarlari",Context.MODE_PRIVATE).edit().putBoolean("cevrimici_tilavet",acik).apply()}
    }
}

package com.atasoyyazilim.kurankerim.ses

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.atasoyyazilim.kurankerim.MainActivity
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.IcerikDeposu
import com.atasoyyazilim.kurankerim.data.MealDeposu
import com.atasoyyazilim.kurankerim.data.MealKaynagi
import com.atasoyyazilim.kurankerim.data.MushafVerisi
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Explicit user-started foreground playback. No boot/restart/autoplay after process death. */
class TilavetServisi:Service(){
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var motor:TilavetOynatici?=null
    private var veri:MushafVerisi?=null
    private lateinit var oturum:MediaSession
    private var hazirlik:Job?=null
    private var gozlem:Job?=null
    private var bekleyen:Intent?=null
    private var bosSure:Job?=null
    private var sonBildirim=""
    private var sonMeta=""
    private var kapaniyor=false

    override fun onBind(intent:Intent?):IBinder?=null
    override fun onCreate(){
        super.onCreate()
        aktif=this
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(KANAL,getString(R.string.tilavet_kanal),NotificationManager.IMPORTANCE_LOW).apply{
            setSound(null,null);setShowBadge(false)
        })
        oturum=MediaSession(this,"KuranKerimTilavet").apply{
            setSessionActivity(ac())
            setCallback(object:MediaSession.Callback(){
                override fun onPlay(){if(!kapaniyor&&EzanServisi.durum.value==null)motor?.devamEt()}
                override fun onPause(){duraklat()}
                override fun onSkipToPrevious(){komut(ONCEKI)}
                override fun onSkipToNext(){komut(SONRAKI)}
                override fun onStop(){bitir()}
                override fun onSeekTo(pos:Long){motor?.konumaGit(pos)}
            })
            isActive=true
        }
    }

    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        if(kapaniyor)return START_NOT_STICKY
        val action=intent?.action
        when(action){
            BASLAT->{
                if(EzanServisi.durum.value!=null){bitir();return START_NOT_STICKY}
                val s=intent.getIntExtra("sure",0);val a=intent.getIntExtra("ayet",0)
                if(s !in 1..114||a !in 1..286){bitir();return START_NOT_STICKY}
                val d=TilavetDurumu(sure=s,ayet=a,hazirlaniyor=true)
                try{
                    if(Build.VERSION.SDK_INT>=29)startForeground(ID,bildirim(d),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
                    else startForeground(ID,bildirim(d))
                }catch(_:Exception){_durum.value=d.copy(hazirlaniyor=false,hata=true);bitir();return START_NOT_STICKY}
                _durum.value=d
                bekleyen=intent
                if(motor!=null)uygulaBekleyen() else if(hazirlik==null){
                    hazirlik=scope.launch{
                        val v=withContext(Dispatchers.IO){runCatching{IcerikDeposu(applicationContext).mushaf()}.getOrNull()}
                        val meal=withContext(Dispatchers.IO){runCatching{MealDeposu.oku(applicationContext,MealKaynagi.DIYANET)}.getOrNull()}
                        if(v==null){bitir();return@launch}
                        if(kapaniyor)return@launch
                        veri=v
                        val e=TilavetOynatici(applicationContext,v){s,a->meal?.grup(s,a)}
                        motor=e
                        uygulaBekleyen()
                        gozlem=scope.launch{
                            e.durum.collect{d->if(d.sure>0&&!kapaniyor)guncelle(d)}
                        }
                    }
                }
            }
            DURAKLAT->duraklat()
            DEGISTIR,ONCEKI,SONRAKI,TEKRAR->komut(action)
            DURDUR->bitir()
            else->bitir()
        }
        return START_NOT_STICKY
    }

    private fun uygulaBekleyen(){
        val i=bekleyen?:return
        bekleyen=null
        if(EzanServisi.durum.value!=null){bitir();return}
        val s=i.getIntExtra("sure",0);val a=i.getIntExtra("ayet",0)
        if(veri?.ayet(s,a)==null){bitir();return}
        val mod=if(i.getIntExtra("mod",0)==1)OynatmaModu.MEAL else OynatmaModu.TILAVET
        motor?.oynat(s,a,i.getLongExtra("ms",0L).coerceAtLeast(0L),mod,i.getBooleanExtra("tek",false))
    }
    private fun komut(action:String?){
        if(kapaniyor)return
        if(EzanServisi.durum.value!=null){duraklat();return}
        val e=motor?:return
        when(action){DEGISTIR->e.degistir();ONCEKI->e.onceki();SONRAKI->e.sonraki();TEKRAR->e.tekrarDegistir()}
    }
    private fun duraklat(){
        if(kapaniyor)return
        if(motor==null){bitir();return}
        motor?.duraklat()
    }
    private fun ac()=PendingIntent.getActivity(this,50,
        Intent(this,MainActivity::class.java).setAction(EYLEM_AC)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun eylem(action:String,code:Int)=PendingIntent.getService(this,code,
        Intent(this,TilavetServisi::class.java).setAction(action),PendingIntent.FLAG_IMMUTABLE)
    private fun baslik(d:TilavetDurumu):String{
        val s=veri?.sureler?.getOrNull(d.sure-1)?.latinAd?:getString(R.string.tilavet_kanal)
        return getString(R.string.tilavet_bildirim_baslik,s,d.ayet)
    }
    private fun altMetin(d:TilavetDurumu):String=when{
        d.hata&&d.mealYok->getString(R.string.meal_ses_yok_kisa)
        d.hata->getString(R.string.tilavet_hata)
        d.faz==TilavetKurallari.Faz.MEAL->getString(R.string.meal_ses_okuyan)
        else->d.hafiz.ad
    }
    private fun bildirim(d:TilavetDurumu):Notification{
        val caliyor=d.caliyor||d.hazirlaniyor
        return Notification.Builder(this,KANAL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(baslik(d))
            .setContentText(altMetin(d))
            .setContentIntent(ac())
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOngoing(caliyor)
            .setDeleteIntent(eylem(DURDUR,54))
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous,getString(R.string.onceki_ayet),eylem(ONCEKI,51)).build())
            .addAction(Notification.Action.Builder(if(caliyor)android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                getString(if(caliyor)R.string.duraklat else R.string.oynat),eylem(DEGISTIR,52)).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next,getString(R.string.sonraki_ayet),eylem(SONRAKI,53)).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,getString(R.string.tilavet_durdur),eylem(DURDUR,54)).build())
            .setStyle(Notification.MediaStyle().setMediaSession(oturum.sessionToken).setShowActionsInCompactView(0,1,2))
            .build()
    }
    private fun guncelle(d:TilavetDurumu){
        _durum.value=d
        val meta=baslik(d)+":"+d.toplam+":"+altMetin(d)
        if(meta!=sonMeta){
            sonMeta=meta
            oturum.setMetadata(MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE,baslik(d))
                .putString(MediaMetadata.METADATA_KEY_ARTIST,altMetin(d))
                .putLong(MediaMetadata.METADATA_KEY_DURATION,d.toplam)
                .build())
        }
        val state=when{
            d.hata->PlaybackState.STATE_ERROR
            d.hazirlaniyor->PlaybackState.STATE_BUFFERING
            d.caliyor->PlaybackState.STATE_PLAYING
            d.tamamlandi->PlaybackState.STATE_STOPPED
            else->PlaybackState.STATE_PAUSED
        }
        oturum.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_STOP or PlaybackState.ACTION_SEEK_TO)
            .setState(state,d.ms,if(d.caliyor)1f else 0f,SystemClock.elapsedRealtime())
            .build())
        val key=meta+":"+state
        if(key!=sonBildirim){
            sonBildirim=key
            getSystemService(NotificationManager::class.java).notify(ID,bildirim(d))
        }
        if(d.caliyor||d.hazirlaniyor){bosSure?.cancel();bosSure=null}
        else if(bosSure==null){
            bosSure=scope.launch{delay(120000);bitir()}
        }
    }
    private fun bitir(){
        if(kapaniyor)return
        kapaniyor=true
        motor?.kapat();motor=null
        scope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    override fun onDestroy(){
        kapaniyor=true
        motor?.kapat();motor=null
        scope.cancel()
        if(::oturum.isInitialized){oturum.isActive=false;oturum.release()}
        if(aktif===this){aktif=null;_durum.value=TilavetDurumu()}
        super.onDestroy()
    }
    companion object{
        const val EYLEM_AC="com.atasoyyazilim.kurankerim.TILAVET_AC"
        private const val BASLAT="tilavet.baslat"
        private const val DURAKLAT="tilavet.duraklat"
        private const val DEGISTIR="tilavet.degistir"
        private const val ONCEKI="tilavet.onceki"
        private const val SONRAKI="tilavet.sonraki"
        private const val DURDUR="tilavet.durdur"
        private const val TEKRAR="tilavet.tekrar"
        private const val KANAL="tilavet_oynatma"
        private const val ID=25
        private var aktif:TilavetServisi?=null
        private val _durum=MutableStateFlow(TilavetDurumu())
        val durum=_durum.asStateFlow()
        fun oynat(c:Context,s:Int,a:Int,ms:Long=0,mod:OynatmaModu=OynatmaModu.TILAVET,tek:Boolean=false){
            if(EzanServisi.durum.value!=null)return
            try{ContextCompat.startForegroundService(c,Intent(c,TilavetServisi::class.java).setAction(BASLAT)
                .putExtra("sure",s).putExtra("ayet",a).putExtra("ms",ms)
                .putExtra("mod",if(mod==OynatmaModu.MEAL)1 else 0).putExtra("tek",tek))}
            catch(_:Exception){_durum.value=TilavetDurumu(sure=s,ayet=a,hata=true)}
        }
        fun duraklat(){aktif?.duraklat()}
        fun degistir(){aktif?.komut(DEGISTIR)}
        fun onceki(){aktif?.komut(ONCEKI)}
        fun sonraki(){aktif?.komut(SONRAKI)}
        fun tekrar(){aktif?.komut(TEKRAR)}
        fun varMi()=aktif!=null
    }
}

package com.atasoyyazilim.kurankerim.ui.ekranlar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.atasoyyazilim.kurankerim.ses.KelimeSesPaketi
import com.atasoyyazilim.kurankerim.ses.CevrimiciKelimeSesi
import com.atasoyyazilim.kurankerim.ses.TilavetOynatici
import com.atasoyyazilim.kurankerim.ses.Hafiz
import com.atasoyyazilim.kurankerim.ses.MealSesPaketi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.*
import com.atasoyyazilim.kurankerim.ses.SesliOkuyucu
import com.atasoyyazilim.kurankerim.ui.bilesenler.AltSekmeCubugu
import com.atasoyyazilim.kurankerim.ui.nav.Ekran
import com.atasoyyazilim.kurankerim.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.util.Locale

private data class HazirIcerik(val ornek:String?,val harf:Int,val ezan:Int,val tilavet:Int)
@Composable
fun AyarlarEkrani(git:(Ekran)->Unit,guncelleme:()->Unit){
    val c=LocalContext.current
    val r=LocalTemaRenkleri.current
    val depo=remember(c){KaldigimYer(c.applicationContext)}
    val tema by depo.tema.collectAsState(initial=TemaSecimi.OTOMATIK)
    val boyut by depo.mushafYaziBoyutu.collectAsState(initial=28)
    var surukle by remember{mutableStateOf<Float?>(null)}
    val gorunen=surukle?.roundToInt()?:boyut
    var hiz by remember(c){mutableFloatStateOf(SesAyarlari.hiz(c))}
    var pencere by remember{mutableIntStateOf(0)}
    var sesHazir by remember{mutableStateOf<Boolean?>(null)}
    val scope=rememberCoroutineScope()
    var turkceAg by remember(c){mutableStateOf(SesAyarlari.agliTurkce(c))}
    var ornekOkuyucu by remember{mutableStateOf<SesliOkuyucu?>(null)}
    var agOnay by remember{mutableStateOf(false)}
    DisposableEffect(c,turkceAg){
        sesHazir=null
        val o=SesliOkuyucu(c){sesHazir=it}
        ornekOkuyucu=o
        onDispose{o.kapat();ornekOkuyucu=null}
    }
    if(agOnay)AlertDialog(onDismissRequest={agOnay=false},title={Text(stringResource(R.string.turkce_ag))},
        text={Text(stringResource(R.string.turkce_ag_onay))},
        confirmButton={TextButton(onClick={SesAyarlari.agliTurkceKaydet(c,true);turkceAg=true;agOnay=false}){Text(stringResource(R.string.turkce_ag_ac))}},
        dismissButton={TextButton(onClick={agOnay=false}){Text(stringResource(R.string.kapat))}})
    var onlineTilavet by remember(c){mutableStateOf(TilavetOynatici.cevrimici(c))}
    var onlineSes by remember(c){mutableStateOf(CevrimiciKelimeSesi.acik(c))}
    var paketAdet by remember{mutableIntStateOf(-1)}
    var paketIslem by remember{mutableStateOf(false)}
    var paketHata by remember{mutableStateOf(false)}
    LaunchedEffect(c){paketAdet=withContext(Dispatchers.IO){KelimeSesPaketi.sayi(c)}}
    val paketSec=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null&&!paketIslem){
            paketIslem=true
            scope.launch{
                try{paketAdet=withContext(Dispatchers.IO){KelimeSesPaketi.yukle(c,uri)}}
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(_:Exception){paketHata=true}
                finally{paketIslem=false}
            }
        }
    }
    if(paketHata)AlertDialog(onDismissRequest={paketHata=false},text={Text(stringResource(R.string.kelime_paket_hata))},confirmButton={TextButton(onClick={paketHata=false}){Text(stringResource(R.string.kapat))}})
    val hazir by produceState<HazirIcerik?>(null,c){
        value=withContext(Dispatchers.IO){
            val d=IcerikDeposu(c)
            val mushaf=d.mushaf()
            fun varMi(yol:String)=runCatching{c.assets.openFd(yol).use{}}.isSuccess
            val harf=runCatching{d.harfler().count{it.sesDosyasi.isNotBlank()&&varMi("ses/harf/"+it.sesDosyasi)}}.getOrDefault(0)
            val ezan=com.atasoyyazilim.kurankerim.vakit.Vakit.entries.mapNotNull{it.sesDosyasi}.distinct().count{varMi("ses/ezan/$it.m4a")}
            val tilavet=runCatching{c.assets.list("tilavet").orEmpty().count{it.matches(Regex("[0-9]{6}\\.opus"))}}.getOrDefault(0)
            HazirIcerik(mushaf?.ayet(1,2)?.arapca,harf,ezan,tilavet)
        }
    }
    val sesRev by SesAyarlari.degisim.collectAsState()
    val hafiz=remember(sesRev){SesAyarlari.hafiz(c)}
    val mealSesli=remember(sesRev){SesAyarlari.mealSesli(c)}
    val mealKaynagi by depo.meal.collectAsState(initial=MealKaynagi.VARSAYILAN)
    val mealIce=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)MealSesPaketi.iceAktar(c,uri)}
    if(pencere==1)AlertDialog(onDismissRequest={pencere=0},title={Text(stringResource(R.string.ayar_hafiz_sec))},text={
        Column(Modifier.selectableGroup()){
            Hafiz.entries.forEach{h->
                Row(Modifier.fillMaxWidth().heightIn(min=52.dp).selectable(hafiz==h,role=Role.RadioButton){SesAyarlari.hafizKaydet(c,h);pencere=0},verticalAlignment=Alignment.CenterVertically){
                    RadioButton(selected=hafiz==h,onClick=null)
                    Column(Modifier.padding(start=12.dp)){
                        Text(h.ad,fontFamily=Manrope,fontWeight=FontWeight.Bold)
                        Text(stringResource(if(h.mucevved)R.string.hafiz_mucevved else R.string.hafiz_murattal),fontFamily=Manrope,fontSize=12.sp)
                    }
                }
            }
        }
    },confirmButton={TextButton(onClick={pencere=0}){Text(stringResource(R.string.kapat))}})
    if(pencere==4)AlertDialog(onDismissRequest={pencere=0},title={Text(stringResource(R.string.ayar_meal))},text={
        Column(Modifier.selectableGroup()){
            MealKaynagi.entries.forEach{m->
                Row(Modifier.fillMaxWidth().heightIn(min=52.dp).selectable(mealKaynagi==m,enabled=m.hazir,role=Role.RadioButton){scope.launch{depo.mealKaydet(m)};pencere=0},verticalAlignment=Alignment.CenterVertically){
                    RadioButton(selected=mealKaynagi==m,onClick=null,enabled=m.hazir)
                    Column(Modifier.padding(start=12.dp)){
                        Text(stringResource(mealAdi(m)),fontFamily=Manrope,fontWeight=FontWeight.Bold)
                        Text(stringResource(mealAlt(m)),fontFamily=Manrope,fontSize=12.sp)
                    }
                }
            }
        }
    },confirmButton={TextButton(onClick={pencere=0}){Text(stringResource(R.string.kapat))}})
    if(pencere==2)AlertDialog(onDismissRequest={pencere=0},title={Text(stringResource(R.string.ayar_hiz))},text={
        Column{
            SesAyarlari.HIZLAR.forEach{n->
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(hiz==n,role=Role.RadioButton){SesAyarlari.kaydet(c,n);hiz=n;pencere=0},verticalAlignment=Alignment.CenterVertically){
                    RadioButton(selected=hiz==n,onClick=null)
                    Text(String.format(Locale.ROOT,"%.2fx",n),Modifier.padding(start=12.dp),fontFamily=Manrope)
                }
            }
        }
    },confirmButton={TextButton(onClick={pencere=0}){Text(stringResource(R.string.kapat))}})
    if(pencere==3)AlertDialog(onDismissRequest={pencere=0},title={Text(stringResource(R.string.ayar_widget))},text={Text(stringResource(R.string.ayar_widget_bekliyor))},confirmButton={TextButton(onClick={pencere=0}){Text(stringResource(R.string.kapat))}})
    Column(Modifier.fillMaxSize().background(r.zemin).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal))){
        LazyColumn(Modifier.fillMaxWidth().weight(1f),contentPadding=PaddingValues(start=16.dp,end=16.dp,top=18.dp,bottom=24.dp)){
            item{
                Text(stringResource(R.string.ayar_baslik),fontFamily=Manrope,fontSize=26.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
                AyarBaslik(R.string.ayar_gorunum)
                AyarKart{
                    Column(Modifier.padding(horizontal=16.dp,vertical=14.dp)){
                        Text(stringResource(R.string.ayar_tema),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.ExtraBold,color=r.metin)
                        Row(Modifier.fillMaxWidth().padding(top=10.dp).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            TemaSecimi.entries.forEach{t->
                                val shape=RoundedCornerShape(14.dp)
                                Column(Modifier.weight(1f).clip(shape).border(2.dp,if(tema==t)Renk.AltinKoyu else r.kenar,shape)
                                    .selectable(tema==t,role=Role.RadioButton){scope.launch{depo.temaKaydet(t)}}.padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                    Canvas(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(10.dp))){
                                        drawRect(if(t==TemaSecimi.GECE)GeceRenkleri.zemin else AcikRenkler.zemin)
                                        if(t==TemaSecimi.OTOMATIK)drawRect(GeceRenkleri.zemin,Offset(size.width/2,0f),Size(size.width/2,size.height))
                                        val bas=8.dp.toPx()
                                        drawRoundRect(if(t==TemaSecimi.GECE)Renk.Altin else Renk.YesilKoyu,Offset(bas,bas),Size((size.width-2*bas).coerceAtLeast(0f),14.dp.toPx()),CornerRadius(4.dp.toPx()))
                                        val renk=when(t){TemaSecimi.ACIK->Color(0xFFE0D6BE);TemaSecimi.GECE->Color(0xFF2E463C);else->Color(0xFFD9D2C0)}
                                        drawRoundRect(renk,Offset(bas,28.dp.toPx()),Size(size.width*.5f,6.dp.toPx()),CornerRadius(3.dp.toPx()))
                                        drawRoundRect(renk,Offset(bas,40.dp.toPx()),Size(size.width*.7f,6.dp.toPx()),CornerRadius(3.dp.toPx()))
                                    }
                                    Text(stringResource(when(t){TemaSecimi.ACIK->R.string.ayar_acik;TemaSecimi.GECE->R.string.ayar_gece;else->R.string.ayar_oto}),Modifier.padding(top=6.dp),fontFamily=Manrope,fontSize=12.5.sp,fontWeight=FontWeight.ExtraBold,color=r.metin)
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().padding(vertical=14.dp).height(1.dp).background(r.kenar))
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                            Text(stringResource(R.string.ayar_yazi),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.ExtraBold,color=r.metin)
                            Text(stringResource(R.string.ayar_sp,gorunen),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.ExtraBold,color=r.ikincil)
                        }
                        Slider(value=gorunen.toFloat(),onValueChange={surukle=it},onValueChangeFinished={
                            val n=gorunen;scope.launch{depo.mushafYaziBoyutuKaydet(n);surukle=null}
                        },valueRange=22f..40f,steps=17,colors=SliderDefaults.colors(thumbColor=Renk.AltinKoyu,activeTrackColor=Renk.AltinKoyu,inactiveTrackColor=r.kenar))
                        hazir?.ornek?.let{metin->
                            Text(metin,Modifier.fillMaxWidth().background(r.kagit,RoundedCornerShape(12.dp)).padding(horizontal=8.dp,vertical=4.dp),
                                style=TextStyle(fontFamily=MushafYazi,fontSize=gorunen.sp,lineHeight=(gorunen*1.9f).sp,color=r.baslik,textDirection=TextDirection.Rtl,textAlign=TextAlign.Center))
                        }
                    }
                }
                AyarBaslik(R.string.ayar_okuma_ses)
                AyarKart{
                    AyarSatir(R.string.ayar_hafiz,hafiz.kisaAd){pencere=1}
                    AyarAyirici()
                    AyarSatir(R.string.ayar_meal,stringResource(mealAdi(mealKaynagi))){pencere=4}
                    AyarAyirici()
                    Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Column(Modifier.weight(1f)){
                                Text(stringResource(R.string.meal_ses_baslik),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.Bold,color=r.metin)
                                Text(stringResource(R.string.meal_ses_ayar_alt),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                            }
                            Switch(checked=mealSesli,onCheckedChange={SesAyarlari.mealSesliKaydet(c,it)})
                        }
                        Text(stringResource(R.string.ok_ayet_meal_sesli_alt),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                        MealSesPaketSatiri(okuyucuRenkleri()){mealIce.launch(arrayOf("application/zip","application/octet-stream","application/x-zip-compressed"))}
                    }
                    AyarAyirici()
                    AyarSatir(R.string.ayar_hiz,String.format(Locale.ROOT,"%.2fx",hiz)){pencere=2}
                    AyarAyirici()
                    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
                        Text(stringResource(when{
                            sesHazir==null->R.string.ayar_kontrol
                            sesHazir==false->R.string.turkce_ses_yok
                            ornekOkuyucu?.paketli==true->R.string.turkce_paket_ses
                            ornekOkuyucu?.seciliSes?.ag==true->R.string.turkce_ag_ses
                            else->R.string.turkce_yerel_ses
                        }),Modifier.weight(1f),fontFamily=Manrope,fontSize=14.sp,fontWeight=FontWeight.Bold,color=r.metin)
                        TextButton(enabled=sesHazir==true,onClick={ornekOkuyucu?.oku(c.getString(R.string.turkce_ses_ornek))}){Text(stringResource(R.string.turkce_ses_dene))}
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text(stringResource(R.string.turkce_ag),fontFamily=Manrope,fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=r.ikincil)
                            Text(stringResource(R.string.turkce_ag_alt),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                        }
                        Switch(checked=turkceAg,onCheckedChange={if(it)agOnay=true else {SesAyarlari.agliTurkceKaydet(c,false);turkceAg=false}})
                    }
                    AyarAyirici()
                    AyarSatir(R.string.kelime_paket_yukle,if(paketIslem)stringResource(R.string.kelime_paket_islem) else if(paketAdet<0)stringResource(R.string.ayar_kontrol) else stringResource(R.string.kelime_paket_adet,paketAdet)){if(!paketIslem)paketSec.launch(arrayOf("application/zip","application/octet-stream","application/x-zip-compressed"))}
                    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text(stringResource(R.string.kelime_online),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.Bold,color=r.metin)
                            Text(stringResource(R.string.kelime_online_alt),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                        }
                        Switch(checked=onlineSes,onCheckedChange={onlineSes=it;CevrimiciKelimeSesi.ayarla(c,it)})
                    }
                    AyarAyirici()
                    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text(stringResource(R.string.tilavet_online),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.Bold,color=r.metin)
                            Text(stringResource(R.string.tilavet_online_alt),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                        }
                        Switch(checked=onlineTilavet,onCheckedChange={onlineTilavet=it;TilavetOynatici.ayarla(c,it)})
                    }
                    Text(stringResource(R.string.kelime_paket_atif),Modifier.padding(horizontal=16.dp,vertical=8.dp),fontFamily=Manrope,fontSize=11.sp,color=r.ikincil)
                }
                AyarBaslik(R.string.ayar_offline)
                AyarKart{
                    val yuklu=hazir?.ornek!=null
                    AyarIcerik(R.string.ayar_metin_font,stringResource(R.string.ayar_tum_sayfa),if(hazir==null)null else yuklu)
                    AyarAyirici()
                    AyarIcerik(R.string.ayar_tilavet,stringResource(R.string.ayar_tilavet_adet,hazir?.tilavet?:0),if(hazir==null)null else false)
                    AyarAyirici()
                    AyarIcerik(R.string.ayar_harf_ezan,stringResource(R.string.ayar_harf_ezan_adet,hazir?.harf?:0,hazir?.ezan?:0),if(hazir==null)null else (hazir!!.harf==28&&hazir!!.ezan==5))
                    AyarAyirici()
                    AyarIcerik(R.string.ayar_tts,stringResource(R.string.ayar_tts_alt),sesHazir)
                }
                AyarBaslik(R.string.ayar_diger)
                AyarKart{
                    AyarSatir(R.string.ayar_widget){pencere=3}
                    AyarAyirici()
                    AyarSatir(R.string.ayar_ezan){git(Ekran.VAKITLER)}
                    AyarAyirici()
                    AyarSatir(R.string.ayar_hakkinda){git(Ekran.HAKKINDA)}
                    AyarAyirici()
                    AyarSatir(R.string.guncelleme_kontrol){guncelleme()}
                }
            }
        }
        AltSekmeCubugu(Ekran.AYARLAR,git)
    }
}
@Composable private fun AyarBaslik(id:Int){
    Text(stringResource(id),Modifier.padding(top=18.dp,bottom=8.dp),fontFamily=Manrope,fontSize=12.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.2.sp,color=LocalTemaRenkleri.current.altinMetin)
}
@Composable private fun AyarKart(icerik:@Composable ColumnScope.()->Unit){
    val r=LocalTemaRenkleri.current
    val shape=RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(r.kart).border(1.dp,r.kenar,shape),content=icerik)
}
@Composable private fun AyarAyirici(){Box(Modifier.fillMaxWidth().height(1.dp).background(LocalTemaRenkleri.current.kenar))}
@Composable private fun AyarSatir(id:Int,deger:String="",tikla:()->Unit){
    val r=LocalTemaRenkleri.current
    Row(Modifier.fillMaxWidth().heightIn(min=56.dp).clickable(role=Role.Button,onClick=tikla).padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        Text(stringResource(id),Modifier.weight(1f),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.Bold,color=r.metin)
        if(deger.isNotEmpty())Text(deger,fontFamily=Manrope,fontSize=13.sp,fontWeight=FontWeight.Bold,color=r.ikincil)
        Canvas(Modifier.size(16.dp)){val p=Path().apply{moveTo(size.width*.375f,size.height*.208f);lineTo(size.width*.667f,size.height*.5f);lineTo(size.width*.375f,size.height*.792f)};drawPath(p,r.ikincil,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))}
    }
}
@Composable private fun AyarIcerik(id:Int,alt:String,yuklu:Boolean?){
    val r=LocalTemaRenkleri.current
    Row(Modifier.fillMaxWidth().heightIn(min=60.dp).padding(start=16.dp,end=16.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        Column(Modifier.weight(1f)){
            Text(stringResource(id),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.Bold,color=r.metin)
            Text(alt,fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
        }
        Text(stringResource(if(yuklu==true)R.string.ayar_yuklu else if(yuklu==null)R.string.ayar_kontrol else R.string.ayar_eksik),fontFamily=Manrope,fontSize=12.5.sp,fontWeight=FontWeight.ExtraBold,color=if(yuklu==true){if(r.gece)Renk.Basari else Color(0xFF2E7D57)}else r.ikincil)
    }
}

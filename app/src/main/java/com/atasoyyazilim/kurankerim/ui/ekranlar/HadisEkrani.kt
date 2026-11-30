package com.atasoyyazilim.kurankerim.ui.ekranlar

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.*
import com.atasoyyazilim.kurankerim.ses.SesliOkuyucu
import com.atasoyyazilim.kurankerim.ses.TurkceAnlatim
import com.atasoyyazilim.kurankerim.ui.bilesenler.*
import com.atasoyyazilim.kurankerim.ui.nav.Ekran
import com.atasoyyazilim.kurankerim.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class HadisVerisi(val liste:List<Hadis>,val sira:List<String>,val onay:Boolean)
private val HadisBosIkon=ImageVector.Builder("hadis",24.dp,24.dp,24f,24f).apply{
    addPath(pathData=addPathNodes("M7 4h10a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H7 M7 4a2 2 0 0 0-2 2v1h4V6a2 2 0 0 0-2-2z M7 20a2 2 0 0 1-2-2v-1h4v1a2 2 0 0 1-2 2z"),stroke=SolidColor(Color.Black),strokeLineWidth=2f,strokeLineCap=StrokeCap.Round)
}.build()

@Composable private fun HadisOynatIkonu(renk:Color){
    Canvas(Modifier.size(15.dp)){
        val p=Path().apply{moveTo(size.width*7/24,size.height*5/24);lineTo(size.width*19/24,size.height/2);lineTo(size.width*7/24,size.height*19/24);close()}
        drawPath(p,renk)
    }
}
@Composable private fun HadisEtiket(metin:String,zemin:Color,renk:Color){
    Text(metin,Modifier.background(zemin,RoundedCornerShape(10.dp)).padding(horizontal=9.dp,vertical=3.dp),
        fontFamily=Manrope,fontSize=11.sp,fontWeight=FontWeight.ExtraBold,color=renk)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HadisEkrani(git:(Ekran)->Unit){
    val c=LocalContext.current
    val r=LocalTemaRenkleri.current
    val veri by produceState<HadisVerisi?>(null,c){
        value=withContext(Dispatchers.IO){
            runCatching{
                val d=IcerikDeposu(c)
                val json=d.jsonOku("hadis/hadisler.json")?:error("hadis kaynağı eksik")
                val k=json.optJSONObject("kontrol")
                val onay=HadisKurallari.onayli(k?.optString("durum").orEmpty(),k?.optString("kontrol_eden").orEmpty(),k?.optString("tarih").orEmpty())
                val debug=c.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
                if(!HadisKurallari.goster(onay,debug))return@runCatching HadisVerisi(emptyList(),emptyList(),false)
                val liste=d.hadisler()
                require(liste.map{it.id}.distinct().size==liste.size)
                require(liste.all{it.id.isNotBlank()&&it.turkce.isNotBlank()&&it.kaynak.isNotBlank()&&it.derece in listOf("Sahih","Hasen-Sahih")&&it.kategori in HadisKurallari.konular})
                val a=json.optJSONArray("gunun_hadisi_sirasi")
                val sira=if(a==null)emptyList()else (0 until a.length()).map{a.getString(it)}
                HadisVerisi(liste,sira,onay)
            }.getOrElse{HadisVerisi(emptyList(),emptyList(),false)}
        }
    }
    var konu by rememberSaveable{mutableStateOf<String?>(null)}
    var arama by rememberSaveable{mutableStateOf("")}
    var gun by remember{mutableStateOf(LocalDate.now())}
    LaunchedEffect(Unit){while(true){gun=LocalDate.now();delay(30_000)}}
    val liste=veri?.liste.orEmpty()
    val sonuc=remember(liste,konu,arama){HadisKurallari.filtre(liste,konu,arama)}
    val gunun=remember(veri,gun){HadisKurallari.gunun(liste,veri?.sira.orEmpty(),gun)}
    var sesHazir by remember{mutableStateOf(false)}
    var sesEksik by remember{mutableStateOf(false)}
    var okuyucu by remember{mutableStateOf<SesliOkuyucu?>(null)}
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    DisposableEffect(c,lifecycle){
        val o=SesliOkuyucu(c){sesHazir=it};okuyucu=o
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)o.durdur()}
        lifecycle.addObserver(observer)
        onDispose{lifecycle.removeObserver(observer);o.durdur();o.kapat();okuyucu=null}
    }
    fun oku(h:Hadis){if(sesHazir)okuyucu?.oku(TurkceAnlatim.hadis(h))else sesEksik=true}
    if(sesEksik)AlertDialog(onDismissRequest={sesEksik=false},
        text={Text(stringResource(R.string.namaz_turkce_ses_yok))},
        confirmButton={TextButton(onClick={sesEksik=false}){Text(stringResource(R.string.kapat))}})
    Column(Modifier.fillMaxSize().background(r.zemin).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal))){
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(start=16.dp,end=16.dp,top=18.dp,bottom=24.dp)){
            item(key="baslik"){
                Text(stringResource(R.string.hadis_baslik),fontFamily=Manrope,fontSize=26.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
                Text(stringResource(R.string.hadis_alt),Modifier.padding(top=4.dp),fontFamily=Manrope,fontSize=13.sp,color=r.ikincil)
                if(veri!=null&&veri?.onay!=true)Text(stringResource(R.string.hadis_onay_bekliyor),Modifier.padding(top=8.dp),fontFamily=Manrope,fontSize=12.sp,fontWeight=FontWeight.Bold,color=r.altinMetin)
                Row(Modifier.fillMaxWidth().padding(top=14.dp).heightIn(min=48.dp).background(r.kart,RoundedCornerShape(14.dp))
                    .border(1.dp,r.kenar,RoundedCornerShape(14.dp)).padding(horizontal=14.dp,vertical=8.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Canvas(Modifier.size(18.dp)){
                        drawCircle(r.ikincil,size.width*7/24,Offset(size.width*11/24,size.height*11/24),style=Stroke(2.dp.toPx()))
                        drawLine(r.ikincil,Offset(size.width*16/24,size.height*16/24),Offset(size.width*20/24,size.height*20/24),2.dp.toPx(),StrokeCap.Round)
                    }
                    val etiket=stringResource(R.string.hadis_ara_etiket)
                    BasicTextField(arama,{arama=it},Modifier.weight(1f).semantics{contentDescription=etiket},singleLine=true,
                        textStyle=TextStyle(fontFamily=Manrope,fontSize=14.sp,color=r.metin),cursorBrush=SolidColor(r.aktif),
                        decorationBox={inner->Box{if(arama.isEmpty())Text(stringResource(R.string.hadis_ara),fontFamily=Manrope,fontSize=14.sp,color=r.ikincil);inner()}})
                }
                FlowRow(Modifier.fillMaxWidth().padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Cip(stringResource(R.string.hadis_tumu),konu==null,{konu=null})
                    HadisKurallari.konular.forEach{k->Cip(k,konu==k,{konu=k})}
                }
            }
            if(gunun!=null)item(key="gunun"){
                Box(Modifier.fillMaxWidth().padding(top=16.dp).clip(RoundedCornerShape(20.dp)).background(Renk.YesilKoyu)){
                    Canvas(Modifier.matchParentSize()){
                        val f=140.dp.toPx()/48
                        translate(size.width-110.dp.toPx(),-30.dp.toPx()){
                            val p=Path().apply{moveTo(24*f,2*f);listOf(30f to 18f,46f to 24f,30f to 30f,24f to 46f,18f to 30f,2f to 24f,18f to 18f).forEach{(x,y)->lineTo(x*f,y*f)};close()}
                            drawPath(p,Renk.Altin.copy(alpha=.12f),style=Stroke(f))
                            rotate(45f,Offset(24*f,24*f)){drawRect(Renk.Altin.copy(alpha=.12f),Offset(14*f,14*f),androidx.compose.ui.geometry.Size(20*f,20*f),style=Stroke(f))}
                        }
                    }
                    Column(Modifier.fillMaxWidth().padding(18.dp)){
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                            Text(stringResource(R.string.hadis_gunun),fontFamily=Manrope,fontSize=11.5.sp,letterSpacing=1.38.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Altin)
                            HadisEtiket(gunun.derece,Renk.Altin,Renk.YesilKoyu)
                        }
                        if(gunun.arapca.isNotBlank())Text(gunun.arapca,Modifier.fillMaxWidth().padding(top=14.dp),style=TextStyle(fontFamily=Amiri,fontSize=26.sp,lineHeight=44.2.sp,color=Renk.AltinAcik,textDirection=TextDirection.Rtl,textAlign=TextAlign.End))
                        Text(stringResource(R.string.hadis_alinti,gunun.turkce),Modifier.padding(top=8.dp),fontFamily=Lora,fontSize=17.sp,lineHeight=27.2.sp,color=Renk.Beyaz)
                        Text(gunun.kaynak,Modifier.padding(top=10.dp),fontFamily=Manrope,fontSize=12.5.sp,fontWeight=FontWeight.SemiBold,color=Renk.KoyuMetinSoluk)
                        Row(Modifier.padding(top=14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Box(Modifier.heightIn(min=44.dp).clip(RoundedCornerShape(12.dp)).background(Renk.Altin).clickable(role=Role.Button){oku(gunun)}.padding(horizontal=16.dp,vertical=8.dp),contentAlignment=Alignment.Center){
                                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){HadisOynatIkonu(Renk.YesilKoyu);Text(stringResource(R.string.hadis_dinle),fontFamily=Manrope,fontSize=13.5.sp,fontWeight=FontWeight.ExtraBold,color=Renk.YesilKoyu)}
                            }
                            val paylas=veri?.onay==true
                            Box(Modifier.heightIn(min=44.dp).clip(RoundedCornerShape(12.dp)).border(1.dp,Renk.Beyaz.copy(alpha=.3f),RoundedCornerShape(12.dp)).clickable(enabled=paylas,role=Role.Button){
                                val metin=listOf(gunun.arapca,gunun.turkce,gunun.kaynak,gunun.derece).filter{it.isNotBlank()}.joinToString("\n")
                                c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,metin),c.getString(R.string.hadis_paylas)))
                            }.padding(horizontal=16.dp,vertical=8.dp),contentAlignment=Alignment.Center){
                                Text(stringResource(R.string.hadis_paylas),fontFamily=Manrope,fontSize=13.5.sp,fontWeight=FontWeight.Bold,color=Renk.Beyaz.copy(alpha=if(paylas)1f else .45f))
                            }
                        }
                    }
                }
            }
            item(key="liste_baslik"){
                Text(if(konu==null)stringResource(R.string.hadis_liste)else stringResource(R.string.hadis_konu_liste,konu.orEmpty()),Modifier.padding(top=20.dp,bottom=10.dp),fontFamily=Manrope,fontSize=16.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
            }
            if(veri!=null&&sonuc.isEmpty())item(key="bos"){
                BosDurum(HadisBosIkon,metin=stringResource(if(liste.isNotEmpty())R.string.hadis_sonuc_yok else R.string.bos_durum),renk=r.ikincil)
            }
            items(sonuc,key={it.id}){h->
                Column(Modifier.fillMaxWidth().padding(bottom=10.dp).background(r.kart,RoundedCornerShape(16.dp)).border(1.dp,r.kenar,RoundedCornerShape(16.dp)).padding(horizontal=16.dp,vertical=14.dp)){
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                        HadisEtiket(h.kategori,Renk.YesilAcik,Renk.Zumrut)
                        Text(h.derece,fontFamily=Manrope,fontSize=11.sp,fontWeight=FontWeight.ExtraBold,color=r.altinMetin)
                    }
                    Text(stringResource(R.string.hadis_alinti,h.turkce),Modifier.padding(top=8.dp),fontFamily=Lora,fontSize=15.5.sp,lineHeight=24.8.sp,color=r.metin)
                    Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Text(h.kaynak,Modifier.weight(1f),fontFamily=Manrope,fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=r.ikincil)
                        Box(Modifier.size(44.dp).clip(CircleShape).background(Renk.KelimeKapatZemin).clickable(role=Role.Button){oku(h)}.semantics{contentDescription=c.getString(R.string.hadis_satir_dinle)},contentAlignment=Alignment.Center){HadisOynatIkonu(Renk.YesilKoyu)}
                    }
                }
            }
        }
        AltSekmeCubugu(Ekran.HADIS,git)
    }
}

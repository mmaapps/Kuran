package com.atasoyyazilim.kurankerim.ui.ekranlar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.IlmihalBolumu
import com.atasoyyazilim.kurankerim.data.IcerikDeposu
import com.atasoyyazilim.kurankerim.ses.SesliOkuyucu
import com.atasoyyazilim.kurankerim.ses.TurkceAnlatim
import com.atasoyyazilim.kurankerim.ui.bilesenler.BosDurum
import com.atasoyyazilim.kurankerim.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Kitap=ImageVector.Builder("kitap",24.dp,24.dp,24f,24f).apply{
    addPath(pathData=addPathNodes("M4 4h6l2 2 2-2h6v16h-6l-2 2-2-2H4z M12 6v16"),stroke=SolidColor(Color.Black),strokeLineWidth=2f,strokeLineCap=StrokeCap.Round)
}.build()

@Composable
private fun IlmihalOk(renk:Color,acik:Boolean=false,yan:Boolean=false){
    Canvas(Modifier.size(18.dp)){
        rotate(if(yan)-90f else if(acik)180f else 0f,center){
            val p=Path().apply{moveTo(size.width*.25f,size.height*.375f);lineTo(size.width*.5f,size.height*.625f);lineTo(size.width*.75f,size.height*.375f)}
            drawPath(p,renk,style=Stroke(2.2.dp.toPx(),cap=StrokeCap.Round))
        }
    }
}

@Composable
fun IlmihalEkrani(geri:()->Unit,esma:()->Unit){
    val c=LocalContext.current
    val r=LocalTemaRenkleri.current
    val veri by produceState<List<IlmihalBolumu>?>(null,c){
        value=withContext(Dispatchers.IO){
            runCatching{IcerikDeposu(c).ilmihal().also{liste->
                require(liste.map{it.id}.distinct().size==liste.size)
                require(liste.all{it.id.isNotBlank()&&it.baslik.isNotBlank()&&it.maddeler.all{m->m.isNotBlank()}})
            }}.getOrDefault(emptyList())
        }
    }
    val liste=veri.orEmpty()
    val ilk=liste.filter{it.id in listOf("iman","islam")}
    val diger=liste.filterNot{it.id in listOf("iman","islam")}
    val prefs=remember(c){c.getSharedPreferences("ilmihal_okuma",android.content.Context.MODE_PRIVATE)}
    var incelenen by remember(prefs){mutableStateOf(prefs.getStringSet("incelenen",emptySet())?.toSet().orEmpty())}
    fun incele(b:IlmihalBolumu){
        if(b.maddeler.isEmpty())return
        incelenen=incelenen+b.id
        prefs.edit().putStringSet("incelenen",incelenen).apply()
    }
    val tamam=liste.count{it.id in incelenen&&it.maddeler.isNotEmpty()}
    var acik by rememberSaveable{mutableStateOf(arrayListOf("iman","islam"))}
    fun degistir(b:IlmihalBolumu){
        acik=ArrayList(if(b.id in acik)acik-b.id else (acik+b.id).distinct())
        if(b.id in acik)incele(b)
    }
    var aciklama by rememberSaveable{mutableStateOf<String?>(null)}
    var sesHazir by remember{mutableStateOf(false)}
    var sesEksik by remember{mutableStateOf(false)}
    var okuyucu by remember{mutableStateOf<SesliOkuyucu?>(null)}
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    DisposableEffect(c,lifecycle){
        val o=SesliOkuyucu(c){sesHazir=it}
        okuyucu=o
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)o.durdur()}
        lifecycle.addObserver(observer)
        onDispose{lifecycle.removeObserver(observer);o.durdur();o.kapat();okuyucu=null}
    }
    fun dinle(b:IlmihalBolumu){
        if(sesHazir){incele(b);okuyucu?.oku(TurkceAnlatim.ilmihal(b))}
        else sesEksik=true
    }
    if(sesEksik)AlertDialog(onDismissRequest={sesEksik=false},
        text={Text(stringResource(R.string.namaz_turkce_ses_yok))},
        confirmButton={TextButton(onClick={sesEksik=false}){Text(stringResource(R.string.kapat))}})
    val secilen=liste.firstOrNull{it.id==aciklama}
    if(secilen!=null)AlertDialog(onDismissRequest={aciklama=null},title={Text(secilen.baslik)},
        text={BosDurum(Kitap,metin=stringResource(R.string.ilmihal_aciklama_yok),renk=r.ikincil)},
        confirmButton={TextButton(onClick={aciklama=null}){Text(stringResource(R.string.kapat))}})
    Column(Modifier.fillMaxSize().background(r.zemin).windowInsetsPadding(WindowInsets.safeDrawing)){
        Box(Modifier.fillMaxWidth().background(Renk.YesilKoyu)){
            Canvas(Modifier.matchParentSize()){
                val f=48.dp.toPx()/48
                for(y in 0..(size.height/(48*f)).toInt())for(x in 0..(size.width/(48*f)).toInt()){
                    translate(x*48*f,y*48*f){
                        val p=Path().apply{moveTo(24*f,2*f);listOf(30f to 18f,46f to 24f,30f to 30f,24f to 46f,18f to 30f,2f to 24f,18f to 18f).forEach{(a,b)->lineTo(a*f,b*f)};close()}
                        drawPath(p,Renk.Altin.copy(alpha=.08f),style=Stroke(f))
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(start=12.dp,end=12.dp,top=10.dp,bottom=18.dp)){
                Box(Modifier.size(44.dp).clickable(role=Role.Button,onClick=geri).semantics{contentDescription=c.getString(R.string.mushaf_geri)},contentAlignment=Alignment.Center){
                    Canvas(Modifier.size(22.dp)){
                        val p=Path().apply{moveTo(size.width*.625f,size.height*.208f);lineTo(size.width*.333f,size.height*.5f);lineTo(size.width*.625f,size.height*.792f)}
                        drawPath(p,Renk.Beyaz,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                    }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal=6.dp)){
                    Text(stringResource(R.string.ilmihal_ust),fontFamily=Manrope,fontSize=11.5.sp,letterSpacing=1.38.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Altin)
                    Text(stringResource(R.string.ilmihal_baslik),Modifier.padding(top=4.dp),fontFamily=Manrope,fontSize=26.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Beyaz)
                    Row(Modifier.fillMaxWidth().padding(top=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Renk.Beyaz.copy(alpha=.15f))){
                            Box(Modifier.fillMaxWidth(if(liste.isEmpty())0f else tamam.toFloat()/liste.size).fillMaxHeight().background(Renk.Altin,RoundedCornerShape(3.dp)))
                        }
                        Text(stringResource(R.string.ilmihal_ilerleme,tamam,liste.size),fontFamily=Manrope,fontSize=12.sp,fontWeight=FontWeight.Bold,color=Renk.KoyuMetin)
                    }
                }
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f),contentPadding=PaddingValues(start=16.dp,end=16.dp,top=16.dp,bottom=30.dp)){
            if(veri!=null&&liste.isEmpty())item(key="bos"){BosDurum(Kitap,renk=r.ikincil)}
            items(ilk,key={it.id}){b->
                val expanded=b.id in acik
                val durum=stringResource(if(expanded)R.string.ilmihal_acik else R.string.ilmihal_kapali)
                val sekil=RoundedCornerShape(18.dp)
                Column(Modifier.fillMaxWidth().padding(bottom=12.dp).clip(sekil).background(r.kart).border(1.dp,r.kenar,sekil)){
                    Row(Modifier.fillMaxWidth().heightIn(min=60.dp).clickable(role=Role.Button){degistir(b)}
                        .semantics{stateDescription=durum}.padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Box(Modifier.size(38.dp).background(Renk.YesilKoyu,RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center){
                            Text(b.maddeler.size.toString(),fontFamily=Manrope,fontSize=16.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Altin)
                        }
                        Column(Modifier.weight(1f)){
                            Text(b.baslik,fontFamily=Manrope,fontSize=16.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
                            Text(b.altBaslik,fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                        }
                        IlmihalOk(r.ikincil,expanded)
                    }
                    if(expanded){
                        IlmihalMaddeler(b)
                        if(b.maddeler.isNotEmpty())Row(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=6.dp,bottom=14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Box(Modifier.weight(1f).heightIn(min=44.dp).clip(RoundedCornerShape(12.dp)).background(Renk.YesilAcik).clickable(role=Role.Button){dinle(b)}.padding(horizontal=8.dp,vertical=6.dp),contentAlignment=Alignment.Center){
                                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                    Canvas(Modifier.size(14.dp)){val p=Path().apply{moveTo(size.width*7/24,size.height*5/24);lineTo(size.width*19/24,size.height/2);lineTo(size.width*7/24,size.height*19/24);close()};drawPath(p,Renk.Zumrut)}
                                    Text(stringResource(R.string.ilmihal_dinle),fontFamily=Manrope,fontSize=13.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Zumrut)
                                }
                            }
                            Box(Modifier.weight(1f).heightIn(min=44.dp).clip(RoundedCornerShape(12.dp)).border(1.dp,r.kenar,RoundedCornerShape(12.dp)).clickable(role=Role.Button){aciklama=b.id}.padding(horizontal=6.dp,vertical=6.dp),contentAlignment=Alignment.Center){
                                Text(stringResource(R.string.ilmihal_aciklama),fontFamily=Manrope,fontSize=13.sp,fontWeight=FontWeight.Bold,color=r.metin)
                            }
                        }
                    }
                }
            }
            if(diger.isNotEmpty())item(key="diger"){
                Text(stringResource(R.string.ilmihal_diger),Modifier.padding(top=6.dp,bottom=8.dp),fontFamily=Manrope,fontSize=16.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
                val sekil=RoundedCornerShape(18.dp)
                Column(Modifier.fillMaxWidth().clip(sekil).background(r.kart).border(1.dp,r.kenar,sekil)){
                    diger.forEachIndexed{i,b->
                        val expanded=b.id in acik
                        Row(Modifier.fillMaxWidth().heightIn(min=54.dp).clickable(role=Role.Button){
                            okuyucu?.durdur()
                            if(b.id=="esma")esma()else degistir(b)
                        }.padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            Text(b.baslik,Modifier.weight(1f),fontFamily=Manrope,fontSize=15.sp,fontWeight=FontWeight.Bold,color=r.metin)
                            Text(b.altBaslik,fontFamily=Manrope,fontSize=12.sp,fontWeight=FontWeight.Bold,color=r.ikincil)
                            IlmihalOk(r.ikincil,expanded,!expanded)
                        }
                        if(expanded&&b.id!="esma")IlmihalMaddeler(b)
                        if(i!=diger.lastIndex)Box(Modifier.fillMaxWidth().height(1.dp).background(if(r.gece)r.kenar else Renk.Ayirici))
                    }
                }
            }
        }
    }
}

@Composable private fun IlmihalMaddeler(b:IlmihalBolumu){
    val r=LocalTemaRenkleri.current
    if(b.maddeler.isEmpty()){BosDurum(Kitap,renk=r.ikincil);return}
    Column(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,bottom=6.dp)){
        b.maddeler.forEachIndexed{i,m->
            Box(Modifier.fillMaxWidth().height(1.dp).background(if(r.gece)r.kenar else Renk.Ayirici))
            Row(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.Top){
                Box(Modifier.size(24.dp).border(1.5.dp,Renk.AltinKoyu,CircleShape),contentAlignment=Alignment.Center){
                    Text((i+1).toString(),fontFamily=Manrope,fontSize=11.5.sp,fontWeight=FontWeight.ExtraBold,color=r.altinMetin)
                }
                Text(m,Modifier.weight(1f),fontFamily=Lora,fontSize=15.5.sp,lineHeight=23.25.sp,color=r.metin)
            }
        }
    }
}

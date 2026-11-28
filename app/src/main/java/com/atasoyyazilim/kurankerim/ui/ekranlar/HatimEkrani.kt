package com.atasoyyazilim.kurankerim.ui.ekranlar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.*
import com.atasoyyazilim.kurankerim.ui.bilesenler.IlerlemeHalkasi
import com.atasoyyazilim.kurankerim.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Hatim.dc.html: gerçek kayıt, 112 dp halka, 4 hedef, 30 cüz ve yer imleri. */
@Composable
fun HatimEkrani(geri:()->Unit,ac:(Int)->Unit){
    val c=LocalContext.current.applicationContext
    val r=LocalTemaRenkleri.current
    val depo=remember(c){KaldigimYer(c)}
    val durum by depo.hatim.collectAsState(initial=HatimDurumu())
    val son by depo.mushaf.collectAsState(initial=MushafKonumu())
    val imler by depo.mushafYerImleri.collectAsState(initial=emptySet())
    val veri by produceState<MushafVerisi?>(null,c){value=withContext(Dispatchers.IO){IcerikDeposu(c).mushaf()}}
    val v=veri
    val cuzSayfalari=remember(v){
        val m=mutableMapOf<Int,MutableSet<Int>>()
        v?.sayfalar?.forEach{p->
            p.ayetler.forEach{a->v.cuzNo(a.sure,a.no)?.let{n->m.getOrPut(n){mutableSetOf()}.add(p.no)}}
        }
        m.mapValues{it.value.toSet()}
    }
    val scope=rememberCoroutineScope()
    val cuz=v?.cuzNo(son.sure,son.ayet)?:1
    val sure=v?.sureler?.getOrNull(son.sure-1)?.latinAd.orEmpty()
    val yerler=remember(son,imler,v){
        if(v==null)emptyList() else (listOf(son.sayfa)+imler.mapNotNull{it.toIntOrNull()}.sorted()).distinct().mapNotNull{v.sayfa(it)}
    }
    Column(Modifier.fillMaxSize().background(r.zemin).windowInsetsPadding(WindowInsets.safeDrawing)){
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
            Box(Modifier.size(44.dp).clickable(role=Role.Button,onClick=geri).semantics{contentDescription=c.getString(R.string.mushaf_geri)},contentAlignment=Alignment.Center){
                Canvas(Modifier.size(22.dp)){
                    val p=Path().apply{moveTo(size.width*.625f,size.height*.208f);lineTo(size.width*.333f,size.height*.5f);lineTo(size.width*.625f,size.height*.792f)}
                    drawPath(p,r.baslik,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                }
            }
            Text(stringResource(R.string.hatim_baslik),fontFamily=Manrope,fontSize=19.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(start=16.dp,end=16.dp,bottom=24.dp)){
            item(key="ilerleme"){
                Row(Modifier.fillMaxWidth().background(Renk.YesilKoyu,RoundedCornerShape(22.dp)).padding(18.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
                    IlerlemeHalkasi(durum.oran,112.dp,48.dp,10.dp){
                        Text(stringResource(R.string.hatim_yuzde,durum.yuzde),fontFamily=Manrope,fontSize=24.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Beyaz)
                    }
                    Column(Modifier.weight(1f)){
                        Text(stringResource(R.string.hatim_birinci),fontFamily=Manrope,fontSize=12.sp,letterSpacing=1.2.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Altin)
                        Text(stringResource(R.string.hatim_sayfalar,durum.sayi),Modifier.padding(top=2.dp),fontFamily=Manrope,fontSize=22.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Beyaz)
                        if(v!=null)Text(stringResource(R.string.hatim_konum,cuz,sure),Modifier.padding(top=4.dp),fontFamily=Manrope,fontSize=13.sp,color=Renk.KoyuMetin)
                        Text(stringResource(R.string.hatim_bitis,durum.kalanGun),Modifier.padding(top=6.dp),fontFamily=Manrope,fontSize=12.5.sp,color=Renk.KoyuMetinSoluk)
                    }
                }
                Text(stringResource(R.string.hatim_isaret_bilgi),Modifier.padding(top=8.dp),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                HatimBaslik(stringResource(R.string.hatim_hedef))
                Row(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    HatimDurumu.HEDEFLER.forEach{n->
                        val aktif=durum.hedef==n
                        val shape=RoundedCornerShape(14.dp)
                        Column(Modifier.weight(1f).height(54.dp).clip(shape).background(if(aktif)Renk.VurguAcik else r.kart)
                            .border(1.5.dp,if(aktif)Renk.AltinKoyu else r.kenar,shape)
                            .selectable(aktif,role=Role.Button){scope.launch{depo.hatimHedefKaydet(n)}},
                            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                            Text(n.toString(),fontFamily=Manrope,fontSize=17.sp,fontWeight=FontWeight.ExtraBold,color=if(aktif)Renk.YesilKoyu else r.baslik)
                            Text(stringResource(R.string.hatim_sayfa_gun),fontFamily=Manrope,fontSize=10.5.sp,fontWeight=FontWeight.Bold,color=if(aktif)Renk.MetinIkincil else r.ikincil)
                        }
                    }
                }
                HatimBaslik(stringResource(R.string.hatim_cuzler))
                Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                    (1..30).chunked(6).forEach{satir->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            satir.forEach{n->
                                val sayfalar=cuzSayfalari[n].orEmpty()
                                val done=durum.tamamlandi(sayfalar)
                                val current=n==cuz
                                val shape=RoundedCornerShape(12.dp)
                                val etiket=stringResource(if(done)R.string.hatim_cuz_okundu else if(current)R.string.hatim_cuz_aktif else R.string.hatim_cuz,n)
                                Box(Modifier.weight(1f).height(44.dp).clip(shape)
                                    .background(if(done)Renk.YesilKoyu else if(current)Renk.VurguAcik else r.kart)
                                    .border(1.dp,if(done)Renk.YesilKoyu else if(current)Renk.AltinKoyu else r.kenar,shape)
                                    .clickable(enabled=sayfalar.isNotEmpty(),role=Role.Button){sayfalar.minOrNull()?.let(ac)}
                                    .semantics{contentDescription=etiket},contentAlignment=Alignment.Center){
                                    Text(n.toString(),fontFamily=Manrope,fontSize=14.sp,fontWeight=FontWeight.ExtraBold,color=if(done)Renk.AltinAcik else if(current)Renk.Metin else r.metin)
                                }
                            }
                        }
                    }
                }
                HatimBaslik(stringResource(R.string.hatim_yer_imleri))
            }
            items(yerler,key={it.no}){p->
                val sonSayfa=p.no==son.sayfa
                val a=if(sonSayfa)p.ayetler.firstOrNull{it.sure==son.sure&&it.no==son.ayet}?:p.ayetler.first()else p.ayetler.first()
                val ad=v?.sureler?.getOrNull(a.sure-1)?.latinAd.orEmpty()
                val shape=RoundedCornerShape(topStart=if(p==yerler.first())18.dp else 0.dp,topEnd=if(p==yerler.first())18.dp else 0.dp,bottomStart=if(p==yerler.last())18.dp else 0.dp,bottomEnd=if(p==yerler.last())18.dp else 0.dp)
                Column(Modifier.fillMaxWidth().clip(shape).background(r.kart)){
                    Row(Modifier.fillMaxWidth().heightIn(min=58.dp).clickable(role=Role.Button){ac(p.no)}.padding(horizontal=16.dp,vertical=8.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Canvas(Modifier.size(18.dp)){
                            val f=size.width/24
                            val path=Path().apply{moveTo(6*f,3*f);lineTo(18*f,3*f);lineTo(18*f,21*f);lineTo(12*f,17*f);lineTo(6*f,21*f);close()}
                            if(sonSayfa)drawPath(path,Renk.AltinKoyu)
                            drawPath(path,Renk.AltinKoyu,style=Stroke(1.8f*f,join=StrokeJoin.Round))
                        }
                        Column(Modifier.weight(1f)){
                            Text(stringResource(R.string.hatim_im_baslik,ad,a.no),fontFamily=Manrope,fontSize=15.sp,fontWeight=FontWeight.ExtraBold,color=r.metin)
                            Text(stringResource(if(sonSayfa)R.string.hatim_son_okunan else R.string.hatim_im_sayfa,p.no),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                        }
                        Canvas(Modifier.size(16.dp)){
                            val pth=Path().apply{moveTo(size.width*.375f,size.height*.208f);lineTo(size.width*.667f,size.height*.5f);lineTo(size.width*.375f,size.height*.792f)}
                            drawPath(pth,r.ikincil,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                        }
                    }
                    if(p!=yerler.last())Box(Modifier.fillMaxWidth().height(1.dp).background(if(r.gece)r.kenar else Renk.Ayirici))
                }
            }
        }
    }
}
@Composable private fun HatimBaslik(metin:String){
    Text(metin,Modifier.padding(top=18.dp,bottom=8.dp),fontFamily=Manrope,fontSize=15.sp,fontWeight=FontWeight.ExtraBold,color=LocalTemaRenkleri.current.baslik)
}

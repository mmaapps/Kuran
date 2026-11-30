package com.atasoyyazilim.kurankerim.ui.ekranlar

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Kaynak(val alan:Int,val ad:Int,val lisans:Int,val detay:Int,val bekliyor:Boolean=false)
private val kaynaklar=listOf(
    Kaynak(R.string.hk_tanzil_alan,R.string.hk_tanzil_ad,R.string.hk_cc,R.string.hk_tanzil_detay),
    Kaynak(R.string.hk_hafs_alan,R.string.hk_hafs_ad,R.string.hk_lisansli,R.string.hk_hafs_detay),
    Kaynak(R.string.hk_amiri_alan,R.string.hk_amiri_ad,R.string.hk_ofl,R.string.hk_amiri_detay),
    Kaynak(R.string.hk_hadis_alan,R.string.hk_hadis_ad,R.string.hk_kontrol,R.string.hk_hadis_detay,true),
    Kaynak(R.string.hk_meal_alan,R.string.hk_meal_ad,R.string.hk_meal_lisans,R.string.hk_meal_detay),
    Kaynak(R.string.hk_tilavet_alan,R.string.hk_hafizlar_ad,R.string.hk_kisisel,R.string.hk_hafizlar_detay),
    Kaynak(R.string.hk_meal_ses_alan,R.string.hk_meal_ses_ad,R.string.hk_turkce_ses_lisans,R.string.hk_meal_ses_detay),
    Kaynak(R.string.hk_ezan_alan,R.string.hk_ezan_kaynak,R.string.hk_cc,R.string.hk_ezan_detay),
    Kaynak(R.string.hk_harf_alan,R.string.hk_harf_kaynak,R.string.hk_harf_lisans,R.string.hk_harf_detay,true),
    Kaynak(R.string.hk_turkce_ses_alan,R.string.hk_turkce_ses_ad,R.string.hk_turkce_ses_lisans,R.string.hk_turkce_ses_detay),
    Kaynak(R.string.hk_vakit_alan,R.string.hk_vakit_ad,R.string.hk_acik_kaynak,R.string.hk_vakit_detay),
    Kaynak(R.string.hk_cizim_alan,R.string.hk_ekip,R.string.hk_ozgun,R.string.hk_cizim_detay)
)
private val lisanslar=listOf(
    "gercek_ses_kaynaklari.txt" to "Gerçek ses kayıtları — kaynaklar ve lisanslar",
    "turkce_ses_kaynagi.txt" to "Türkçe anlatım sesi — Microsoft Edge nöral TTS",
    "tanzil_atif.txt" to "Tanzil Project",
    "meal_kaynagi.txt" to "Türkçe meal ve meal seslendirmesi — kaynaklar",
    "kfgqpc_hafs_EULA.txt" to "KFGQPC Hafs",
    "amiri_OFL.txt" to "Amiri",
    "amiri_quran_OFL.txt" to "Amiri Quran",
    "manrope_OFL.txt" to "Manrope",
    "lora_OFL.txt" to "Lora",
    "adhan_MIT.txt" to "Adhan"
)

@Composable
fun HakkindaEkrani(geri:()->Unit){
    val c=LocalContext.current
    val r=LocalTemaRenkleri.current
    var acik by rememberSaveable{mutableIntStateOf(0)}
    var pencere by rememberSaveable{mutableStateOf("")}
    var lisans by rememberSaveable{mutableIntStateOf(-1)}
    var hata by remember{mutableStateOf(false)}
    val surum=remember(c){runCatching{c.packageManager.getPackageInfo(c.packageName,0).versionName.orEmpty()}.getOrDefault("")}
    fun disari(intent:Intent){runCatching{c.startActivity(intent)}.onFailure{hata=true}}
    if(hata)AlertDialog(onDismissRequest={hata=false},text={Text(stringResource(R.string.hk_uygulama_yok))},confirmButton={TextButton(onClick={hata=false}){Text(stringResource(R.string.kapat))}})
    if(pencere=="lisans"){
        AlertDialog(onDismissRequest={pencere="";lisans=-1},title={Text(if(lisans in lisanslar.indices)lisanslar[lisans].second else stringResource(R.string.hk_lisanslar))},
            text={
                if(lisans in lisanslar.indices){
                    val dosya=lisanslar[lisans].first
                    val metin by produceState<String?>(null,c,dosya){
                        value=withContext(Dispatchers.IO){runCatching{c.assets.open("lisanslar/$dosya").bufferedReader(Charsets.UTF_8).use{it.readText()}}.getOrDefault(c.getString(R.string.bos_durum))}
                    }
                    Text(metin?:stringResource(R.string.ayar_kontrol),Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState()),fontSize=12.sp)
                }else Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
                    lisanslar.forEachIndexed{i,x->Text(x.second,Modifier.fillMaxWidth().heightIn(min=48.dp).clickable(role=Role.Button){lisans=i}.padding(vertical=12.dp),fontFamily=Manrope,fontWeight=FontWeight.Bold)}
                }
            },
            confirmButton={TextButton(onClick={if(lisans>=0)lisans=-1 else pencere=""}){Text(stringResource(if(lisans>=0)R.string.mushaf_geri else R.string.kapat))}})
    }
    if(pencere=="gizlilik"||pencere=="puan"){
        val gizlilik=pencere=="gizlilik"
        AlertDialog(onDismissRequest={pencere=""},title={Text(stringResource(if(gizlilik)R.string.hk_gizlilik else R.string.hk_puan))},
            text={Text(stringResource(if(gizlilik)R.string.hk_gizlilik_bekliyor else R.string.hk_puan_bekliyor),Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState()))},
            confirmButton={TextButton(onClick={pencere=""}){Text(stringResource(R.string.kapat))}})
    }
    Column(Modifier.fillMaxSize().background(r.zemin).windowInsetsPadding(WindowInsets.safeDrawing)){
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
            Box(Modifier.size(44.dp).clickable(role=Role.Button,onClick=geri).semantics{contentDescription=c.getString(R.string.mushaf_geri)},contentAlignment=Alignment.Center){
                Canvas(Modifier.size(22.dp)){
                    val p=Path().apply{moveTo(size.width*.625f,size.height*.208f);lineTo(size.width*.333f,size.height*.5f);lineTo(size.width*.625f,size.height*.792f)}
                    drawPath(p,r.baslik,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                }
            }
            Text(stringResource(R.string.hk_baslik),fontFamily=Manrope,fontSize=19.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start=16.dp,end=16.dp,top=4.dp,bottom=28.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                Image(painterResource(R.mipmap.ic_launcher),stringResource(R.string.app_name),Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
                Column(Modifier.weight(1f)){
                    Text(stringResource(R.string.app_name),fontFamily=Manrope,fontSize=18.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
                    Text(stringResource(R.string.hk_surum,surum),fontFamily=Manrope,fontSize=12.5.sp,fontWeight=FontWeight.SemiBold,color=r.ikincil)
                }
            }
            Text(stringResource(R.string.hk_onay),Modifier.fillMaxWidth().padding(top=14.dp).background(Renk.VurguAcik,RoundedCornerShape(16.dp)).padding(horizontal=14.dp,vertical=12.dp),fontFamily=Manrope,fontSize=13.sp,lineHeight=20.sp,color=Renk.Metin)
            HakkindaBaslik(R.string.hk_kaynaklar)
            HakkindaKart{
                kaynaklar.forEachIndexed{i,s->
                    val durum=stringResource(if(acik==i)R.string.ilmihal_acik else R.string.ilmihal_kapali)
                    Row(Modifier.fillMaxWidth().heightIn(min=62.dp).clickable(role=Role.Button){acik=if(acik==i)-1 else i}
                        .semantics{stateDescription=durum}.padding(start=16.dp,end=14.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Column(Modifier.weight(1f)){
                            Text(stringResource(s.alan),fontFamily=Manrope,fontSize=12.sp,fontWeight=FontWeight.Bold,color=r.ikincil)
                            Text(stringResource(s.ad),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.ExtraBold,color=r.metin)
                        }
                        Text(stringResource(s.lisans),Modifier.background(if(s.bekliyor)Renk.VurguAcik else Renk.YesilAcik,RoundedCornerShape(10.dp)).padding(horizontal=9.dp,vertical=3.dp),fontFamily=Manrope,fontSize=11.sp,fontWeight=FontWeight.ExtraBold,color=if(s.bekliyor)Renk.AltinMetin else Renk.Zumrut)
                    }
                    if(acik==i){
                        Column(Modifier.fillMaxWidth().background(r.zemin).padding(start=16.dp,end=16.dp,top=10.dp,bottom=14.dp)){
                            Text(stringResource(s.detay),fontFamily=Manrope,fontSize=13.sp,lineHeight=20.sp,color=r.metin)
                            if(i==0)Text("https://tanzil.net",Modifier.heightIn(min=44.dp).clickable(role=Role.Button){disari(Intent(Intent.ACTION_VIEW,Uri.parse("https://tanzil.net")))}.padding(vertical=12.dp),fontFamily=Manrope,fontWeight=FontWeight.Bold,color=r.aktif)
                        }
                    }
                    if(i!=kaynaklar.lastIndex)HakkindaAyirici()
                }
            }
            HakkindaBaslik(R.string.hk_diger)
            HakkindaKart{
                listOf(R.string.hk_lisanslar,R.string.hk_gizlilik,R.string.hk_iletisim,R.string.hk_puan).forEachIndexed{i,id->
                    Row(Modifier.fillMaxWidth().heightIn(min=54.dp).clickable(role=Role.Button){
                        when(i){
                            0->{lisans=-1;pencere="lisans"}
                            1->pencere="gizlilik"
                            2->disari(Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:destek@atasoyyazilim.com")))
                            3->pencere="puan"
                        }
                    }.padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                        Text(stringResource(id),Modifier.weight(1f),fontFamily=Manrope,fontSize=14.5.sp,fontWeight=FontWeight.Bold,color=r.metin)
                        Canvas(Modifier.size(16.dp)){val p=Path().apply{moveTo(size.width*.375f,size.height*.208f);lineTo(size.width*.667f,size.height*.5f);lineTo(size.width*.375f,size.height*.792f)};drawPath(p,r.ikincil,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))}
                    }
                    if(i!=3)HakkindaAyirici()
                }
            }
            Text(stringResource(R.string.hk_alt),Modifier.padding(start=2.dp,end=2.dp,top=14.dp),fontFamily=Manrope,fontSize=12.sp,lineHeight=18.sp,color=r.ikincil)
        }
    }
}

@Composable private fun HakkindaBaslik(id:Int){
    Text(stringResource(id),Modifier.padding(top=18.dp,bottom=8.dp),fontFamily=Manrope,fontSize=12.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.2.sp,color=LocalTemaRenkleri.current.altinMetin)
}
@Composable private fun HakkindaKart(icerik:@Composable ColumnScope.()->Unit){
    val r=LocalTemaRenkleri.current
    val s=RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(s).background(r.kart).border(1.dp,r.kenar,s),content=icerik)
}
@Composable private fun HakkindaAyirici(){
    val r=LocalTemaRenkleri.current
    Box(Modifier.fillMaxWidth().height(1.dp).background(if(r.gece)r.kenar else Renk.Ayirici))
}

package com.atasoyyazilim.kurankerim.ui.ekranlar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.*
import com.atasoyyazilim.kurankerim.ui.theme.*
import com.atasoyyazilim.kurankerim.vakit.EzanZamanlayici
import com.atasoyyazilim.kurankerim.vakit.VakitAyarlari
import com.atasoyyazilim.kurankerim.bildirim.Bildirimler
import kotlinx.coroutines.delay

private val adlar=listOf(R.string.kaza_sabah,R.string.kaza_ogle,R.string.kaza_ikindi,R.string.kaza_aksam,R.string.kaza_yatsi,R.string.kaza_vitir)
private val notlar=listOf(R.string.kaza_iki_farzi,R.string.kaza_dort_farzi,R.string.kaza_dort_farzi,R.string.kaza_uc_farzi,R.string.kaza_dort_farzi,R.string.kaza_uc_vacip)

@Composable
fun KazaEkrani(geri:()->Unit){
    val c=LocalContext.current
    val r=LocalTemaRenkleri.current
    val degisim by KazaKayitlari.degisim.collectAsState()
    var gun by remember{mutableStateOf(java.time.LocalDate.now())}
    LaunchedEffect(Unit){while(true){gun=java.time.LocalDate.now();delay(30000)}}
    val d=remember(degisim,gun,c){KazaKayitlari.oku(c)}
    var duzenle by rememberSaveable{mutableIntStateOf(-1)}
    var metin by rememberSaveable{mutableStateOf("")}
    var izinUyari by remember{mutableStateOf(false)}
    fun hatirlat(acik:Boolean){
        KazaKayitlari.hatirlat(c,acik)
        if(!acik)Bildirimler.kazaKapat(c)
        val k=VakitAyarlari.konum(c)
        EzanZamanlayici.kur(c,k.enlem,k.boylam)
    }
    val izin=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){verildi->
        if(verildi&&NotificationManagerCompat.from(c).areNotificationsEnabled())hatirlat(true)else izinUyari=true
    }
    if(izinUyari)AlertDialog(onDismissRequest={izinUyari=false},text={Text(stringResource(R.string.kaza_izin_yok))},confirmButton={TextButton(onClick={izinUyari=false}){Text(stringResource(R.string.kapat))}})
    if(duzenle in adlar.indices){
        val sayi=metin.toIntOrNull()
        AlertDialog(onDismissRequest={duzenle=-1},title={Text(stringResource(R.string.kaza_borc_gir,stringResource(adlar[duzenle])))},
            text={OutlinedTextField(metin,{s->if(s.length<=6&&s.all{it in '0'..'9'})metin=s},singleLine=true,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),label={Text(stringResource(R.string.kaza_kalan))})},
            confirmButton={TextButton(enabled=sayi!=null&&sayi in 0..KazaDurumu.MAX,onClick={
                val i=duzenle;duzenle=-1;if(sayi!=null&&i in adlar.indices)KazaKayitlari.ayarla(c,i,sayi)
            }){Text(stringResource(R.string.kaza_kaydet))}},
            dismissButton={TextButton(onClick={duzenle=-1}){Text(stringResource(R.string.kapat))}})
    }
    Column(Modifier.fillMaxSize().background(r.zemin).windowInsetsPadding(WindowInsets.safeDrawing)){
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
            Box(Modifier.size(44.dp).clickable(role=Role.Button,onClick=geri).semantics{contentDescription=c.getString(R.string.mushaf_geri)},contentAlignment=Alignment.Center){
                Canvas(Modifier.size(22.dp)){val p=Path().apply{moveTo(size.width*.625f,size.height*.208f);lineTo(size.width*.333f,size.height*.5f);lineTo(size.width*.625f,size.height*.792f)};drawPath(p,r.baslik,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))}
            }
            Text(stringResource(R.string.kaza_baslik),fontFamily=Manrope,fontSize=19.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=16.dp)){
            Row(Modifier.fillMaxWidth().background(Renk.YesilKoyu,RoundedCornerShape(22.dp)).padding(18.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                listOf(R.string.kaza_toplam to d.toplam,R.string.kaza_bugun to d.bugun.toLong()).forEach{(etiket,sayi)->
                    Column(Modifier.weight(1f)){
                        Text(stringResource(etiket),fontFamily=Manrope,fontSize=12.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Altin,letterSpacing=.96.sp)
                        Text(sayi.toString(),style=TextStyle(fontFamily=Manrope,fontSize=if(sayi>99999)26.sp else 38.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Beyaz,fontFeatureSettings="tnum"))
                    }
                }
            }
            Text(stringResource(R.string.kaza_bilgi),Modifier.padding(top=8.dp),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
            val shape=RoundedCornerShape(18.dp)
            Column(Modifier.fillMaxWidth().padding(top=12.dp).clip(shape).background(r.kart).border(1.dp,r.kenar,shape)){
                adlar.forEachIndexed{i,ad->
                    val isim=stringResource(ad)
                    val az=stringResource(R.string.kaza_azalt,isim)
                    val ar=stringResource(R.string.kaza_artir,isim)
                    val edit=stringResource(R.string.kaza_duzenle,isim)
                    Row(Modifier.fillMaxWidth().heightIn(min=66.dp).padding(start=16.dp,end=10.dp,top=4.dp,bottom=4.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text(isim,fontFamily=Manrope,fontSize=16.sp,fontWeight=FontWeight.ExtraBold,color=r.metin)
                            Text(stringResource(notlar[i]),fontFamily=Manrope,fontSize=12.sp,color=r.ikincil)
                        }
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Renk.YesilKoyu)
                            .clickable(enabled=d.sayaclar[i]>0,role=Role.Button){KazaKayitlari.degistir(c,i,false)}
                            .semantics{contentDescription=az},contentAlignment=Alignment.Center){
                            Text("−",fontFamily=Manrope,fontSize=22.sp,fontWeight=FontWeight.ExtraBold,color=Renk.Beyaz.copy(alpha=if(d.sayaclar[i]>0)1f else .45f))
                        }
                        Box(Modifier.width(52.dp).heightIn(min=46.dp).clickable(role=Role.Button){metin=d.sayaclar[i].toString();duzenle=i}.semantics{contentDescription=edit},contentAlignment=Alignment.Center){
                            Text(d.sayaclar[i].toString(),style=TextStyle(fontFamily=Manrope,fontSize=if(d.sayaclar[i]>9999)13.sp else if(d.sayaclar[i]>999)16.sp else 20.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik,fontFeatureSettings="tnum",textAlign=TextAlign.Center))
                        }
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(r.kart).border(1.dp,r.kenar,RoundedCornerShape(14.dp))
                            .clickable(enabled=d.sayaclar[i]<KazaDurumu.MAX,role=Role.Button){KazaKayitlari.degistir(c,i,true)}.semantics{contentDescription=ar},contentAlignment=Alignment.Center){
                            Text("+",fontFamily=Manrope,fontSize=22.sp,fontWeight=FontWeight.ExtraBold,color=r.baslik)
                        }
                    }
                    if(i<5)Box(Modifier.fillMaxWidth().height(1.dp).background(if(r.gece)r.kenar else Renk.Ayirici))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top=14.dp,bottom=24.dp).background(Renk.VurguAcik,RoundedCornerShape(16.dp)).padding(start=16.dp,end=4.dp,top=6.dp,bottom=6.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                Canvas(Modifier.size(20.dp)){
                    val f=size.width/24
                    val p=Path().apply{moveTo(6*f,8*f);cubicTo(6*f,0f,18*f,0f,18*f,8*f);cubicTo(18*f,15*f,21*f,16*f,21*f,16*f);lineTo(3*f,16*f);cubicTo(3*f,16*f,6*f,15*f,6*f,8*f);moveTo(10*f,20*f);quadraticBezierTo(12*f,24*f,14*f,20*f)}
                    drawPath(p,Renk.AltinMetin,style=Stroke(2*f,cap=StrokeCap.Round))
                }
                Text(stringResource(R.string.kaza_hatirlatma),Modifier.weight(1f),fontFamily=Manrope,fontSize=13.sp,fontWeight=FontWeight.Bold,color=Renk.Metin)
                Checkbox(checked=d.hatirlatma,onCheckedChange={acik->
                    if(!acik)hatirlat(false)
                    else if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(c,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)izin.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else if(!NotificationManagerCompat.from(c).areNotificationsEnabled())izinUyari=true
                    else hatirlat(true)
                },colors=CheckboxDefaults.colors(checkedColor=Renk.Zumrut,checkmarkColor=Renk.Beyaz,uncheckedColor=Renk.MetinIkincil))
            }
        }
    }
}

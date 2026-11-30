package com.atasoyyazilim.kurankerim.ui.bilesenler

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atasoyyazilim.kurankerim.ui.theme.Manrope
import com.atasoyyazilim.kurankerim.ui.theme.MushafYazi
import com.atasoyyazilim.kurankerim.ui.theme.OkuyucuRenkleri
import com.atasoyyazilim.kurankerim.ui.theme.Renk

/** Okuyucu.dc.html / GeceOkuyucu.dc.html çizgi simgeleri (24×24). */
fun cizgiSimge(ad: String, vararg yollar: String, kalinlik: Float = 1.8f): ImageVector =
    ImageVector.Builder(ad, 24.dp, 24.dp, 24f, 24f).apply {
        yollar.forEach {
            addPath(pathData = addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = kalinlik,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }
    }.build()

fun dolguSimge(ad: String, vararg yollar: String): ImageVector =
    ImageVector.Builder(ad, 24.dp, 24.dp, 24f, 24f).apply {
        yollar.forEach { addPath(pathData = addPathNodes(it), fill = SolidColor(Color.Black)) }
    }.build()

object Simge {
    val Geri = cizgiSimge("geri", "M15 5l-7 7 7 7")
    val Ara = cizgiSimge("ara", "M11 4.5a6.5 6.5 0 1 1 0 13a6.5 6.5 0 1 1 0-13z", "M20 20l-4.2-4.2")
    val Ay = cizgiSimge("ay", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z")
    val Gunes = cizgiSimge("gunes", "M12 8a4 4 0 1 1 0 8a4 4 0 1 1 0-8z", "M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4")
    val YerImi = cizgiSimge("yer_imi", "M6 3.5h12V21l-6-4-6 4z")
    val YerImiDolu = ImageVector.Builder("yer_imi_dolu", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(pathData = addPathNodes("M6 3.5h12V21l-6-4-6 4z"), fill = SolidColor(Color.Black), stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round)
    }.build()
    val Kopyala = cizgiSimge("kopyala", "M10 8h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2z", "M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3")
    val Paylas = cizgiSimge("paylas", "M12 3v12M7.5 7.5L12 3l4.5 4.5M5 13v7h14v-7")
    val Tekrar = cizgiSimge("tekrar", "M17 2l3 3-3 3M4 11V9a4 4 0 0 1 4-4h12M7 22l-3-3 3-3M20 13v2a4 4 0 0 1-4 4H4")
    val Duraklat = dolguSimge("duraklat", "M7.2 5h1.6a1.2 1.2 0 0 1 1.2 1.2v11.6a1.2 1.2 0 0 1-1.2 1.2H7.2A1.2 1.2 0 0 1 6 17.8V6.2A1.2 1.2 0 0 1 7.2 5z", "M15.2 5h1.6a1.2 1.2 0 0 1 1.2 1.2v11.6a1.2 1.2 0 0 1-1.2 1.2h-1.6a1.2 1.2 0 0 1-1.2-1.2V6.2A1.2 1.2 0 0 1 15.2 5z")
    val Oynat = dolguSimge("oynat", "M7 4l13 8-13 8z")
    val Sonraki = dolguSimge("sonraki", "M15.5 5h2.5v14h-2.5zM4 5v14l10-7z")
    val Konum = cizgiSimge("konum", "M12 21s7-6.2 7-12a7 7 0 1 0-14 0c0 5.8 7 12 7 12z", "M12 6.5a2.5 2.5 0 1 1 0 5a2.5 2.5 0 1 1 0-5z", kalinlik = 2f)
    val Onay = cizgiSimge("onay", "M7.5 12.5l3 3 6-6.5", kalinlik = 2f)
}

private val arapRakamlar = "٠١٢٣٤٥٦٧٨٩"
fun arapcaRakam(n: Int): String = n.toString().map { arapRakamlar[it - '0'] }.joinToString("")

/** Sûre kartuşu (altıgen uçlu levha, noktalı iç çizgi, iki uçta sekiz köşeli yıldız). */
@Composable
fun SureKartusu(arapcaAd: String, alt: String?, r: OkuyucuRenkleri, modifier: Modifier = Modifier,
                yukseklik: Dp = 78.dp, yazi: TextUnit = 27.sp, yildiz: Boolean = true) {
    Box(modifier.fillMaxWidth().height(yukseklik).drawBehind {
        val w = size.width; val h = size.height
        val uc = h * 30f / 78f
        val dis = Path().apply {
            moveTo(uc, h * 4f / 78f); lineTo(w - uc, h * 4f / 78f); lineTo(w - h * 4f / 78f, h / 2)
            lineTo(w - uc, h * 74f / 78f); lineTo(uc, h * 74f / 78f); lineTo(h * 4f / 78f, h / 2); close()
        }
        drawPath(dis, r.kartusZemin)
        drawPath(dis, Renk.TezhipAltin, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Miter))
        val iu = h * 36f / 78f
        val ic = Path().apply {
            moveTo(iu, h * 10f / 78f); lineTo(w - iu, h * 10f / 78f); lineTo(w - h * 15f / 78f, h / 2)
            lineTo(w - iu, h * 68f / 78f); lineTo(iu, h * 68f / 78f); lineTo(h * 15f / 78f, h / 2); close()
        }
        drawPath(ic, r.kartusNoktali, style = Stroke(0.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5.dp.toPx(), 3.dp.toPx()))))
        if (yildiz) {
            val k = 14f * h / 78f
            listOf(Offset(32f * h / 78f, h / 2), Offset(w - 32f * h / 78f, h / 2)).forEach { m ->
                sekizKose(m, k, Renk.TezhipAltin, 1.1.dp.toPx())
                drawCircle(Renk.TezhipAltinAcik, 2.4.dp.toPx(), m)
            }
        }
    }, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(arapcaAd, style = TextStyle(fontFamily = MushafYazi, fontSize = yazi, lineHeight = yazi * 1.25f,
                color = Renk.TezhipAltinAcik, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center), maxLines = 1)
            if (alt != null) Text(alt, fontFamily = Manrope, fontSize = 10.5.sp, letterSpacing = 1.7.sp,
                fontWeight = FontWeight.SemiBold, color = r.kartusAlt, maxLines = 1)
        }
    }
}

private fun DrawScope.sekizKose(m: Offset, k: Float, renk: Color, cizgi: Float) {
    val tl = Offset(m.x - k / 2, m.y - k / 2)
    drawRect(renk, tl, Size(k, k), style = Stroke(cizgi))
    rotate(45f, m) { drawRect(renk, tl, Size(k, k), style = Stroke(cizgi)) }
}

/** Altın halka içinde Arapça-Hint rakamlı âyet numarası (30 dp). */
@Composable
fun AyetNumarasi(no: Int, aktif: Boolean, r: OkuyucuRenkleri, boyut: Dp = 30.dp) {
    Box(Modifier.size(boyut).border(1.5.dp, if (aktif) r.numaraCerceveAktif else r.numaraCerceve, CircleShape),
        contentAlignment = Alignment.Center) {
        Text(arapcaRakam(no), fontFamily = Manrope, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
            color = if (aktif) r.numaraAktif else r.numara, maxLines = 1)
    }
}

/** MushafSayfa.dc.html köşe rozeti: koyu kare, altın sekiz köşe ve nokta. */
@Composable
fun KoseRozeti(modifier: Modifier = Modifier) {
    Canvas(modifier.size(34.dp)) {
        val o = size.width / 34f
        drawRect(Renk.Murekkep, Offset(o, o), Size(32 * o, 32 * o))
        sekizKose(Offset(17 * o, 17 * o), 14 * o, Renk.TezhipAltinAcik, 1.2.dp.toPx())
        drawCircle(Renk.TezhipAltinAcik, 2.6f * o, Offset(17 * o, 17 * o))
    }
}

/** Baklava biçimli sayfa numarası. */
@Composable
fun ElmasSayfaNo(no: Int, r: OkuyucuRenkleri) {
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(34.dp).rotate(45f).background(r.kagit).border(1.4.dp, Renk.TezhipAltin))
        Text(no.toString(), fontFamily = Manrope, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = r.sayfaUst)
    }
}

/** "Okunuyor" ses dalgası: 4 çubuk; sistem animasyonu kapalıysa da sabit görünür. */
@Composable
fun SesDalgasi(renk: Color, calisiyor: Boolean) {
    val t = rememberInfiniteTransition(label = "dalga")
    val f by t.animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "f")
    val temel = listOf(6f, 13f, 9f, 12f)
    Row(Modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        temel.forEachIndexed { i, h ->
            val oran = if (calisiyor) 0.45f + 0.55f * (if (i % 2 == 0) f else 1f - f) else 1f
            Box(Modifier.width(3.dp).height((h * oran).coerceAtLeast(3f).dp).background(renk, RoundedCornerShape(2.dp)))
        }
    }
}

/** MushafSayfa.dc.html çift (double) altın çerçeve: 3 dp, iki ince çizgi. */
fun Modifier.ciftCerceve(renk: Color): Modifier = drawBehind {
    val c = 1.dp.toPx()
    drawRect(renk, style = Stroke(c), topLeft = Offset(c / 2, c / 2), size = Size(size.width - c, size.height - c))
    drawRect(renk, style = Stroke(c), topLeft = Offset(c * 2.5f, c * 2.5f), size = Size(size.width - c * 5, size.height - c * 5))
}

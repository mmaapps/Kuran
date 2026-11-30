package com.atasoyyazilim.kurankerim.ui.bilesenler

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atasoyyazilim.kurankerim.ui.nav.Ekran
import com.atasoyyazilim.kurankerim.ui.theme.LocalTemaRenkleri
import com.atasoyyazilim.kurankerim.ui.theme.Manrope
import com.atasoyyazilim.kurankerim.ui.theme.Renk

/** Tasarımdaki çizgi ikonlar (24×24 görünüm, 1.8 çizgi, yuvarlak uç). Yol verileri .dc.html dosyalarından. */
private fun cizgiIkon(ad: String, vararg yollar: String): ImageVector =
    ImageVector.Builder(
        name = ad,
        defaultWidth = 23.dp,
        defaultHeight = 23.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        yollar.forEach { d ->
            addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }.build()

private data class Sekme(val ekran: Ekran, val etiket: String, val ikon: ImageVector)

private val sekmeler = listOf(
    Sekme(Ekran.ANA, "Ana sayfa", cizgiIkon("ana", "M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z")),
    Sekme(Ekran.MUSHAF, "Kur'an", cizgiIkon("kuran", "M4 5a2 2 0 0 1 2-2h6v18H6a2 2 0 0 1-2-2z", "M12 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-6")),
    Sekme(Ekran.VAKITLER, "Vakitler", cizgiIkon("vakitler", "M12 5a8 8 0 1 1 0 16a8 8 0 1 1 0-16z", "M12 9v4l2.5 2", "M9 2h6")),
    Sekme(Ekran.ILMIHAL, "İlmihal", cizgiIkon("ilmihal", "M5 4h14v16H5z", "M9 8h6M9 12h6M9 16h3"))
)

/**
 * Alt menü — AnaSayfa.dc.html: 4 sekme (Ana sayfa, Kur'an, Vakitler, İlmihal), üstte 1 dp çizgi,
 * aktif sekme koyu yeşil + ExtraBold. Hadis ve Ayarlar ana sayfadaki bölümlerden açılır.
 */
@Composable
fun AltSekmeCubugu(aktif: Ekran, git: (Ekran) -> Unit, modifier: Modifier = Modifier) {
    val r = LocalTemaRenkleri.current
    Column(modifier.fillMaxWidth().background(r.kart)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(if (r.gece) r.kenar else Renk.KumKenar))
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            sekmeler.forEach { s ->
                val secili = s.ekran == aktif
                val renk = if (secili) (if (r.gece) r.aktif else Renk.Murekkep) else (if (r.gece) r.ikincil else Renk.Kul)
                Column(
                    Modifier
                        .widthIn(min = 60.dp)
                        .heightIn(min = 48.dp)
                        .selectable(selected = secili, role = Role.Tab, onClick = { git(s.ekran) }),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(s.ikon, contentDescription = null, tint = renk, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        s.etiket,
                        color = renk,
                        fontFamily = Manrope,
                        fontSize = 11.sp,
                        fontWeight = if (secili) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

package com.atasoyyazilim.kurankerim.ses

import com.atasoyyazilim.kurankerim.data.Dua
import com.atasoyyazilim.kurankerim.data.Esma
import com.atasoyyazilim.kurankerim.data.Hadis
import com.atasoyyazilim.kurankerim.data.IlmihalBolumu
import com.atasoyyazilim.kurankerim.data.NamazAdimi
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Kotlin bölüm/anahtar kuralı scripts/turkce_ses_uret.py ile birebir aynı olmalı. */
class TurkceSesAnahtarTest {
    private fun dosya(yol:String)=listOf(File("src/main/$yol"),File("app/src/main/$yol")).first{it.isFile}
    private fun json(ad:String)=JSONObject(dosya("assets/content/$ad").readText(Charsets.UTF_8))
    private fun JSONArray.nesneler()=(0 until length()).map{getJSONObject(it)}

    @Test fun pythonIleAyniAnahtar(){
        // scripts/test_turkce_ses.py içindeki değerler.
        assertEquals("dd16490cfaa76320d356",TurkceSesKurali.anahtar("Allah'a iman"))
        assertEquals("023571731860a01be1d8",TurkceSesKurali.anahtar("Şükür, ığdır, Öğün, çü"))
        assertEquals(TurkceSesKurali.anahtar("Allah'a iman"),TurkceSesKurali.anahtar("  Allah'a\n iman "))
        assertEquals("Amél ancak niyete",TurkceSesKurali.normalize("  Amél\n\t ancak niyete  "))
        assertEquals("İ",TurkceSesKurali.normalize("İ"))
    }

    @Test fun erkekSesTanimi(){
        assertTrue(TurkceSesKurali.erkekMi("tr-TR-male-1",emptySet()))
        assertTrue(TurkceSesKurali.erkekMi("x",setOf("gender=male")))
        assertFalse(TurkceSesKurali.erkekMi("tr-tr-x-female",setOf("gender=female")))
        val a=TurkceSesAdayi("kadin","tr","TR",500,100,false,true,false)
        val e=TurkceSesAdayi("erkek","tr","TR",300,100,false,true,true)
        assertEquals("erkek",TurkceSesKurali.sirala(listOf(a,e),false).first().ad)
    }

    /** Uygulamanın okuduğu bölümler (Python ham_bolumler ile aynı alanlar). */
    private fun uygulamaBolumleri():List<String>{
        val r=mutableListOf<String>()
        val xml=dosya("res/values/strings.xml").readText(Charsets.UTF_8)
        r+=Regex("<string name=\"turkce_ses_ornek\">([^<]*)</string>").find(xml)!!.groupValues[1]
        json("dualar/dualar.json").getJSONArray("dualar").nesneler().forEach{
            r+=TurkceAnlatim.dua(Dua(it.getString("id"),it.getString("ad"),it.getString("kategori"),it.getString("arapca"),
                it.optString("okunus"),it.getString("anlam"),it.getString("kaynak")))
        }
        listOf("namaz/abdest.json","namaz/namaz.json").forEach{f->json(f).getJSONArray("adimlar").nesneler().forEach{
            r+=TurkceAnlatim.namaz(NamazAdimi(it.getInt("no"),it.getString("cizim"),it.getString("baslik"),it.optString("hukum"),
                it.getString("aciklama"),it.optString("gorsel"),it.optString("arapca"),it.optString("okunus")))
        }}
        json("ilmihal/ilmihal.json").getJSONArray("bolumler").nesneler().forEach{
            val m=it.optJSONArray("maddeler")?.let{a->(0 until a.length()).map(a::getString)}.orEmpty()
            r+=TurkceAnlatim.ilmihal(IlmihalBolumu(it.getString("id"),it.getString("baslik"),it.optString("alt_baslik"),m))
        }
        json("hadis/hadisler.json").getJSONArray("hadisler").nesneler().forEach{
            r+=TurkceAnlatim.hadis(Hadis(it.getString("id"),it.getString("kategori"),it.getString("arapca"),
                it.getString("turkce"),it.getString("kaynak"),it.getString("derece")))
        }
        json("esma/esma.json").getJSONArray("isimler").nesneler().forEach{
            r+=TurkceAnlatim.esma(Esma(it.getInt("no"),it.getString("arapca"),it.getString("okunus"),it.getString("anlam")))
        }
        return r.map(TurkceSesKurali::normalize).filter{it.isNotEmpty()}
    }

    @Test fun bolumlerTurkceVeArapcasiz(){
        val b=uygulamaBolumleri()
        assertTrue(b.size>50)
        assertTrue(b.all(TurkceSesKurali::uygun))
        assertFalse(b.any{it.contains("Rabbimiz! Bize dünyada")}) // âyet meali okunmaz
    }

    /** CI'da üretilen manifest varsa: Kotlin'in isteyeceği her anahtar pakette olmalı, metinler aynı olmalı. */
    @Test fun manifestIleUyum(){
        val f=listOf(File("src/main/assets/ses/turkce/manifest.json"),File("app/src/main/assets/ses/turkce/manifest.json")).firstOrNull{it.isFile}
            ?:return
        val m=JSONObject(f.readText(Charsets.UTF_8)).getJSONObject("bolumler")
        val beklenen=uygulamaBolumleri().associateBy(TurkceSesKurali::anahtar)
        assertEquals(beklenen.keys,m.keySet())
        for((k,metin) in beklenen){
            assertEquals(metin,m.getJSONObject(k).getString("metin"))
            assertTrue(File(f.parentFile,"$k.mp3").length()>1024)
        }
    }
}

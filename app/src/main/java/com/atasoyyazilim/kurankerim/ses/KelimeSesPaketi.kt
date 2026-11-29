package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipFile
import org.json.JSONObject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Tek yerel arşiv; hiçbir ZIP girdisi dosya sistemine açılmaz. */
object KelimeSesPaketi {
    private const val LIMIT=2L*1024*1024*1024
    private const val SES_LIMIT=2*1024*1024
    private fun dosya(c:Context)=File(c.noBackupFilesDir,"kelime_sesleri.zip")
    private fun sha(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it.toInt() and 255)}
    private fun oku(z:ZipFile,ad:String,max:Int):ByteArray{
        val e=z.getEntry(ad)?:error("Kayıt yok")
        require(e.size in 1L..max.toLong())
        return z.getInputStream(e).use{input->
            val b=ByteArray(e.size.toInt())
            var i=0
            while(i<b.size){val n=input.read(b,i,b.size-i);check(n>0);i+=n}
            check(input.read()==-1);b
        }
    }
    private fun json(z:ZipFile,ad:String)=JSONObject(oku(z,ad,16384).toString(Charsets.UTF_8))
    private fun manifest(c:Context,z:ZipFile):Int{
        val m=json(z,"manifest.json")
        val xml=c.assets.open("content/quran/quran-uthmani.xml").use{sha(it.readBytes())}
        require(m.getInt("schema")==1&&m.getString("source")=="QuranHive"&&m.getString("xml_sha256")==xml)
        val n=m.getInt("count")
        require(n in 1..100000&&z.size()==2*n+1)
        return n
    }
    fun sayi(c:Context):Int=runCatching{ZipFile(dosya(c)).use{manifest(c,it)}}.getOrDefault(0)
    suspend fun yukle(c:Context,uri:Uri):Int{
        val gecici=File.createTempFile("kelime-", ".tmp",c.noBackupFilesDir)
        try{
            c.contentResolver.openInputStream(uri)?.use{input->
                gecici.outputStream().use{out->
                    val buf=ByteArray(65536);var toplam=0L
                    while(true){
                        currentCoroutineContext().ensureActive()
                        val n=input.read(buf);if(n<0)break
                        toplam+=n;require(toplam<=LIMIT);out.write(buf,0,n)
                    }
                    out.fd.sync()
                }
            }?:error("Dosya açılamadı")
            val n=ZipFile(gecici).use{z->
                val count=manifest(c,z)
                val adlar=HashSet<String>()
                val e=z.entries()
                while(e.hasMoreElements()){
                    currentCoroutineContext().ensureActive()
                    val i=e.nextElement()
                    require(adlar.add(i.name)&&!i.isDirectory)
                    require(i.name=="manifest.json"||i.name.matches(Regex("[0-9]{3}_[0-9]{3}_[0-9]{3}\\.(json|mp3)")))
                    require(i.size in 1L..SES_LIMIT.toLong())
                }
                count
            }
            currentCoroutineContext().ensureActive()
            check(gecici.renameTo(dosya(c)))
            return n
        }finally{gecici.delete()}
    }
    fun ses(c:Context,s:Int,a:Int,w:Int,metin:String):ByteArray?=runCatching{
        val id=KelimeSesKurali.kimlik(s,a,w)?:return null
        ZipFile(dosya(c)).use{z->
            val j=json(z,"$id.json")
            if(!KelimeSesKurali.uygun(metin,j.getString("metin"),id,j.getString("dosya")))return null
            val ses=oku(z,"$id.mp3",SES_LIMIT)
            check(sha(ses)==j.getString("sha256"))
            ses
        }
    }.getOrNull()
    fun varMi(c:Context)=dosya(c).isFile
}

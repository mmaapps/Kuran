package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

/** Only a pinned QuranHive archive range is requested, never arbitrary URLs from content. */
object CevrimiciKelimeSesi {
    private const val ROOT="https://huggingface.co/datasets/quranhive/quran_word_by_word_audio/resolve/8577ea2/"
    private const val LIMIT=2*1024*1024
    private const val INDEX="ses/kelime/online-index.json"
    private const val KEY="cevrimici_kelime_sesi"
    private val fixes=setOf("002_281_008","003_152_032","003_161_014","019_077_006","019_097_004","055_014_005")
    private val bellek=object:LruCache<String,ByteArray>(8*1024*1024){override fun sizeOf(key:String,value:ByteArray)=value.size}
    @Volatile private var indeks:JSONObject?=null
    fun acik(c:Context)=c.getSharedPreferences("ses_ayarlari",Context.MODE_PRIVATE).getBoolean(KEY,true)
    fun ayarla(c:Context,acik:Boolean){
        c.getSharedPreferences("ses_ayarlari",Context.MODE_PRIVATE).edit().putBoolean(KEY,acik).apply()
        if(!acik)bellek.evictAll()
    }
    fun mevcut(c:Context)=acik(c)&&runCatching{c.assets.open(INDEX).use{true}}.getOrDefault(false)
    private fun sha(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it.toInt() and 255)}
    @Synchronized private fun index(c:Context):JSONObject{
        indeks?.let{return it}
        val j=c.assets.open(INDEX).bufferedReader(Charsets.UTF_8).use{JSONObject(it.readText())}
        require(j.getInt("schema")==1)
        val xml=c.assets.open("content/quran/quran-uthmani.xml").use{sha(it.readBytes())}
        require(j.getString("xml_sha256")==xml)
        require(j.getLong("archive_size") in 1L..4_000_000_000L)
        indeks=j;return j
    }
    private fun izinli(u:URL):Boolean{
        val h=u.host.lowercase(java.util.Locale.ROOT)
        return u.protocol=="https" && (u.port==-1||u.port==443) && u.userInfo==null &&
            (h=="huggingface.co"||h.endsWith(".huggingface.co")||h=="hf.co"||h.endsWith(".hf.co"))
    }
    private suspend fun indir(url:String,start:Long?,n:Int,total:Long):ByteArray{
        require(n in 1..LIMIT)
        var u=URL(url)
        repeat(6){
            currentCoroutineContext().ensureActive()
            require(izinli(u))
            val conn=u.openConnection() as HttpURLConnection
            conn.instanceFollowRedirects=false
            conn.connectTimeout=8000;conn.readTimeout=8000
            conn.setRequestProperty("Accept-Encoding","identity")
            val range=if(start==null)null else "$start-"+(start+n-1)
            if(range!=null)conn.setRequestProperty("Range","bytes="+range)
            try{
                val status=conn.responseCode
                if(status in listOf(301,302,303,307,308)){
                    u=URL(u,conn.getHeaderField("Location")?:error("Yönlendirme yok"))
                }else{
                    if(range!=null){
                        check(status==206)
                        check(conn.getHeaderField("Content-Range")=="bytes "+range+"/"+total)
                    }else check(status==200)
                    return conn.inputStream.use{inp->
                        val buf=ByteArray(n);var pos=0
                        while(pos<n){currentCoroutineContext().ensureActive();val k=inp.read(buf,pos,n-pos);check(k>0);pos+=k}
                        check(inp.read()==-1);buf
                    }
                }
            }finally{conn.disconnect()}
        }
        error("Yönlendirme sınırı")
    }
    suspend fun ses(c:Context,s:Int,a:Int,w:Int,metin:String):ByteArray?{
        if(!mevcut(c))return null
        return try{
            val key=KelimeSesKurali.kimlik(s,a,w)?:return null
            val j=index(c)
            val row=j.getJSONObject("verses").optJSONObject("$s:$a")?.optJSONArray(w.toString())?:return null
            if(row.getString(0)!=metin)return null
            bellek.get(key)?.let{return it}
            val id=row.getString(1)
            require(id.matches(Regex("[0-9]{3}_[0-9]{3}_[0-9]{3}")))
            val start=row.getLong(2);val n=row.getInt(3);val method=row.getInt(4);val size=row.getInt(5)
            val digest=row.getString(6);val fix=row.getBoolean(7);val total=j.getLong("archive_size")
            require(n in 1..LIMIT&&size in 1..LIMIT&&method in listOf(0,8))
            val data=if(fix){
                require(id in fixes && method==0 && size==n)
                indir(ROOT+"fixes/$id.mp3",null,n,total)
            }else{
                require(start>=0&&start<=total-n)
                indir(ROOT+"qh-quran-word-audio-files.zip",start,n,total)
            }
            val bytes=if(method==0)data else{
                val inflater=Inflater(true)
                try{
                    InflaterInputStream(data.inputStream(),inflater).use{inp->
                        val out=ByteArrayOutputStream(size);val buf=ByteArray(8192)
                        while(true){currentCoroutineContext().ensureActive();val k=inp.read(buf);if(k<0)break;check(out.size()+k<=size);out.write(buf,0,k)}
                        out.toByteArray()
                    }
                }finally{inflater.end()}
            }
            currentCoroutineContext().ensureActive()
            check(bytes.size==size&&sha(bytes)==digest)
            if(!acik(c))return null
            bellek.put(key,bytes)
            bytes
        }catch(e:CancellationException){throw e}catch(_:Exception){null}
    }
}

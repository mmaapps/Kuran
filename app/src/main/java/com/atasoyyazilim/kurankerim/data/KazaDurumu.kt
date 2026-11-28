package com.atasoyyazilim.kurankerim.data

data class KazaDurumu(val sayaclar:List<Int> = List(6){0},val tarih:String="",val bugun:Int=0,val hatirlatma:Boolean=false){
    val toplam:Long get()=sayaclar.sumOf{it.toLong()}
    fun gun(yeni:String)=if(tarih==yeni)this else copy(tarih=yeni,bugun=0)
    fun ayarla(i:Int,n:Int):KazaDurumu{
        require(i in 0..5)
        return copy(sayaclar=sayaclar.mapIndexed{j,s->if(j==i)n.coerceIn(0,MAX)else s})
    }
    fun degistir(i:Int,artis:Boolean):KazaDurumu{
        require(i in 0..5)
        val n=sayaclar[i]
        if(artis)return ayarla(i,n+1)
        if(n==0)return this
        return ayarla(i,n-1).copy(bugun=(bugun.toLong()+1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
    }
    companion object{const val MAX=999999}
}

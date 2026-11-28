package com.atasoyyazilim.kurankerim.data

data class HatimDurumu(val okunan:Set<Int> = emptySet(),val hedef:Int=5) {
    val sayi:Int get()=okunan.count{it in 1..604}
    val oran:Float get()=sayi/604f
    val yuzde:Int get()=sayi*100/604
    val kalanGun:Int get()=(604-sayi+hedef-1)/hedef
    fun tamamlandi(sayfalar:Set<Int>):Boolean=sayfalar.isNotEmpty()&&okunan.containsAll(sayfalar)
    companion object {
        val HEDEFLER=listOf(2,5,10,20)
        fun oku(kayit:Set<String>,hedef:Int)=HatimDurumu(kayit.mapNotNull{it.toIntOrNull()?.takeIf{n->n in 1..604}}.toSet(),hedef.takeIf{it in HEDEFLER}?:5)
    }
}

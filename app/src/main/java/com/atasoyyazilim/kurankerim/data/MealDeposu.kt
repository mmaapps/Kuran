package com.atasoyyazilim.kurankerim.data

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

/** Paket içi mealleri bir kez okur ve süreç boyunca saklar. */
object MealDeposu {
    private val onbellek = ConcurrentHashMap<MealKaynagi, MealVerisi>()

    fun oku(c: Context, kaynak: MealKaynagi): MealVerisi? {
        onbellek[kaynak]?.let { return it }
        val dosya = kaynak.dosya ?: return null
        val mushaf = IcerikDeposu(c.applicationContext).mushaf() ?: return null
        return try {
            c.assets.open(dosya).use { MealVerisi.oku(it, mushaf.sureler.map { s -> s.ayetSayisi }) }.also { onbellek[kaynak] = it }
        } catch (e: Exception) {
            android.util.Log.e("MealDeposu", "Meal okunamadı: ${kaynak.kimlik}", e)
            null
        }
    }
}

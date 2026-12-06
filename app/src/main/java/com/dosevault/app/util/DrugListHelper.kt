package com.dosevault.app.util

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.InputStream
import java.util.*
import java.util.zip.GZIPInputStream

object DrugListHelper {
    private var drugList: List<String>? = null

    fun loadDrugList(context: Context) {
        if (drugList != null) return
        try {
            val fileName = "medications.json.gz"
            val inputStream = context.assets.open(fileName)
            val json = decompressGzip(inputStream)
            val type = object : TypeToken<List<String>>() {}.type
            drugList = Gson().fromJson(json, type)
        } catch (e: Exception) {
            e.printStackTrace()
            drugList = emptyList()
        }
    }

    private fun decompressGzip(inputStream: InputStream): String {
        return GZIPInputStream(inputStream).bufferedReader().use { it.readText() }
    }

    /**
     * Finds the closest matching drug name from the local list.
     */
    fun findClosestMatch(input: String): String? {
        val list = drugList ?: return null
        if (list.isEmpty()) return null
        
        val normalizedInput = input.lowercase(Locale.getDefault())
        
        // Try exact match first (case-insensitive)
        list.find { it.lowercase(Locale.getDefault()) == normalizedInput }?.let { return it }
        
        // Try simple contains
        list.find { it.lowercase(Locale.getDefault()).contains(normalizedInput) }?.let { return it }
        
        // Simple Levenshtein distance could be added here for better fuzzy matching
        return null
    }

    fun getDrugList(): List<String> = drugList ?: emptyList()
}

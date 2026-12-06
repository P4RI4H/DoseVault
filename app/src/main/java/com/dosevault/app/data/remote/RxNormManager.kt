package com.dosevault.app.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object RxNormManager {
    private const val BASE_URL = "https://rxnav.nlm.nih.gov/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val service = retrofit.create(RxNormService::class.java)

    /**
     * Resolves a drug name to its RxCUI.
     * Uses findRxcui first, then falls back to approximateTerm if needed.
     */
    suspend fun getRxCUI(name: String): String? {
        return try {
            val exact = service.findRxcui(name)
            val rxcui = exact.idGroup.rxnormId?.firstOrNull()
            
            if (rxcui != null) {
                rxcui
            } else {
                // Try fuzzy matching
                val fuzzy = service.approximateTerm(name)
                fuzzy.approximateGroup.candidate?.maxByOrNull { it.score }?.rxcui
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Checks for interactions between a list of medication names.
     */
    suspend fun checkInteractions(names: List<String>): List<String> {
        if (names.size < 2) return emptyList()

        val rxcuis = names.mapNotNull { getRxCUI(it) }
        if (rxcuis.size < 2) return emptyList()

        return try {
            val response = service.checkInteractions(rxcuis.joinToString("+"))
            val interactions = mutableListOf<String>()
            
            response.fullInteractionTypeGroup?.forEach { group ->
                group.fullInteractionType?.forEach { type ->
                    type.interactionPair?.forEach { pair ->
                        pair.description?.let { interactions.add(it) }
                    }
                }
            }
            interactions
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}

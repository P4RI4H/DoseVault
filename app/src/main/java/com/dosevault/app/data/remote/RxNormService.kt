package com.dosevault.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface RxNormService {
    /**
     * Search for a drug by name to get its RxCUI (RxNorm Concept Unique Identifier)
     */
    @GET("REST/rxcui.json")
    suspend fun findRxcui(
        @Query("name") drugName: String,
        @Query("allsrc") allsrc: Int = 0
    ): RxCUIResponse

    /**
     * Handle typos or misspellings to find approximate drug names and their RxCUIs
     */
    @GET("REST/approximateTerm.json")
    suspend fun approximateTerm(
        @Query("term") term: String,
        @Query("maxEntries") maxEntries: Int = 5
    ): ApproximateTermResponse

    /**
     * Check interactions between a list of RxCUIs.
     * Note: Official NLM Interaction API was discontinued in Jan 2024.
     * This is a placeholder for a replacement service (e.g. RxCheck.dev or similar).
     */
    @GET("REST/interaction/list.json")
    suspend fun checkInteractions(
        @Query("rxcuis") rxcuis: String
    ): InteractionResponse
}

data class RxCUIResponse(val idGroup: IdGroup)
data class IdGroup(val rxnormId: List<String>?)

data class ApproximateTermResponse(val approximateGroup: ApproximateGroup)
data class ApproximateGroup(val candidate: List<Candidate>?)
data class Candidate(val rxcui: String, val score: Int, val rank: Int)

data class InteractionResponse(
    val nlmDisclaimer: String?,
    val fullInteractionTypeGroup: List<FullInteractionTypeGroup>?
)

data class FullInteractionTypeGroup(
    val fullInteractionType: List<FullInteractionType>?
)

data class FullInteractionType(
    val interactionPair: List<InteractionPair>?,
    val minConcept: List<MinConcept>?
)

data class InteractionPair(
    val interactionConcept: List<InteractionConcept>?,
    val severity: String?,
    val description: String?
)

data class InteractionConcept(
    val minConceptItem: MinConcept?,
    val sourceConceptItem: SourceConceptItem?
)

data class MinConcept(val rxcui: String, val name: String, val tty: String)
data class SourceConceptItem(val id: String, val name: String, val url: String?)

package com.example.offbyone.core.network

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface DsaApiService {

    // --- Dynamic GET-only /api/* endpoints (wrapped in ApiEnvelopeDto) ---

    @GET("api/health")
    suspend fun getApiHealth(): Response<ApiEnvelopeDto<HealthDto>>

    @GET("health")
    suspend fun getHealth(): Response<ApiEnvelopeDto<HealthDto>>

    @GET("api/manifest")
    suspend fun getApiManifest(): Response<ApiEnvelopeDto<ApiManifestDto>>

    @GET("api/problems")
    suspend fun getApiProblems(
        @Query("topic") topic: String? = null,
        @Query("pattern") pattern: String? = null,
        @Query("difficulty") difficulty: String? = null,
        @Query("search") search: String? = null,
        @Query("exclude_solved") excludeSolved: Boolean? = null,
        @Query("solved_bits") solvedBits: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("cursor") cursor: String? = null,
        @Query("fields") fields: String? = null
    ): Response<ApiEnvelopeDto<ApiProblemsPageDto>>

    @GET("api/problems/{id}")
    suspend fun getApiProblemDetail(
        @Path("id") id: Int,
        @Query("fields") fields: String? = null
    ): Response<ApiEnvelopeDto<ProblemDetailDto>>

    @GET("api/smart/analyze")
    suspend fun getSmartAnalyze(
        @Query("solved_bits") solvedBits: String? = null,
        @Query("fields") fields: String? = null,
        @Query("recommendation_limit") recommendationLimit: Int? = null
    ): Response<ApiEnvelopeDto<ApiSmartAnalyzeDto>>

    @GET("api/roadmaps/{topic}")
    suspend fun getApiRoadmapTopic(
        @Path("topic") topic: String,
        @Query("solved_bits") solvedBits: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null
    ): Response<ApiEnvelopeDto<ApiRoadmapTopicDto>>

    @GET("api/roadmaps/{topic}/hard-set")
    suspend fun getApiRoadmapHardSet(
        @Path("topic") topic: String,
        @Query("solved_bits") solvedBits: String? = null,
        @Query("mode") mode: String = "hard",
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null
    ): Response<ApiEnvelopeDto<ApiHardSetResponseDto>>

    @GET("api/drills/pattern-sprint")
    suspend fun getApiPatternSprint(
        @Query("topic") topic: String? = null,
        @Query("difficulty") difficulty: String? = null,
        @Query("count") count: Int? = null,
        @Query("seed") seed: String? = null,
        @Query("solved_bits") solvedBits: String? = null
    ): Response<ApiEnvelopeDto<ApiPatternSprintResponseDto>>

    @GET("api/drills/parsons")
    suspend fun getApiParsons(
        @Query("topic") topic: String? = null,
        @Query("count") count: Int? = null,
        @Query("reveal") reveal: Boolean? = null
    ): Response<ApiEnvelopeDto<ApiParsonsResponseDto>>

    @GET("api/daily")
    suspend fun getApiDaily(): Response<ApiEnvelopeDto<ApiDailyDto>>

    @GET("daily")
    suspend fun getDaily(): Response<ApiEnvelopeDto<ApiDailyDto>>

    @GET("random")
    suspend fun getRandomProblems(
        @Query("count") count: Int? = null,
        @Query("audience") audience: String? = null,
        @Query("pattern") pattern: String? = null,
        @Query("difficulty") difficulty: String? = null,
        @Query("exclude") exclude: String? = null,
        @Query("seed") seed: String? = null,
        @Query("offset") offset: Int? = null
    ): Response<ApiEnvelopeDto<RandomProblemsResponseDto>>

    // --- Static /data/* endpoints for offline catalog seeding ---

    @GET("data/manifest.json")
    suspend fun getManifest(): ManifestDto

    @Streaming
    @GET
    suspend fun downloadStream(@Url relativePath: String): ResponseBody

    @GET
    suspend fun getRoadmaps(@Url relativePath: String): List<RoadmapDto>

    @GET
    suspend fun getPatternSprint(@Url relativePath: String): List<PatternSprintDto>

    @GET
    suspend fun getParsons(@Url relativePath: String): List<ParsonsDto>

    @GET
    suspend fun getProblemDetail(@Url relativePath: String): ProblemDetailDto
}

fun normalizeRelativePath(path: String): String = path.trimStart('/')

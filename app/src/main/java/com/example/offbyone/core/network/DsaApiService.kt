package com.example.offbyone.core.network

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface DsaApiService {
    @GET("health")
    suspend fun getHealth(): HealthDto

    @GET("daily")
    suspend fun getDaily(): DailyDto

    @GET("random")
    suspend fun getRandomProblems(
        @Query("count") count: Int? = null,
        @Query("audience") audience: String? = null,
        @Query("pattern") pattern: String? = null,
        @Query("difficulty") difficulty: String? = null,
        @Query("exclude") exclude: String? = null,
        @Query("seed") seed: String? = null,
        @Query("offset") offset: Int? = null
    ): RandomProblemsResponseDto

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

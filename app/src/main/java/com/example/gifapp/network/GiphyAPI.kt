package com.example.gifapp.network

import retrofit2.http.GET
import retrofit2.http.Query

interface GiphyAPI {

    @GET("v1/gifs/search")
    suspend fun searchGifs(
        @Query("api_key") apiKey: String,
        @Query("q") query: String,
        @Query("limit") limit: Int = 24,
        @Query("offset") offset: Int = 0
    ): GiphyResponse

    @GET("v1/gifs/trending")
    suspend fun getTrendingGifs(
        @Query("api_key") apiKey: String,
        @Query("limit") limit: Int = 24,
        @Query("offset") offset: Int = 0
    ): GiphyResponse
}

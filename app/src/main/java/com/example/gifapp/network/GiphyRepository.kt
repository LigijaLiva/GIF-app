package com.example.gifapp.network

interface GifRepository {
    suspend fun search(query: String, offset: Int, limit: Int): GiphyResponse
    suspend fun trending(offset: Int, limit: Int): GiphyResponse
}

class GiphyRepository(
    private val api: GiphyAPI,
    private val apiKey: String
) : GifRepository {

    override suspend fun search(query: String, offset: Int, limit: Int): GiphyResponse =
        api.searchGifs(
            apiKey = apiKey,
            query = query,
            limit = limit,
            offset = offset
        )

    override suspend fun trending(offset: Int, limit: Int): GiphyResponse =
        api.getTrendingGifs(
            apiKey = apiKey,
            limit = limit,
            offset = offset
        )
}

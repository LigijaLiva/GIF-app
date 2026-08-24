package com.example.gifapp.network

data class GiphyResponse(
    val data: List<GifData>,
    val pagination: GiphyPagination? = null
)

data class GiphyPagination(
    val total_count: Int = 0,
    val count: Int = 0,
    val offset: Int = 0
)

data class GifData(
    val id: String,
    val title: String = "",
    val images: GifImages
)

data class GifImages(
    val original: GifImage,
    val fixed_width: GifImage? = null,
    val preview_gif: GifImage? = null
)

data class GifImage(
    val url: String,
    val width: String? = null,
    val height: String? = null
)

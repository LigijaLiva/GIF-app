package com.example.gifapp.network

import coil3.ImageLoader
import coil3.gif.GifDecoder
import com.example.gifapp.BuildConfig
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

val networkModule = module {
    single {
        OkHttpClient.Builder().build()
    }

    single<GiphyAPI> {
        Retrofit.Builder()
            .baseUrl("https://api.giphy.com/")
            .client(get())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GiphyAPI::class.java)
    }

    single<GifRepository> {
        GiphyRepository(
            api = get(),
            apiKey = BuildConfig.GIPHY_API_KEY
        )
    }

    single {
        ImageLoader.Builder(androidContext())
            .components {
                add(GifDecoder.Factory())
            }
            .build()
    }
}

package com.example.gifapp

import android.app.Application
import com.example.gifapp.network.networkModule
import com.example.gifapp.network.NetworkMonitor
import com.example.gifapp.ui.GifViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.core.context.startKoin
import org.koin.dsl.module

// Initializes Koin dependency injection when the app starts.
class GifApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // Start Koin and register the app's dependencies.
        startKoin {
            androidContext(this@GifApp)
            modules(
                networkModule,
                module {
                    // Provides one shared instance for monitoring network connectivity.
                    single { NetworkMonitor(androidContext()) }

                    // Tells Koin how to create the GifViewModel and provide its dependencies.
                    viewModel {
                        GifViewModel(
                            repository = get(),
                            networkMonitor = get()
                        )
                    }
                }
            )
        }
    }
}
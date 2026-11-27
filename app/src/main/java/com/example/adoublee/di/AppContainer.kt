package com.example.adoublee.di

import android.content.Context
import com.example.adoublee.BuildConfig

/**
 * Container Manual DI sederhana untuk menyimpan dependensi aplikasi.
 * Penyimpanan token, Retrofit, dan repository akan dihubungkan mulai Fase 2.
 */
class AppContainer(
    val applicationContext: Context,
    val baseUrl: String = BuildConfig.BASE_URL
)

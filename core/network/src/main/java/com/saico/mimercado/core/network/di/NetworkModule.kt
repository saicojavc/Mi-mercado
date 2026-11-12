package com.saico.mimercado.core.network.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.saico.mimercado.core.network.BuildConfig
import com.saico.mimercado.core.network.api.OffApiService
import com.saico.mimercado.core.network.api.PexelsApiService
import com.saico.mimercado.core.network.api.USDAFoodDataService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance()
    }

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor { message ->
            var redacted = message
            if (redacted.contains("Authorization:", ignoreCase = true)) {
                redacted = redacted.replace(Regex("Authorization: .*", RegexOption.IGNORE_CASE), "Authorization: [REDACTED]")
            }
            if (redacted.contains("api_key=", ignoreCase = true)) {
                redacted = redacted.replace(Regex("api_key=[^&]*", RegexOption.IGNORE_CASE), "api_key=[REDACTED]")
            }
            android.util.Log.d("OkHttp", redacted)
        }.apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.HEADERS
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val userAgentInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "MiMercadoApp - Android")
                .build()
            chain.proceed(request)
        }

        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .addInterceptor(userAgentInterceptor)
            .build()
    }

    @Provides
    @Singleton
    @Named("USDARetrofit")
    fun provideUSDARetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.nal.usda.gov/fdc/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    @Named("OFFRetrofit")
    fun provideOFFRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    @Named("PexelsRetrofit")
    fun providePexelsRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.pexels.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideUSDAFoodDataService(@Named("USDARetrofit") retrofit: Retrofit): USDAFoodDataService {
        return retrofit.create(USDAFoodDataService::class.java)
    }

    @Provides
    @Singleton
    fun provideOffApiService(@Named("OFFRetrofit") retrofit: Retrofit): OffApiService {
        return retrofit.create(OffApiService::class.java)
    }

    @Provides
    @Singleton
    fun providePexelsApiService(@Named("PexelsRetrofit") retrofit: Retrofit): PexelsApiService {
        return retrofit.create(PexelsApiService::class.java)
    }
}

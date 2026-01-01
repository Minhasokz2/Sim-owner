package com.mainsim.info

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface ApiService {
    /**
     * FIX: The return type is now Call<String> to prevent a crash
     * when the server returns a plain string instead of JSON.
     */
    @GET("K/Komal.php")
    fun searchNumber(
        @Query("search") phoneNumber: String,
        @Query("type") type: String = "mobile"
    ): Call<String> // Changed from Call<List<SimDataResponse>>
}

object RetrofitClient {
    private const val BASE_URL = "https://paksimdetails.xyz/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            // IMPORTANT: Add ScalarsConverterFactory FIRST to handle plain strings.
            .addConverterFactory(ScalarsConverterFactory.create())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val apiService: ApiService by lazy {
        retrofit.create(ApiService::class.java)
    }
}

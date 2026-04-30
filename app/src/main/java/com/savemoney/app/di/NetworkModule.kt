package com.savemoney.app.di

import com.savemoney.app.data.remote.AuthInterceptor
import com.savemoney.app.data.remote.DataStoreTokenProvider
import com.savemoney.app.data.remote.TokenProvider
import com.savemoney.app.data.remote.api.CommunityApi
import com.savemoney.app.data.remote.api.MarketPriceApi
import com.savemoney.app.data.remote.api.PortfolioApi
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

/**
 * Binds the [TokenProvider] interface to its concrete [DataStoreTokenProvider] implementation.
 * Must be a separate abstract module because Dagger @Binds requires an abstract function.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class TokenModule {
    @Binds
    @Singleton
    abstract fun bindTokenProvider(
        impl: DataStoreTokenProvider
    ): TokenProvider
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /** Backend root — swap to your real server URL before release. */
    private const val BASE_URL = "https://savemoney-api.example.com/"

    // ─── Logging interceptor (shared) ─────────────────────────────────────────

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            // Set to NONE in release builds via BuildConfig check if desired
            level = HttpLoggingInterceptor.Level.BODY
        }

    // ─── Unauthenticated OkHttpClient (no JWT) ────────────────────────────────

    @Provides
    @Singleton
    @Named("public")
    fun providePublicOkHttpClient(
        logging: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(logging)
        .build()

    // ─── Authenticated OkHttpClient (injects JWT via AuthInterceptor) ─────────

    @Provides
    @Singleton
    @Named("authenticated")
    fun provideAuthenticatedOkHttpClient(
        logging: HttpLoggingInterceptor,
        tokenProvider: TokenProvider
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(tokenProvider))
        .addInterceptor(logging)
        .build()

    // ─── Retrofit instances ───────────────────────────────────────────────────

    /** Public Retrofit — for unauthenticated APIs (market prices, community). */
    @Provides
    @Singleton
    @Named("public")
    fun providePublicRetrofit(
        @Named("public") client: OkHttpClient
    ): Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    /** Authenticated Retrofit — for JWT-protected APIs (portfolio, transactions). */
    @Provides
    @Singleton
    @Named("authenticated")
    fun provideAuthenticatedRetrofit(
        @Named("authenticated") client: OkHttpClient
    ): Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    // ─── API interfaces ───────────────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideMarketPriceApi(@Named("public") retrofit: Retrofit): MarketPriceApi =
        retrofit.create(MarketPriceApi::class.java)

    @Provides
    @Singleton
    fun provideCommunityApi(@Named("public") retrofit: Retrofit): CommunityApi =
        retrofit.create(CommunityApi::class.java)

    /** PortfolioApi uses the authenticated client so JWT is injected automatically. */
    @Provides
    @Singleton
    fun providePortfolioApi(@Named("authenticated") retrofit: Retrofit): PortfolioApi =
        retrofit.create(PortfolioApi::class.java)
}

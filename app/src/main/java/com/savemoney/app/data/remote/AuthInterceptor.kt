package com.savemoney.app.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp interceptor that injects the JWT access token into every request.
 *
 * Attach this interceptor only to the authenticated [Retrofit] instance
 * (i.e., the one used for PortfolioApi, not for unauthenticated endpoints).
 *
 * Token lifecycle:
 *   - Token is read from [TokenProvider] on every request so it is always fresh.
 *   - If [TokenProvider.getAccessToken] returns null the request is sent without
 *     the header — the server will respond with 401 and the caller should
 *     redirect to the login screen.
 *
 * Usage (in NetworkModule):
 * ```
 * OkHttpClient.Builder()
 *     .addInterceptor(AuthInterceptor(tokenProvider))
 *     ...
 * ```
 */
class AuthInterceptor(
    private val tokenProvider: TokenProvider
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider.getAccessToken()

        val request = if (token != null) {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            chain.request()
        }

        return chain.proceed(request)
    }
}

/**
 * Contract for supplying the current JWT access token.
 *
 * Implement this in the auth/session module and bind it via Hilt.
 * A DataStore-backed implementation is the recommended approach:
 *
 * ```kotlin
 * class DataStoreTokenProvider @Inject constructor(
 *     private val dataStore: DataStore<Preferences>
 * ) : TokenProvider {
 *     override fun getAccessToken(): String? =
 *         runBlocking { dataStore.data.first()[ACCESS_TOKEN_KEY] }
 * }
 * ```
 */
interface TokenProvider {
    /** Returns the current valid JWT, or null if not authenticated. */
    fun getAccessToken(): String?
}

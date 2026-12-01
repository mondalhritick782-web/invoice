package com.businesspilot.data.supabase

import com.businesspilot.data.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

val supabaseClient: SupabaseClient by lazy {
    createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    ) {
        defaultSerializer = KotlinXSerializer(
            Json {
                encodeDefaults = true
                ignoreUnknownKeys = true
                coerceInputValues = true
                explicitNulls = false
            }
        )
        install(Auth)
        install(Postgrest)
    }
}

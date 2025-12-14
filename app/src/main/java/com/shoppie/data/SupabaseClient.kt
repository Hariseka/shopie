package com.shoppie.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage

object SupabaseClient {
    private const val SUPABASE_URL = "https://oplwrclctvpfobgewsat.supabase.co"
    private const val SUPABASE_KEY = "sb_publishable_uN1oyQ_epXONCN9dwv4O1g_YFfegW15"

    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        install(io.github.jan.supabase.gotrue.Auth)
        install(io.github.jan.supabase.postgrest.Postgrest)
        install(io.github.jan.supabase.storage.Storage)
        install(io.github.jan.supabase.realtime.Realtime)
    }
}



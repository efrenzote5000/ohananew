package com.example.nuevohana

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.json.Json

object SupabaseClientInstance {

    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://shhbszbhoexwdhtilwvs.supabase.co",
        supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InNoaGJzemJob2V4d2RodGlsd3ZzIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQ3Nzg4ODcsImV4cCI6MjA4MDM1NDg4N30.PcDg9f4x5NdHcMEYMDMSgb2KsYN_rp2xqFD5YfWN8Pg"
    ) {

        // Motor HTTP (Ktor)
        httpEngine = OkHttp.create()

        // -------- MÓDULOS SUPABASE --------
        install(Postgrest)   // Base de datos (tablas)

        // -------- SERIALIZADOR JSON --------
        defaultSerializer = KotlinXSerializer(
            Json {
                ignoreUnknownKeys = true  // Ignora columnas extra
                isLenient = true          // Acepta JSON “relajado”
                prettyPrint = false
            }
        )
    }
}

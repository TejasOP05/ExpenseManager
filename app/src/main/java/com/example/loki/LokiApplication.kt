package com.example.loki

import android.app.Application
import android.content.Context
import com.example.loki.data.DefaultLokiRepository
import com.example.loki.data.LokiRepository
import com.example.loki.data.local.LokiDatabase

class LokiApplication : Application() {
    lateinit var repository: LokiRepository
        private set
    lateinit var database: LokiDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        val db = LokiDatabase.getDatabase(this)
        database = db
        repository = DefaultLokiRepository(
            context = this,
            database = database
        )
    }

    companion object {
        fun getRepository(context: Context): LokiRepository {
            return (context.applicationContext as LokiApplication).repository
        }

        fun getDatabase(context: Context): LokiDatabase {
            return (context.applicationContext as LokiApplication).database
        }
    }
}
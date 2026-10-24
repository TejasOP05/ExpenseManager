package com.example.loki.data

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.loki.data.local.LokiDatabase

class DefaultLokiRepositoryFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DefaultLokiRepository(context, LokiDatabase.getDatabase(context)) as T
    }
}
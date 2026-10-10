package com.example.loki

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.loki.theme.LokiTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    handleIntent(intent)

    enableEdgeToEdge()
    setContent {
      LokiTheme { Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { MainNavigation() } }
    }
  }

  override fun onNewIntent(intent: Intent) {
      super.onNewIntent(intent)
      handleIntent(intent)
  }

  private fun handleIntent(intent: Intent) {
      val repository = (application as LokiApplication).repository
      when (intent.action) {
          Intent.ACTION_SEND -> {
              val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
              uri?.let {
                  lifecycleScope.launch {
                      repository.importDocument(it)
                  }
              }
          }
          Intent.ACTION_SEND_MULTIPLE -> {
              val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
              uris?.forEach { uri ->
                  lifecycleScope.launch {
                      repository.importDocument(uri)
                  }
              }
          }
      }
  }
}

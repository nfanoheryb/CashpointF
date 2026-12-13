package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.CashPointDatabase
import com.example.data.repository.CashPointRepository
import com.example.ui.screens.CashPointApp
import com.example.ui.theme.CashPointTheme
import com.example.ui.viewmodel.CashPointViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val deepLinkCodeFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureDeepLink(intent)

        val database = CashPointDatabase.getInstance(applicationContext)
        val repository = CashPointRepository(database.mvolaDao())

        setContent {
            CashPointTheme {
                val cashPointViewModel: CashPointViewModel = viewModel(
                    factory = CashPointViewModel.provideFactory(repository)
                )
                val deepLinkCode by deepLinkCodeFlow.collectAsStateWithLifecycle()
                CashPointApp(
                    viewModel = cashPointViewModel,
                    deepLinkCode = deepLinkCode,
                    onConsumeDeepLink = { deepLinkCodeFlow.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureDeepLink(intent)
    }

    private fun captureDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        val paramCode = data.getQueryParameter("code") ?: data.getQueryParameter("key")
        val extracted = when {
            !paramCode.isNullOrBlank() -> paramCode.trim()
            data.toString().contains("CPF1-", ignoreCase = true) -> data.toString()
            else -> null
        }
        if (!extracted.isNullOrBlank()) {
            deepLinkCodeFlow.value = extracted
        }
    }
}

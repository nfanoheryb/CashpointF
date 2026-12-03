package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.CashPointDatabase
import com.example.data.repository.CashPointRepository
import com.example.ui.screens.CashPointApp
import com.example.ui.theme.CashPointTheme
import com.example.ui.viewmodel.CashPointViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = CashPointDatabase.getInstance(applicationContext)
        val repository = CashPointRepository(database.mvolaDao())

        setContent {
            CashPointTheme {
                val cashPointViewModel: CashPointViewModel = viewModel(
                    factory = CashPointViewModel.provideFactory(repository)
                )
                CashPointApp(viewModel = cashPointViewModel)
            }
        }
    }
}

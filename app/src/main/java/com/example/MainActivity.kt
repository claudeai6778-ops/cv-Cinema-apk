package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.CineVaultApp
import com.example.ui.CineVaultViewModel
import com.example.ui.theme.CineVaultTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      CineVaultTheme {
        val viewModel: CineVaultViewModel = viewModel(
          factory = CineVaultViewModel.Factory(application)
        )
        CineVaultApp(viewModel = viewModel)
      }
    }
  }
}

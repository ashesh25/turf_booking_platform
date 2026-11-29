package com.gameon.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gameon.app.auth.AuthViewModel
import com.gameon.app.ui.GameOnTheme
import com.gameon.app.ui.HomeScreen
import com.gameon.app.ui.LoginScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GameOnTheme {
                val authViewModel: AuthViewModel = viewModel()
                val authState by authViewModel.state.collectAsState()
                if (authState.signedIn) HomeScreen(onSignOut = authViewModel::signOut) else LoginScreen(authViewModel)
            }
        }
    }
}
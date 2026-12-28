package com.vonsy.growthwall

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vonsy.growthwall.ui.GrowthViewModel
import com.vonsy.growthwall.ui.GrowthWallRoot
import com.vonsy.growthwall.ui.theme.GrowthWallTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GrowthViewModel by viewModels {
        val app = application as GrowthWallApp
        GrowthViewModel.Factory(app.repository, applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                GrowthWallTheme(
                    themeStyle = state.themeStyle,
                    viewportWidthDp = maxWidth.value,
                    viewportHeightDp = maxHeight.value,
                    sizeMode = state.tvSizeMode
                ) {
                    GrowthWallRoot(state = state, viewModel = viewModel)
                }
            }
        }
    }
}

package com.mino.pooltrainer.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.mino.pooltrainer.training.TableView

@Composable
fun TrainingScreen() {
    AndroidView(factory = { TableView(it) }, modifier = Modifier.fillMaxSize())
}

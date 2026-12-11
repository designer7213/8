package com.mino.pooltrainer

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.mino.pooltrainer.ui.AppNav
import com.mino.pooltrainer.ui.theme.MinoTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MinoTheme { AppNav() } }
    }
}

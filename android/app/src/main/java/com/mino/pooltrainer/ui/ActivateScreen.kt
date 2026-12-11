package com.mino.pooltrainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.mino.pooltrainer.AppGraph
import com.mino.pooltrainer.R
import com.mino.pooltrainer.license.LicenseState
import kotlinx.coroutines.launch

@Composable
fun ActivateScreen(onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<LicenseState?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().background(cs.background).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Text(stringResource(R.string.activate_license), style = MaterialTheme.typography.headlineSmall, color = cs.primary)
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            singleLine = true,
            label = { Text(stringResource(R.string.license_key_hint)) },
            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr), // keys stay LTR in Persian UI
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                busy = true
                scope.launch {
                    result = AppGraph.license.activate(key)
                    busy = false
                }
            },
            enabled = !busy && key.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text(stringResource(R.string.activate))
        }
        result?.let { Text(licenseText(it), color = if (it is LicenseState.Active) cs.primary else cs.error) }
    }
}

package com.mino.pooltrainer.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.mino.pooltrainer.R
import com.mino.pooltrainer.license.InstallationId
import java.util.Locale

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        .ifEmpty { Locale.getDefault().language }
    val setLang = { tag: String -> AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) }

    Column(
        Modifier.fillMaxSize().background(cs.background).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium, color = cs.secondary)
        listOf("fa" to "فارسی", "en" to "English").forEach { (tag, label) ->
            Row(
                Modifier.fillMaxWidth().clickable { setLang(tag) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = current.startsWith(tag), onClick = { setLang(tag) })
                Text(label, color = cs.onSurface)
            }
        }
        Text(stringResource(R.string.device_id), style = MaterialTheme.typography.titleMedium, color = cs.secondary)
        Text(InstallationId.get(ctx), color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

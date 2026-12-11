package com.mino.pooltrainer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mino.pooltrainer.AppGraph
import com.mino.pooltrainer.BuildConfig
import com.mino.pooltrainer.R
import com.mino.pooltrainer.license.LicenseState

@Composable
fun DashboardScreen(onTraining: () -> Unit, onActivate: () -> Unit, onSettings: () -> Unit) {
    val state by AppGraph.license.state.collectAsState()
    LaunchedEffect(Unit) { AppGraph.license.revalidate() }
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .background(cs.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = cs.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(stringResource(R.string.dashboard_subtitle), color = cs.onSurfaceVariant)
        MinoCard(stringResource(R.string.license_title), licenseText(state), state is LicenseState.Active, onActivate)
        MinoCard(stringResource(R.string.training_mode), stringResource(R.string.training_desc), false, onTraining)
        MinoCard(stringResource(R.string.settings), stringResource(R.string.settings_desc), false, onSettings)
        Text(
            stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
            color = cs.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
fun MinoCard(title: String, body: String, accent: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, if (accent) cs.primary else cs.surfaceVariant),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = cs.secondary, fontWeight = FontWeight.SemiBold)
            Text(body, color = cs.onSurface)
        }
    }
}

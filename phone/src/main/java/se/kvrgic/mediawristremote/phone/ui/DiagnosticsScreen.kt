package se.kvrgic.mediawristremote.phone.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DiagnosticsScreen(uiState: PhonePlayerUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DiagnosticsCard(uiState)
    }
}

@Composable
private fun DiagnosticsCard(uiState: PhonePlayerUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Diagnostics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Selected app: ${uiState.appLabel.ifBlank { "None" }}")
            Text("Package: ${uiState.appPackageName.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
            Text("Session: ${uiState.selectedSessionId.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
            Text("Artwork token: ${uiState.artworkToken.ifBlank { "none" }}", style = MaterialTheme.typography.bodySmall)
            Text("Raw actions: ${uiState.availableActions}", style = MaterialTheme.typography.bodySmall)
            Text(
                "Standard actions: ${uiState.standardActionDiagnostics.ifEmpty { listOf("none") }.joinToString()}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text("Notification actions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            uiState.notificationActionDiagnostics.ifEmpty { listOf("None exposed") }.forEach { action ->
                Text(action, style = MaterialTheme.typography.bodySmall)
            }
            Text("Custom actions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (uiState.customActionDiagnostics.isEmpty()) {
                Text("None exposed by this session.", style = MaterialTheme.typography.bodySmall)
            } else {
                uiState.customActionDiagnostics.forEach { action ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(action.label, style = MaterialTheme.typography.titleSmall)
                        Text(action.action, style = MaterialTheme.typography.bodySmall)
                        if (action.extras.isNotBlank()) Text("Extras: ${action.extras}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text("Last command", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(uiState.lastCommandRoute, style = MaterialTheme.typography.bodySmall)
        }
    }
}

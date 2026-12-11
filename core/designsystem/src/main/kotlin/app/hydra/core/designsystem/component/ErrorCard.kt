package app.hydra.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.HydraError

/**
 * Error surface with code, message and actions (§22.2, §62).
 *
 * Every error the app shows carries a code so support can act on it without guessing.
 */
@Composable
public fun ErrorCard(
    error: HydraError,
    onAction: (ErrorAction) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(
            modifier = Modifier.padding(HydraSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HydraSpacing.xs),
        ) {
            Text(
                text = error.code.name.replace('_', ' '),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = error.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(HydraSpacing.xs)) {
                if (error.retryable) {
                    TextButton(onClick = { onAction(ErrorAction.RETRY) }) { Text("Retry") }
                }
                when (error.action) {
                    ErrorAction.UPDATE_ENGINE -> {
                        TextButton(onClick = { onAction(ErrorAction.UPDATE_ENGINE) }) { Text("Update engine") }
                    }

                    ErrorAction.SIGN_IN -> {
                        TextButton(onClick = { onAction(ErrorAction.SIGN_IN) }) { Text("Sign in") }
                    }

                    ErrorAction.CHOOSE_FOLDER -> {
                        TextButton(onClick = { onAction(ErrorAction.CHOOSE_FOLDER) }) { Text("Choose folder") }
                    }

                    ErrorAction.REPORT -> {
                        TextButton(onClick = { onAction(ErrorAction.REPORT) }) { Text("Report details") }
                    }

                    ErrorAction.RETRY, ErrorAction.NONE -> {
                        Unit
                    }
                }
                if (onDismiss != null) {
                    TextButton(onClick = onDismiss) { Text("Dismiss") }
                }
            }
        }
    }
}

package app.hydra.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

/**
 * URL input with paste and clear affordances (§22.2, §24.1).
 *
 * States: empty, focused, valid, error, loading. The field is single-column and grows to five
 * lines so multi-URL batches stay visible.
 */
@Composable
public fun UrlInputField(
    value: String,
    onValueChange: (String) -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    enabled: Boolean = true,
    onGo: () -> Unit = {},
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Media link"
                    if (isLoading) stateDescription = "Analyzing"
                },
        enabled = enabled && !isLoading,
        label = { Text("Media link") },
        placeholder = { Text("Paste a video or playlist link") },
        isError = isError,
        supportingText = errorMessage?.let { { Text(it) } },
        minLines = 1,
        maxLines = 5,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear link")
                }
            } else {
                IconButton(onClick = onPaste) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste from clipboard")
                }
            }
        },
    )
}

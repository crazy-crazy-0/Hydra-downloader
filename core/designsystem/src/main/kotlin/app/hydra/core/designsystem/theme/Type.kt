package app.hydra.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography (§27).
 *
 * The default Material 3 scale is kept, with the display sizes tightened for a tool-like feel and
 * tabular numerals on data-dense rows.
 */
public val HydraTypography: Typography =
    Typography().let { base ->
        base.copy(
            displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold),
            headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium),
            labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium),
        )
    }

/** Monospaced style for sizes, speeds and timecodes. */
public val HydraNumericStyle: TextStyle =
    TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )

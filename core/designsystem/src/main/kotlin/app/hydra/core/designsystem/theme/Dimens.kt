package app.hydra.core.designsystem.theme

import androidx.compose.ui.unit.dp

/** Spacing and shape tokens on the 4 dp grid (§22.1). */
public object HydraSpacing {
    public val xs = 4.dp
    public val sm = 8.dp
    public val md = 12.dp
    public val lg = 16.dp
    public val xl = 24.dp
    public val xxl = 32.dp
}

/** Corner radii (§22.1). */
public object HydraRadius {
    public val small = 8.dp
    public val medium = 12.dp
    public val large = 16.dp
    public val extraLarge = 28.dp
}

/** Fixed component sizes referenced by more than one screen. */
public object HydraSizes {
    public val thumbnailWidth = 72.dp
    public val thumbnailHeight = 40.dp
    public val heroThumbnailHeight = 180.dp
    public val touchTarget = 48.dp
    public val progressHeight = 4.dp
}

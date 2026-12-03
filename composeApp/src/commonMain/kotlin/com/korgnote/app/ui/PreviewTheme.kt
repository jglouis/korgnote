package com.korgnote.app.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.tooling.preview.PreviewParameterProvider

/**
 * What every preview is drawn in: the app's own theme, light or dark as asked, on a surface of its
 * background colour.
 *
 * Each composable gets two previews of the standard theme, one per mode, rather than one
 * `@PreviewLightDark`, so the source shows both side by side; and one more that draws it in each of
 * the other themes ([DesignedThemes]), whose looks are more than colour. The theme is passed
 * outright, not read from the preview's night mode, because [KorgNoteTheme] also sets [OrgColors],
 * and not every preview renderer sets the mode. The pattern:
 *
 * ```
 * @Composable
 * private fun ThingPreview(dark: Boolean) = PreviewTheme(dark) { Thing(...) }
 *
 * @Preview(name = "Light")
 * @Composable
 * private fun ThingLightPreview() = ThingPreview(dark = false)
 *
 * @Preview(name = "Dark")
 * @Composable
 * private fun ThingDarkPreview() = ThingPreview(dark = true)
 *
 * @Preview
 * @Composable
 * private fun ThingThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
 *     InPreviewTheme(theme) { ThingPreview(dark = false) }
 * ```
 *
 * PreviewRenderTest checks that every composable has all three.
 */
@Composable
internal fun PreviewTheme(dark: Boolean, content: @Composable () -> Unit) {
    KorgNoteTheme(theme = LocalPreviewAppTheme.current, systemDark = dark) {
        Surface { content() }
    }
}

/**
 * Draws [content]'s [PreviewTheme] in [theme] instead of the standard one. Those themes are light
 * or dark by design, so the `dark` that [content] passes on makes no difference to them.
 */
@Composable
internal fun InPreviewTheme(theme: AppTheme, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPreviewAppTheme provides theme, content = content)
}

/** The theme [PreviewTheme] draws in; only previews set it. */
private val LocalPreviewAppTheme = staticCompositionLocalOf { AppTheme.Standard }

/** The themes besides [AppTheme.Standard], one preview each, named after them. */
internal class DesignedThemes : PreviewParameterProvider<AppTheme> {
    override val values = AppTheme.entries.filter { it != AppTheme.Standard }.asSequence()
    override fun getDisplayName(index: Int): String = values.elementAt(index).name
}

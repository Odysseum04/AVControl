package com.odysseum04.avcontrol.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.BackButton
import com.odysseum04.avcontrol.ui.components.Group
import com.odysseum04.avcontrol.ui.components.GroupLabel
import com.odysseum04.avcontrol.ui.components.NavRow
import com.odysseum04.avcontrol.ui.components.PageTitle
import com.odysseum04.avcontrol.ui.theme.Av

/** Third-party work shipped in the app, with the full licence text kept in `assets/licenses`. */
enum class License(@param:StringRes val title: Int, @param:StringRes val summary: Int, val file: String, val icon: ImageVector) {
    LIBRARIES(R.string.license_libraries, R.string.license_libraries_hint, "Apache-2.0.txt", Icons.Rounded.Code),
    FONT(R.string.license_font, R.string.license_font_hint, "GoogleSansFlex-OFL.txt", Icons.Rounded.TextFields),
}

/** Who the app is not from, what it does with data, and the licences of what it contains. */
@Composable
fun AboutScreen(onBack: () -> Unit, onOpenLicense: (License) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
    ) {
        BackButton(onBack)
        PageTitle(
            stringResource(R.string.about),
            Modifier.padding(horizontal = 4.dp),
            subtitle = stringResource(R.string.about_version, stringResource(R.string.app_name), appVersion(LocalContext.current)),
        )

        GroupLabel(stringResource(R.string.about_unofficial))
        Group { TextBlock { Paragraph(stringResource(R.string.about_unofficial_body)) } }

        GroupLabel(stringResource(R.string.privacy))
        Group {
            TextBlock {
                Paragraph(stringResource(R.string.privacy_none))
                Paragraph(stringResource(R.string.privacy_stored), Modifier.padding(top = 10.dp))
                Paragraph(stringResource(R.string.privacy_contact), Modifier.padding(top = 10.dp))
            }
        }

        GroupLabel(stringResource(R.string.licenses))
        Group {
            License.entries.forEach { license ->
                NavRow(
                    stringResource(license.title),
                    subtitle = stringResource(license.summary),
                    icon = license.icon,
                    onClick = { onOpenLicense(license) },
                )
            }
        }
    }
}

/** The full text of one licence. */
@Composable
fun LicenseScreen(license: License, onBack: () -> Unit) {
    val assets = LocalContext.current.assets
    // One item per paragraph: the text is long, and only what is on screen gets laid out.
    val paragraphs = remember(license) {
        assets.open("licenses/${license.file}").bufferedReader().use { it.readText() }.toParagraphs()
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        BackButton(onBack)
        PageTitle(stringResource(license.title), subtitle = stringResource(license.summary))
        LazyColumn(Modifier.weight(1f).padding(top = 8.dp)) {
            items(paragraphs) { Paragraph(it, Modifier.padding(bottom = 12.dp)) }
        }
    }
}

/** Joins the hard-wrapped lines of a licence file, so that the text wraps to the width of the screen. */
internal fun String.toParagraphs(): List<String> =
    replace("\r\n", "\n")
        .split(Regex("\n\\s*\n"))
        .map { block -> block.lines().map(String::trim).filterNot { line -> line.isEmpty() || line.all { it == '-' } }.joinToString(" ") }
        .filter { it.isNotEmpty() }

@Composable
private fun TextBlock(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), content = content)

@Composable
private fun Paragraph(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Av.colors.text, modifier = modifier)

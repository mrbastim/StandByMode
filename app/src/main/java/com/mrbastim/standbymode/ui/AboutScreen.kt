package com.mrbastim.standbymode.ui

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mrbastim.standbymode.BuildConfig
import com.mrbastim.standbymode.R

@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var document by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = document == null, onBack = onBack)
    fun openLink(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.about_link_unavailable, Toast.LENGTH_SHORT).show()
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, R.string.about_link_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsBackButton(onBack)
            Column(
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(painterResource(R.drawable.about_app_icon), contentDescription = null, modifier = Modifier.size(112.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() })
                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AboutHeading(R.string.about_project)
            SettingsCard {
                AboutAction(onClick = { openLink("https://github.com/mrbastim/StandByMode") }) {
                    Text(stringResource(R.string.about_github))
                }
                AboutAction(onClick = { openLink("https://github.com/mrbastim/StandByMode/issues") }) {
                    Text(stringResource(R.string.about_issues))
                }
            }
            AboutHeading(R.string.about_authors_heading)
            SettingsCard {
                Text(
                    stringResource(R.string.about_authors),
                    Modifier.padding(top = 14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AboutAction(onClick = { openLink("https://github.com/emretenoz/StandBy-Android") }) {
                    Text(stringResource(R.string.about_original))
                }
            }
            AboutHeading(R.string.about_licenses)
            SettingsCard {
                AboutAction(onClick = { document = "MIT.txt" }) { Text(stringResource(R.string.about_mit)) }
                AboutAction(onClick = { document = "THIRD_PARTY.txt" }) { Text(stringResource(R.string.about_third_party)) }
            }
        }
    }
    document?.let { filename ->
        val text = remember(filename, context) {
            context.assets.open("licenses/$filename").bufferedReader().use { it.readText() }
        }
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            onDismissRequest = { document = null },
            title = { Text(stringResource(if (filename == "MIT.txt") R.string.about_mit else R.string.about_third_party)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (filename == "THIRD_PARTY.txt") {
                        Text(stringResource(R.string.about_license_scope), Modifier.padding(bottom = 16.dp))
                    }
                    SelectionContainer { Text(text, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = { document = null }) { Text(stringResource(R.string.about_close)) }
            },
        )
    }
}

@Composable
private fun AboutHeading(title: Int) {
    Text(
        stringResource(title),
        modifier = Modifier.padding(start = 16.dp).semantics { heading() },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun AboutAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxWidth()
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        content()
    }
}

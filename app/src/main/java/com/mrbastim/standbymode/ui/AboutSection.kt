package com.mrbastim.standbymode.ui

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
internal fun AboutSection() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var document by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
        Text(stringResource(R.string.about_authors), Modifier.padding(vertical = 8.dp))
        TextButton(onClick = { uriHandler.openUri("https://github.com/mrbastim/StandByMode") }) {
            Text(stringResource(R.string.about_github))
        }
        TextButton(onClick = { uriHandler.openUri("https://github.com/mrbastim/StandByMode/issues") }) {
            Text(stringResource(R.string.about_issues))
        }
        TextButton(onClick = { uriHandler.openUri("https://github.com/emretenoz/StandBy-Android") }) {
            Text(stringResource(R.string.about_original))
        }
        TextButton(onClick = { document = "MIT.txt" }) { Text(stringResource(R.string.about_mit)) }
        TextButton(onClick = { document = "THIRD_PARTY.txt" }) { Text(stringResource(R.string.about_third_party)) }
    }
    document?.let { filename ->
        val text = remember(filename, context) {
            context.assets.open("licenses/$filename").bufferedReader().use { it.readText() }
        }
        AlertDialog(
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

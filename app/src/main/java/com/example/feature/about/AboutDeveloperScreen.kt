package com.example.feature.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ui.components.XtsCard
import com.example.core.ui.components.XtsOutlinedButton
import com.example.core.ui.components.XtsPrimaryButton
import com.example.core.ui.components.XtsSectionHeader
import com.example.core.ui.components.XtsStatusPill
import com.example.core.ui.components.XtsTopBar
import com.example.core.ui.components.rgbAccentBrush
import com.example.ui.theme.XtsCyan
import com.example.ui.theme.XtsGreen
import com.example.ui.theme.XtsMutedText

private const val WHATSAPP_NUMBER = "+91 98005 84605"
private const val WHATSAPP_URL = "https://wa.me/919800584605"
private const val YOUTUBE_URL = "https://www.youtube.com/@XTSFxTatico"

@Composable
fun AboutDeveloperScreen(onBack: () -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_xts_developer_logo) else null
    var dialogTitle by remember { mutableStateOf<String?>(null) }
    var dialogBody by remember { mutableStateOf("") }

    fun openExternalUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { onMessage("No browser available to open link") }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        XtsTopBar(
            title = stringResource(R.string.about_title),
            subtitle = "XTS FxTatico",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                XtsCard(glowAccent = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(2.dp, rgbAccentBrush(), RoundedCornerShape(22.dp))
                        ) {
                            AsyncImage(
                                model = R.drawable.img_xts_developer_logo,
                                contentDescription = stringResource(R.string.developer_name),
                                placeholder = previewLogo,
                                error = previewLogo,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("CAPA AUTOMÁTICO", style = MaterialTheme.typography.headlineMedium)
                        Text("XTS AUTO ENGINE • VERSION 3.0", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        XtsStatusPill("DEVELOPER: XTS FxTatico", XtsCyan)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.about_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = XtsMutedText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(title = "Contact For Help")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("WhatsApp Support: $WHATSAPP_NUMBER", style = MaterialTheme.typography.titleMedium, color = XtsGreen)
                    Spacer(modifier = Modifier.height(10.dp))
                    XtsPrimaryButton(
                        text = stringResource(R.string.about_whatsapp_btn),
                        icon = Icons.Outlined.Chat,
                        onClick = { openExternalUrl(WHATSAPP_URL) },
                        modifier = Modifier.fillMaxWidth().testTag("about_whatsapp_button")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    XtsOutlinedButton(
                        text = stringResource(R.string.about_copy_phone),
                        icon = Icons.Outlined.ContentCopy,
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("WhatsApp Support", WHATSAPP_NUMBER))
                            onMessage(context.getString(R.string.copied))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("about_copy_phone_button")
                    )
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(title = "Official YouTube Channel")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Channel: XTS FxTatico (@XTSFxTatico)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    XtsPrimaryButton(
                        text = stringResource(R.string.about_youtube_btn),
                        icon = Icons.Outlined.PlayCircle,
                        onClick = { openExternalUrl(YOUTUBE_URL) },
                        modifier = Modifier.fillMaxWidth().testTag("about_youtube_button")
                    )
                }
            }

            item {
                XtsCard {
                    XtsSectionHeader(title = "Transparency & Legal")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XtsOutlinedButton(
                            text = stringResource(R.string.about_privacy_policy),
                            icon = Icons.Outlined.Policy,
                            onClick = {
                                dialogTitle = "Privacy Policy"
                                dialogBody = "Capa Automático V3.0 operates strictly local-first. All settings, scripts, cleanup logs, and automation profiles stay on your device. No analytics, tracking SDKs, personal file uploads, or hidden background modifications are performed. External links (WhatsApp, YouTube) only open when you tap them."
                            },
                            modifier = Modifier.weight(1f)
                        )
                        XtsOutlinedButton(
                            text = "Licenses",
                            onClick = {
                                dialogTitle = "Open Source Licenses"
                                dialogBody = "• AndroidX / Jetpack Compose / Material 3 — Apache 2.0\n• Shizuku API (dev.rikka.shizuku) — Apache 2.0\n• Kotlin Coroutines — Apache 2.0\n• Room & DataStore — Apache 2.0\n• Coil Image Loader — Apache 2.0\n• Rajdhani, Inter, JetBrains Mono Fonts — SIL Open Font License"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${stringResource(R.string.about_credits)}: XTS FxTatico • ${stringResource(R.string.slogan)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = XtsMutedText
                    )
                }
            }
        }
    }

    dialogTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { dialogTitle = null },
            title = { Text(title) },
            text = { Text(dialogBody, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                TextButton(onClick = { dialogTitle = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}

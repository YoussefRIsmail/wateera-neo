package com.wateera.app.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.notifications.AdminBroadcastManager
import com.wateera.app.core.notifications.BroadcastAnnouncement
import kotlinx.coroutines.launch

@Composable
fun AdminBroadcastScreen(onBack: () -> Unit) {
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var actionUrl by remember { mutableStateOf("") }
    var targetAudience by remember { mutableStateOf(AdminBroadcastManager.AUDIENCE_ALL) }
    var targetEmail by remember { mutableStateOf("") }
    var githubPat by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var publishing by remember { mutableStateOf(false) }

    val previewSentMsg = stringResource(R.string.admin_preview_sent)
    val copiedMsg = stringResource(R.string.admin_json_copied)
    val publishedMsg = stringResource(R.string.admin_publish_success)
    val publishFailedMsg = stringResource(R.string.admin_publish_failed)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(colors.canvasBg),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { WateeraDetailTopBar(stringResource(R.string.admin_broadcast_title), onBack, showActions = false) }

            item {
                WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WateeraPillBadge(stringResource(R.string.admin_badge_verified), colors.primaryEmerald, colors.onPrimaryEmerald)
                        Text(stringResource(R.string.admin_broadcast_intro), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }

            item {
                WateeraOutlinedCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.admin_field_title)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.admin_field_body)) },
                            minLines = 4,
                            shape = RoundedCornerShape(14.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val audiences = listOf(
                                AdminBroadcastManager.AUDIENCE_ALL to R.string.admin_aud_all,
                                AdminBroadcastManager.AUDIENCE_GMAIL to R.string.admin_aud_gmail,
                                AdminBroadcastManager.AUDIENCE_OFFLINE_GUEST to R.string.admin_aud_guest,
                                AdminBroadcastManager.AUDIENCE_SPECIFIC_EMAIL to R.string.admin_aud_specific
                            )
                            items(audiences.size) { idx ->
                                val (code, resId) = audiences[idx]
                                FilterChip(
                                    selected = targetAudience == code,
                                    onClick = { targetAudience = code },
                                    label = { Text(stringResource(resId), style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                                )
                            }
                        }

                        if (targetAudience == AdminBroadcastManager.AUDIENCE_SPECIFIC_EMAIL) {
                            OutlinedTextField(
                                value = targetEmail,
                                onValueChange = { targetEmail = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.admin_field_recipient_email)) },
                                placeholder = { Text("user@gmail.com") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }

                        OutlinedTextField(
                            value = actionUrl,
                            onValueChange = { actionUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.admin_field_url)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = githubPat,
                            onValueChange = { githubPat = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.admin_field_pat)) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WateeraPillButton(
                                text = stringResource(R.string.admin_btn_preview),
                                onClick = {
                                    if (title.isNotBlank() && body.isNotBlank()) {
                                        AdminBroadcastManager.showRichNotification(
                                            context,
                                            BroadcastAnnouncement(
                                                id = "preview-${System.currentTimeMillis()}",
                                                title = title.trim(),
                                                body = body.trim(),
                                                targetAudience = targetAudience,
                                                targetEmail = targetEmail.trim(),
                                                actionUrl = actionUrl.trim()
                                            )
                                        )
                                        Toast.makeText(context, previewSentMsg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                filled = false
                            )
                            WateeraPillButton(
                                text = stringResource(R.string.admin_btn_publish),
                                onClick = {
                                    if (publishing || title.isBlank() || body.isBlank()) return@WateeraPillButton
                                    val announcement = BroadcastAnnouncement(
                                        id = "bcast-${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        body = body.trim(),
                                        targetAudience = targetAudience,
                                        targetEmail = targetEmail.trim(),
                                        actionUrl = actionUrl.trim()
                                    )
                                    if (githubPat.isNotBlank()) {
                                        publishing = true
                                        scope.launch {
                                            val res = AdminBroadcastManager.publishAnnouncementToGitHub(githubPat, announcement)
                                            publishing = false
                                            statusMessage = res.fold(
                                                onSuccess = { publishedMsg },
                                                onFailure = { it.message ?: publishFailedMsg }
                                            )
                                        }
                                    } else {
                                        val payload = AdminBroadcastManager.encodePayload(announcement)
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("announcements.json", payload))
                                        Toast.makeText(context, copiedMsg, Toast.LENGTH_LONG).show()
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AdminBroadcastManager.GITHUB_EDIT_URL)))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                filled = true
                            )
                        }

                        statusMessage?.let { msg ->
                            WateeraPillBadge(msg, colors.secondaryLilac, colors.onSecondaryLilac)
                        }
                    }
                }
            }
        }

        WateeraProcessingOverlay(visible = publishing, message = stringResource(R.string.processing_publishing))
    }
}

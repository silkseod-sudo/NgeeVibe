package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.WebPageStatus
import com.example.ui.theme.NgeeBg
import com.example.ui.theme.NgeeBorder
import com.example.ui.theme.NgeeDanger
import com.example.ui.theme.NgeeDangerContainer
import com.example.ui.theme.NgeeIndigo
import com.example.ui.theme.NgeeMuted
import com.example.ui.theme.NgeePink
import com.example.ui.theme.NgeeSurface
import com.example.ui.theme.NgeeText

@Composable
fun ErrorStateScreen(
    status: WebPageStatus,
    onRetry: () -> Unit,
    onGoHome: () -> Unit,
    onOpenInBrowser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOffline = status is WebPageStatus.Offline
    val errorState = status as? WebPageStatus.Error
    val isSsl = errorState?.isSslError == true
    val isNotFound = errorState?.isNotFound == true

    val icon = when {
        isOffline -> Icons.Rounded.WifiOff
        isSsl -> Icons.Rounded.GppBad
        isNotFound -> Icons.Rounded.SearchOff
        else -> Icons.Rounded.CloudOff
    }
    val titleRes = when {
        isOffline -> R.string.error_offline_title
        isSsl -> R.string.error_ssl_title
        isNotFound -> R.string.error_not_found_title
        else -> R.string.error_load_title
    }
    val messageRes = when {
        isOffline -> R.string.error_offline_message
        isSsl -> R.string.error_ssl_message
        isNotFound -> R.string.error_not_found_message
        else -> R.string.error_load_message
    }
    val iconTint = if (isSsl) NgeeDanger else NgeeIndigo
    val iconBg = if (isSsl) NgeeDangerContainer else NgeeIndigo.copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NgeeBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(NgeeSurface)
                .border(1.dp, NgeeBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(titleRes),
                    tint = iconTint,
                    modifier = Modifier.size(36.dp),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineSmall,
                color = NgeeText,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = NgeeMuted,
                textAlign = TextAlign.Center,
            )

            if (errorState != null && errorState.codeLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, NgeeBorder, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.error_code_label, errorState.codeLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSsl) NgeeDanger else NgeeMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Primary action: Retry
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("error_retry_button")
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(listOf(NgeeIndigo, NgeePink)),
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_retry),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onGoHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("error_home_button"),
                border = androidx.compose.foundation.BorderStroke(1.dp, SolidColor(NgeeBorder)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NgeeText),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_home),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (!isSsl) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onOpenInBrowser,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("error_open_browser_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInBrowser,
                            contentDescription = null,
                            tint = NgeeMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_open_browser),
                            style = MaterialTheme.typography.bodySmall,
                            color = NgeeMuted,
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.NgeeBg
import com.example.ui.theme.NgeeBorder
import com.example.ui.theme.NgeeIndigo
import com.example.ui.theme.NgeeLime
import com.example.ui.theme.NgeeMuted
import com.example.ui.theme.NgeePink
import com.example.ui.theme.NgeeText

@Composable
fun SplashScreen(
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "splash_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_dot",
    )
    val shimmerOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loading_bar",
    )
    val logoDesc = stringResource(R.string.logo_content_desc)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NgeeBg),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_backdrop_1797688023301),
            contentDescription = stringResource(R.string.splash_bg_content_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.92f),
        )

        // Centered brand emblem + wordmark
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Exact vector match to ngeevibe.web.id rising pulse emblem
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = NgeeIndigo,
                        spotColor = NgeePink,
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(NgeeIndigo, NgeePink),
                        ),
                    )
                    .semantics { contentDescription = logoDesc },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(54.dp)) {
                    val scaleX = size.width / 28f
                    val scaleY = size.height / 28f
                    val path = Path().apply {
                        moveTo(6.5f * scaleX, 19.5f * scaleY)
                        lineTo(11.5f * scaleX, 9.5f * scaleY)
                        lineTo(16.5f * scaleX, 15.0f * scaleY)
                        lineTo(21.5f * scaleX, 7.5f * scaleY)
                    }
                    drawPath(
                        path = path,
                        color = Color.White,
                        style = Stroke(
                            width = 3.2f * scaleX,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.6f * scaleX,
                        center = Offset(21.5f * scaleX, 7.5f * scaleY),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = NgeeText)) {
                        append("NGEE")
                    }
                    withStyle(SpanStyle(color = NgeePink)) {
                        append(".vibe")
                    }
                },
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                ),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle pill badge mirroring landing hero
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, NgeeBorder, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(NgeeLime),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = NgeeText.copy(alpha = 0.9f),
                )
            }

            Spacer(modifier = Modifier.height(34.dp))

            // Sleek gradient loading bar
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val barWidth = size.width * 0.42f
                    val travel = size.width + barWidth
                    val startX = shimmerOffset * travel - barWidth
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(NgeeIndigo, NgeePink, NgeeLime),
                            startX = startX,
                            endX = startX + barWidth,
                        ),
                        topLeft = Offset(startX.coerceAtLeast(0f), 0f),
                        size = androidx.compose.ui.geometry.Size(
                            width = ((startX + barWidth).coerceAtMost(size.width) - startX.coerceAtLeast(0f))
                                .coerceAtLeast(0f),
                            height = size.height,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.splash_loading),
                style = MaterialTheme.typography.bodySmall,
                color = NgeeMuted,
            )
        }

        // Bottom developer attribution
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_developer),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = NgeeMuted.copy(alpha = 0.78f),
            )
        }
    }
}

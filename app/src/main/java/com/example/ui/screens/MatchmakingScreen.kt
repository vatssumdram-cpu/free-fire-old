package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameMode
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan
import com.example.viewmodel.MatchmakingState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MatchmakingScreen(
    mode: GameMode,
    state: MatchmakingState,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)

    val sweep by rememberInfiniteTransition(label = "radar").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_island_map),
            contentDescription = stringResource(R.string.cd_island_map),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.24f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "DEPLOYMENT BRIEFING",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZoneCyan
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.matchmaking_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${mode.label} · VERDANT REACH ISLAND",
                    style = MaterialTheme.typography.labelMedium,
                    color = FlareOrange
                )
            }

            // Animated Tactical Radar
            Box(
                modifier = Modifier.size(230.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f - 6f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(color = ZoneCyan.copy(alpha = 0.08f), radius = r, center = center)
                    drawCircle(color = ZoneCyan.copy(alpha = 0.45f), radius = r, center = center, style = Stroke(width = 3f))
                    drawCircle(color = ZoneCyan.copy(alpha = 0.25f), radius = r * 0.66f, center = center, style = Stroke(width = 1.5f))
                    drawCircle(color = ZoneCyan.copy(alpha = 0.25f), radius = r * 0.33f, center = center, style = Stroke(width = 1.5f))
                    drawLine(ZoneCyan.copy(alpha = 0.2f), Offset(center.x - r, center.y), Offset(center.x + r, center.y), 1f)
                    drawLine(ZoneCyan.copy(alpha = 0.2f), Offset(center.x, center.y - r), Offset(center.x, center.y + r), 1f)

                    val rad = Math.toRadians(sweep.toDouble())
                    drawLine(
                        color = FlareOrange,
                        start = center,
                        end = Offset(center.x + (cos(rad) * r).toFloat(), center.y + (sin(rad) * r).toFloat()),
                        strokeWidth = 4f
                    )
                    // Blip dots representing matched operators
                    drawCircle(SignalEmerald, radius = 6f, center = Offset(center.x - r * 0.35f, center.y - r * 0.25f))
                    drawCircle(FlareOrange, radius = 5f, center = Offset(center.x + r * 0.42f, center.y + r * 0.18f))
                    drawCircle(ZoneCyan, radius = 5f, center = Offset(center.x - r * 0.12f, center.y + r * 0.52f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.foundPlayers}/${state.totalPlayers}",
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "OPERATORS READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalEmerald
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateContainer.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("DROPPING IN", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("${state.secondsRemaining}s", style = MaterialTheme.typography.labelMedium, color = FlareOrange, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { state.foundPlayers.toFloat() / state.totalPlayers.toFloat() },
                            color = FlareOrange,
                            trackColor = ObsidianVoid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("REGION: ${state.region}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("PING: ${state.pingMs} ms", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("matchmaking_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.matchmaking_cancel).uppercase(),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

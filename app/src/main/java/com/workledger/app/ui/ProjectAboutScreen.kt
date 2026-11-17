package com.workledger.app.ui

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.workledger.app.R
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalLedgerDarkTheme
import com.workledger.app.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Release metadata for the project page. The repository URL is a placeholder
 * until the public source repository is published; replacing this constant is
 * the only change needed to light up the address row.
 */
object ProjectAbout {
    const val REPOSITORY_URL = "https://github.com/Tuanzi010/Work-ledger"
    const val LICENSE_NAME = "MIT"
}
@Composable
fun ProjectAboutScreen(
    onBack: () -> Unit,
    onOpenSourceLicenses: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val darkTheme = LocalLedgerDarkTheme.current
    val reduceMotion = LocalReduceMotion.current
    val scrollState = rememberScrollState()
    var showLicenseDialog by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("project_about_screen"),
    ) {
        val contentHeight = (maxHeight - 56.dp).coerceAtLeast(0.dp)
        val heroShift = (maxHeight * 0.058f).coerceIn(36.dp, 60.dp)
        val linkSectionGap = if (contentHeight < 720.dp) 84.dp else 126.dp
        ProjectAtmosphere(
            darkTheme = darkTheme,
            reduceMotion = reduceMotion,
            scrollState = scrollState,
            heroShift = heroShift,
            modifier = Modifier
                .fillMaxSize(),
        )
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "返回",
                            onClick = onBack,
                        )
                        .semantics { contentDescription = "返回" }
                        .testTag("project_about_back"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                ElevatedBackground.copy(
                                    alpha = if (darkTheme) 0.78f else 0.62f,
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "‹",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IosBlue,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                Spacer(Modifier.height(18.dp + heroShift))
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .shadow(14.dp, RoundedCornerShape(40.dp))
                        .testTag("project_app_icon"),
                ) {
                    LedgerAppIcon(
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 40.dp,
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "记一笔",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.sp,
                    ),
                    color = if (darkTheme) {
                        Color(0xFFE6E0FA)
                    } else {
                        Color(0xFF5A4A86)
                    },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = BuildIdentity.versionLabel,
                    modifier = Modifier.testTag("project_build_identity"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(linkSectionGap))

                ProjectLinkCard(
                    title = "项目地址",
                    trailing = "GitHub",
                    testTag = "project_repository_row",
                    onClick = {
                        runCatching {
                            uriHandler.openUri(ProjectAbout.REPOSITORY_URL)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                "无法打开项目地址",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = ElevatedBackground.copy(
                        alpha = if (darkTheme) 0.90f else 0.76f,
                    ),
                ) {
                    Column {
                        ProjectLinkRow(
                            title = "开源协议",
                            trailing = ProjectAbout.LICENSE_NAME,
                            testTag = "project_license_row",
                            onClick = { showLicenseDialog = true },
                        )
                        ProjectDivider()
                        ProjectLinkRow(
                            title = "第三方开源库",
                            subtitle = "依赖、用途、协议及项目地址",
                            trailing = null,
                            testTag = "project_open_source_row",
                            onClick = onOpenSourceLicenses,
                        )
                    }
                }
                Spacer(Modifier.height(36.dp))
                Text(
                    text = "本地优先 · 无账号 · 数据自持",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosTertiaryLabel.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(28.dp))
            }
            }
        }
    }

    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            modifier = Modifier.testTag("project_license_dialog"),
            title = {
                Text(
                    text = ProjectAbout.LICENSE_NAME,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Text(
                    text = "本项目源码采用 MIT License",
                    modifier = Modifier.fillMaxWidth(),
                    color = IosSecondaryLabel,
                    textAlign = TextAlign.Center,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showLicenseDialog = false },
                    modifier = Modifier.testTag("project_license_confirm"),
                ) {
                    Text("知道了", color = IosBlue)
                }
            },
        )
    }
}

@Composable
fun LedgerAppIcon(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.app_icon_art),
            contentDescription = "记一笔",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun ProjectAtmosphere(
    darkTheme: Boolean,
    reduceMotion: Boolean,
    scrollState: ScrollState,
    heroShift: Dp,
    modifier: Modifier = Modifier,
) {
    val colorFlow = rememberInfiniteTransition(label = "project-color-flow")
    val animatedPhase by colorFlow.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "project-color-phase",
    )
    val flowPhase = if (reduceMotion || scrollState.isScrollInProgress) {
        0.18f
    } else {
        animatedPhase
    }

    Box(
        modifier = modifier.drawBehind {
            drawRect(
                Brush.verticalGradient(
                    colors = if (darkTheme) {
                        listOf(
                            Color(0xFF111318),
                            Color(0xFF161A21),
                            Color(0xFF1B171D),
                        )
                    } else {
                        listOf(
                            Color(0xFFFFFDFF),
                            Color(0xFFF7FAFF),
                            Color(0xFFFFF7FB),
                        )
                    },
                ),
            )
            val angle = flowPhase * 2f * PI.toFloat()
            fun blob(
                color: Color,
                x: Float,
                y: Float,
                radius: Float,
            ) {
                val center = Offset(size.width * x, size.height * y)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = 0.58f),
                            color.copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.width * radius,
                    ),
                    radius = size.width * radius,
                    center = center,
                )
            }
            blob(
                color = if (darkTheme) {
                    Color(0xFF295D91)
                } else {
                    Color(0xFF8CC5FF)
                },
                x = 0.26f + 0.18f * cos(angle),
                y = 0.24f + 0.10f * sin(angle),
                radius = 0.78f,
            )
            blob(
                color = if (darkTheme) {
                    Color(0xFF524D88)
                } else {
                    Color(0xFFC9B8FF)
                },
                x = 0.76f - 0.16f * cos(angle + 2.1f),
                y = 0.54f + 0.12f * sin(angle + 2.1f),
                radius = 0.72f,
            )
            blob(
                color = if (darkTheme) {
                    Color(0xFF7B3F59)
                } else {
                    Color(0xFFFFB8D2)
                },
                x = 0.42f + 0.22f * sin(angle + 4.2f),
                y = 0.88f - 0.08f * cos(angle + 4.2f),
                radius = 0.82f,
            )
            drawRect(
                if (darkTheme) {
                    Color(0xFF0B0D11).copy(alpha = 0.12f)
                } else {
                    Color.White.copy(alpha = 0.20f)
                },
            )
        },
    ) {
        FlowingGithubBackdrop(
            phase = flowPhase,
            dark = darkTheme,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 8.dp + heroShift)
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .aspectRatio(1f)
                .alpha(0.48f)
                .testTag("project_github_backdrop"),
        )
    }
}

@Composable
private fun FlowingGithubBackdrop(
    phase: Float,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
) {
    val painter = painterResource(R.drawable.ic_github)
    Canvas(modifier = modifier) {
        val angle = phase * 2f * PI.toFloat()
        val start = Offset(
            x = size.width * (0.12f + 0.10f * cos(angle)),
            y = size.height * (0.18f + 0.08f * sin(angle * 0.8f)),
        )
        val end = Offset(
            x = size.width * (0.88f - 0.10f * cos(angle + 1.6f)),
            y = size.height * (0.84f + 0.08f * sin(angle + 2.3f)),
        )
        drawIntoCanvas { canvas ->
            canvas.saveLayer(
                Rect(0f, 0f, size.width, size.height),
                Paint(),
            )
            with(painter) {
                draw(size)
            }
            drawRect(
                brush = Brush.linearGradient(
                    colors = if (dark) {
                        listOf(
                            Color(0xFF4C86C9),
                            Color(0xFF7B6DB2),
                            Color(0xFFB9668B),
                        )
                    } else {
                        listOf(
                            Color(0xFF79AEFF),
                            Color(0xFFB4A0FF),
                            Color(0xFFFFA8CC),
                        )
                    },
                    start = start,
                    end = end,
                ),
                blendMode = BlendMode.SrcIn,
            )
            canvas.restore()
        }
    }
}

@Composable
private fun ProjectLinkCard(
    title: String,
    trailing: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val darkTheme = LocalLedgerDarkTheme.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ElevatedBackground.copy(
            alpha = if (darkTheme) 0.90f else 0.76f,
        ),
    ) {
        ProjectLinkRow(
            title = title,
            trailing = trailing,
            testTag = testTag,
            onClick = onClick,
        )
    }
}

@Composable
private fun ProjectLinkRow(
    title: String,
    trailing: String?,
    testTag: String,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(
                role = Role.Button,
                onClickLabel = title,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosLabel,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyMedium,
                color = IosSecondaryLabel,
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun ProjectDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp)
            .height(0.5.dp)
            .background(IosSeparator.copy(alpha = 0.72f)),
    )
}

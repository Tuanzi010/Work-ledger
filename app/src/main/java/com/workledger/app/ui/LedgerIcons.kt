package com.workledger.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * v1.2.9 统一 1.8dp 线性矢量图标，替代全站原有单字色块占位。
 * 零外部依赖、离线可构建、亮暗模式下任意 DPI 保持锐利。
 */
@Composable
fun LedgerIconTile(
    symbol: String,
    background: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    tileSize: Dp = 36.dp,
    cornerRadius: Dp = 11.dp,
    iconSize: Dp = 19.dp,
) {
    Box(
        modifier = modifier
            .size(tileSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        LedgerSymbolGlyph(
            symbol = symbol,
            tint = tint,
            size = iconSize,
        )
    }
}

@Composable
fun LedgerSymbolGlyph(
    symbol: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    if (symbol in KNOWN_VECTOR_SYMBOLS) {
        Canvas(modifier = modifier.size(size)) {
            drawSymbolGlyph(symbol = symbol, color = tint)
        }
    } else {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
            color = tint,
            maxLines = 1,
        )
    }
}

private val KNOWN_VECTOR_SYMBOLS = setOf(
    "¥", "奖", "加", "时", "班", "轮", "历", "设", "工", "搜",
    "动", "明", "色", "帧", "验", "铃", "锁", "检", "备", "表",
    "↑", "↓", "导", "复", "夹", "录", "码", "密", "图", "指",
    "隐", "i", "©", "玻", "M", "PIN", "启", "理", "项",
    "sun", "moon", "coffee", "leave", "plus", "pen", "chevL", "chevR", "chevD", "swap", "alert",
    "close", "note", "receipt",
)

internal fun DrawScope.drawSymbolGlyph(symbol: String, color: Color) {
    val w = size.width
    val h = size.height
    val s = (w / 20f) * 1.65.dp.toPx() / (w / 20f).coerceAtLeast(1f)
    val stroke = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thinStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun p(x: Float, y: Float) = Offset(w * x, h * y)

    when (symbol) {
        // 收入设置：¥ 线条币符
        "¥" -> {
            drawLine(color, p(0.26f, 0.16f), p(0.50f, 0.49f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.74f, 0.16f), p(0.50f, 0.49f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.50f, 0.49f), p(0.50f, 0.86f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.28f, 0.54f), p(0.72f, 0.54f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.28f, 0.72f), p(0.72f, 0.72f), stroke.width, StrokeCap.Round)
        }

        // 一次性收入：礼盒
        "奖" -> {
            drawRoundRect(
                color = color,
                topLeft = p(0.14f, 0.36f),
                size = Size(w * 0.72f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.08f),
                style = stroke,
            )
            drawRoundRect(
                color = color,
                topLeft = p(0.20f, 0.54f),
                size = Size(w * 0.60f, h * 0.32f),
                cornerRadius = CornerRadius(w * 0.08f),
                style = stroke,
            )
            drawLine(color, p(0.50f, 0.36f), p(0.50f, 0.86f), stroke.width, StrokeCap.Round)
            drawCircle(color, w * 0.10f, p(0.38f, 0.25f), style = thinStroke)
            drawCircle(color, w * 0.10f, p(0.62f, 0.25f), style = thinStroke)
        }

        // 加班：闪电/效率
        "加" -> {
            val path = Path().apply {
                moveTo(w * 0.56f, h * 0.12f)
                lineTo(w * 0.22f, h * 0.54f)
                lineTo(w * 0.49f, h * 0.54f)
                lineTo(w * 0.44f, h * 0.88f)
                lineTo(w * 0.78f, h * 0.46f)
                lineTo(w * 0.51f, h * 0.46f)
                close()
            }
            drawPath(path, color, style = stroke)
        }

        // 工时与班次：时钟
        "时" -> {
            drawCircle(color, w * 0.38f, p(0.50f, 0.50f), style = stroke)
            drawLine(color, p(0.50f, 0.28f), p(0.50f, 0.52f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.50f, 0.52f), p(0.66f, 0.62f), stroke.width, StrokeCap.Round)
        }

        // 班次模板 / 项：堆叠图层
        "班", "项" -> {
            val top = Path().apply {
                moveTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.84f, h * 0.34f)
                lineTo(w * 0.50f, h * 0.52f)
                lineTo(w * 0.16f, h * 0.34f)
                close()
            }
            drawPath(top, color, style = stroke)
            val mid = Path().apply {
                moveTo(w * 0.18f, h * 0.54f)
                lineTo(w * 0.50f, h * 0.70f)
                lineTo(w * 0.82f, h * 0.54f)
            }
            drawPath(mid, color, style = stroke)
            val bot = Path().apply {
                moveTo(w * 0.18f, h * 0.70f)
                lineTo(w * 0.50f, h * 0.86f)
                lineTo(w * 0.82f, h * 0.70f)
            }
            drawPath(bot, color, style = stroke)
        }

        // 轮班周期 / 复：循环箭头
        "轮", "复" -> {
            val topArc = Path().apply {
                moveTo(w * 0.20f, h * 0.46f)
                lineTo(w * 0.20f, h * 0.34f)
                quadraticTo(w * 0.20f, h * 0.24f, w * 0.32f, h * 0.24f)
                lineTo(w * 0.78f, h * 0.24f)
            }
            drawPath(topArc, color, style = stroke)
            drawLine(color, p(0.66f, 0.14f), p(0.80f, 0.24f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.66f, 0.34f), p(0.80f, 0.24f), stroke.width, StrokeCap.Round)

            val botArc = Path().apply {
                moveTo(w * 0.80f, h * 0.54f)
                lineTo(w * 0.80f, h * 0.66f)
                quadraticTo(w * 0.80f, h * 0.76f, w * 0.68f, h * 0.76f)
                lineTo(w * 0.22f, h * 0.76f)
            }
            drawPath(botArc, color, style = stroke)
            drawLine(color, p(0.34f, 0.66f), p(0.20f, 0.76f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.34f, 0.86f), p(0.20f, 0.76f), stroke.width, StrokeCap.Round)
        }

        // 节假日：日历
        "历" -> {
            drawRoundRect(
                color = color,
                topLeft = p(0.16f, 0.22f),
                size = Size(w * 0.68f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.14f),
                style = stroke,
            )
            drawLine(color, p(0.34f, 0.13f), p(0.34f, 0.28f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.66f, 0.13f), p(0.66f, 0.28f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.16f, 0.42f), p(0.84f, 0.42f), thinStroke.width, StrokeCap.Round)
            drawCircle(color, w * 0.045f, p(0.36f, 0.58f))
            drawCircle(color, w * 0.045f, p(0.50f, 0.58f))
            drawCircle(color, w * 0.045f, p(0.64f, 0.58f))
            drawCircle(color, w * 0.045f, p(0.36f, 0.72f))
            drawCircle(color, w * 0.045f, p(0.50f, 0.72f))
        }

        // 设置与实验 / 理：滑块调节
        "设", "理" -> {
            drawLine(color, p(0.16f, 0.28f), p(0.84f, 0.28f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.16f, 0.52f), p(0.84f, 0.52f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.16f, 0.76f), p(0.84f, 0.76f), stroke.width, StrokeCap.Round)
            drawCircle(color, w * 0.09f, p(0.36f, 0.28f))
            drawCircle(color, w * 0.09f, p(0.66f, 0.52f))
            drawCircle(color, w * 0.09f, p(0.42f, 0.76f))
        }

        // 工作档案：公文包
        "工" -> {
            drawRoundRect(
                color = color,
                topLeft = p(0.14f, 0.30f),
                size = Size(w * 0.72f, h * 0.54f),
                cornerRadius = CornerRadius(w * 0.12f),
                style = stroke,
            )
            val handle = Path().apply {
                moveTo(w * 0.36f, h * 0.30f)
                lineTo(w * 0.36f, h * 0.22f)
                quadraticTo(w * 0.36f, h * 0.16f, w * 0.43f, h * 0.16f)
                lineTo(w * 0.57f, h * 0.16f)
                quadraticTo(w * 0.64f, h * 0.16f, w * 0.64f, h * 0.22f)
                lineTo(w * 0.64f, h * 0.30f)
            }
            drawPath(handle, color, style = stroke)
            drawLine(color, p(0.14f, 0.54f), p(0.86f, 0.54f), thinStroke.width, StrokeCap.Round)
        }

        // 全库搜索：放大镜
        "搜" -> {
            drawCircle(color, w * 0.27f, p(0.45f, 0.45f), style = stroke)
            drawLine(color, p(0.65f, 0.65f), p(0.84f, 0.84f), stroke.width, StrokeCap.Round)
        }

        // 减少动态效果 / 启：缓动波纹
        "动", "启" -> {
            drawCircle(color, w * 0.18f, p(0.58f, 0.50f), style = stroke)
            drawLine(color, p(0.14f, 0.36f), p(0.30f, 0.36f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.10f, 0.50f), p(0.28f, 0.50f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.16f, 0.64f), p(0.30f, 0.64f), stroke.width, StrokeCap.Round)
        }

        // 显示模式 / sun：太阳
        "明", "sun" -> {
            drawCircle(color, w * 0.18f, p(0.50f, 0.50f), style = stroke)
            for (i in 0 until 8) {
                val angle = i * PI / 4.0
                val inner = w * 0.30f
                val outer = w * 0.40f
                drawLine(
                    color = color,
                    start = Offset(w * 0.5f + (cos(angle) * inner).toFloat(), h * 0.5f + (sin(angle) * inner).toFloat()),
                    end = Offset(w * 0.5f + (cos(angle) * outer).toFloat(), h * 0.5f + (sin(angle) * outer).toFloat()),
                    strokeWidth = thinStroke.width,
                    cap = StrokeCap.Round,
                )
            }
        }

        // 夜班：新月
        "moon" -> {
            val moon = Path().apply {
                moveTo(w * 0.66f, h * 0.18f)
                cubicTo(w * 0.32f, h * 0.18f, w * 0.16f, h * 0.44f, w * 0.24f, h * 0.68f)
                cubicTo(w * 0.34f, h * 0.88f, w * 0.66f, h * 0.88f, w * 0.80f, h * 0.68f)
                cubicTo(w * 0.58f, h * 0.72f, w * 0.44f, h * 0.56f, w * 0.48f, h * 0.36f)
                cubicTo(w * 0.50f, h * 0.28f, w * 0.58f, h * 0.21f, w * 0.66f, h * 0.18f)
                close()
            }
            drawPath(moon, color, style = stroke)
        }

        // 莫奈动态取色 / 玻：水滴/调色
        "色", "玻" -> {
            val drop = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                cubicTo(w * 0.24f, h * 0.46f, w * 0.20f, h * 0.64f, w * 0.32f, h * 0.78f)
                cubicTo(w * 0.42f, h * 0.88f, w * 0.58f, h * 0.88f, w * 0.68f, h * 0.78f)
                cubicTo(w * 0.80f, h * 0.64f, w * 0.76f, h * 0.46f, w * 0.50f, h * 0.14f)
                close()
            }
            drawPath(drop, color, style = stroke)
        }

        // 高刷新率：仪表盘
        "帧" -> {
            drawArc(
                color = color,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = p(0.14f, 0.18f),
                size = Size(w * 0.72f, h * 0.72f),
                style = stroke,
            )
            drawLine(color, p(0.50f, 0.56f), p(0.68f, 0.36f), stroke.width, StrokeCap.Round)
            drawCircle(color, w * 0.055f, p(0.50f, 0.56f))
        }

        // 实验功能 / M：烧瓶/星芒
        "验", "M" -> {
            val flask = Path().apply {
                moveTo(w * 0.38f, h * 0.16f)
                lineTo(w * 0.62f, h * 0.16f)
                moveTo(w * 0.43f, h * 0.16f)
                lineTo(w * 0.43f, h * 0.42f)
                lineTo(w * 0.20f, h * 0.78f)
                quadraticTo(w * 0.16f, h * 0.86f, w * 0.26f, h * 0.86f)
                lineTo(w * 0.74f, h * 0.86f)
                quadraticTo(w * 0.84f, h * 0.86f, w * 0.80f, h * 0.78f)
                lineTo(w * 0.57f, h * 0.42f)
                lineTo(w * 0.57f, h * 0.16f)
            }
            drawPath(flask, color, style = stroke)
            drawLine(color, p(0.30f, 0.64f), p(0.70f, 0.64f), thinStroke.width, StrokeCap.Round)
        }

        // 提醒：铃铛
        "铃" -> {
            val bell = Path().apply {
                moveTo(w * 0.26f, h * 0.66f)
                lineTo(w * 0.26f, h * 0.46f)
                cubicTo(w * 0.26f, h * 0.24f, w * 0.38f, h * 0.16f, w * 0.50f, h * 0.16f)
                cubicTo(w * 0.62f, h * 0.16f, w * 0.74f, h * 0.24f, w * 0.74f, h * 0.46f)
                lineTo(w * 0.74f, h * 0.66f)
                lineTo(w * 0.84f, h * 0.74f)
                lineTo(w * 0.16f, h * 0.74f)
                close()
            }
            drawPath(bell, color, style = stroke)
            drawArc(
                color = color,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = p(0.40f, 0.74f),
                size = Size(w * 0.20f, h * 0.14f),
                style = stroke,
            )
        }

        // 应用锁 / 密 / PIN：挂锁
        "锁", "密", "PIN" -> {
            drawRoundRect(
                color = color,
                topLeft = p(0.20f, 0.46f),
                size = Size(w * 0.60f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = stroke,
            )
            val shackle = Path().apply {
                moveTo(w * 0.34f, h * 0.46f)
                lineTo(w * 0.34f, h * 0.32f)
                cubicTo(w * 0.34f, h * 0.16f, w * 0.66f, h * 0.16f, w * 0.66f, h * 0.32f)
                lineTo(w * 0.66f, h * 0.46f)
            }
            drawPath(shackle, color, style = stroke)
            drawCircle(color, w * 0.05f, p(0.50f, 0.66f))
        }

        // 数据体检 / 隐：盾牌对勾
        "检", "隐" -> {
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.12f)
                lineTo(w * 0.82f, h * 0.24f)
                lineTo(w * 0.82f, h * 0.50f)
                cubicTo(w * 0.82f, h * 0.70f, w * 0.66f, h * 0.82f, w * 0.50f, h * 0.88f)
                cubicTo(w * 0.34f, h * 0.82f, w * 0.18f, h * 0.70f, w * 0.18f, h * 0.50f)
                lineTo(w * 0.18f, h * 0.24f)
                close()
            }
            drawPath(shield, color, style = stroke)
            val check = Path().apply {
                moveTo(w * 0.36f, h * 0.50f)
                lineTo(w * 0.47f, h * 0.61f)
                lineTo(w * 0.66f, h * 0.40f)
            }
            drawPath(check, color, style = stroke)
        }

        // 备份 / 归档：归档盒
        "备" -> {
            drawRoundRect(
                color = color,
                topLeft = p(0.14f, 0.18f),
                size = Size(w * 0.72f, h * 0.20f),
                cornerRadius = CornerRadius(w * 0.07f),
                style = stroke,
            )
            drawRoundRect(
                color = color,
                topLeft = p(0.20f, 0.38f),
                size = Size(w * 0.60f, h * 0.46f),
                cornerRadius = CornerRadius(w * 0.08f),
                style = stroke,
            )
            drawLine(color, p(0.40f, 0.56f), p(0.60f, 0.56f), stroke.width, StrokeCap.Round)
        }

        // 文件夹
        "夹" -> {
            val folder = Path().apply {
                moveTo(w * 0.16f, h * 0.26f)
                lineTo(w * 0.42f, h * 0.26f)
                lineTo(w * 0.50f, h * 0.36f)
                lineTo(w * 0.84f, h * 0.36f)
                lineTo(w * 0.84f, h * 0.78f)
                lineTo(w * 0.16f, h * 0.78f)
                close()
            }
            drawPath(folder, color, style = stroke)
        }

        // 报表：柱状图
        "表" -> {
            drawLine(color, p(0.24f, 0.80f), p(0.24f, 0.50f), stroke.width * 1.25f, StrokeCap.Round)
            drawLine(color, p(0.50f, 0.80f), p(0.50f, 0.22f), stroke.width * 1.25f, StrokeCap.Round)
            drawLine(color, p(0.76f, 0.80f), p(0.76f, 0.38f), stroke.width * 1.25f, StrokeCap.Round)
        }

        // 导出 / ↑
        "↑", "导" -> {
            drawLine(color, p(0.50f, 0.66f), p(0.50f, 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.32f, 0.36f), p(0.50f, 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.68f, 0.36f), p(0.50f, 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.22f, 0.82f), p(0.78f, 0.82f), stroke.width, StrokeCap.Round)
        }

        // 导入 / ↓
        "↓" -> {
            drawLine(color, p(0.50f, 0.18f), p(0.50f, 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.32f, 0.48f), p(0.50f, 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.68f, 0.48f), p(0.50f, 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.22f, 0.82f), p(0.78f, 0.82f), stroke.width, StrokeCap.Round)
        }

        // 记录模板：文档
        "录" -> {
            drawRoundRect(
                color = color,
                topLeft = p(0.20f, 0.14f),
                size = Size(w * 0.60f, h * 0.72f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = stroke,
            )
            drawLine(color, p(0.34f, 0.40f), p(0.66f, 0.40f), thinStroke.width, StrokeCap.Round)
            drawLine(color, p(0.34f, 0.56f), p(0.66f, 0.56f), thinStroke.width, StrokeCap.Round)
            drawLine(color, p(0.34f, 0.70f), p(0.54f, 0.70f), thinStroke.width, StrokeCap.Round)
        }

        // 恢复码 / 钥匙
        "码" -> {
            drawCircle(color, w * 0.16f, p(0.34f, 0.50f), style = stroke)
            drawLine(color, p(0.50f, 0.50f), p(0.84f, 0.50f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.72f, 0.50f), p(0.72f, 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.84f, 0.50f), p(0.84f, 0.62f), stroke.width, StrokeCap.Round)
        }

        // 九点图案
        "图" -> {
            val coords = listOf(0.26f, 0.50f, 0.74f)
            coords.forEach { cx ->
                coords.forEach { cy ->
                    drawCircle(color, w * 0.06f, p(cx, cy))
                }
            }
        }

        // 指纹/生物识别
        "指" -> {
            drawArc(color, 195f, 150f, false, p(0.18f, 0.18f), Size(w * 0.64f, h * 0.64f), style = stroke)
            drawArc(color, 210f, 180f, false, p(0.30f, 0.30f), Size(w * 0.40f, h * 0.46f), style = stroke)
            drawLine(color, p(0.50f, 0.46f), p(0.50f, 0.80f), stroke.width, StrokeCap.Round)
        }

        // 关于 / 许可
        "i", "©" -> {
            drawCircle(color, w * 0.36f, p(0.50f, 0.50f), style = stroke)
            drawCircle(color, w * 0.045f, p(0.50f, 0.34f))
            drawLine(color, p(0.50f, 0.48f), p(0.50f, 0.68f), stroke.width, StrokeCap.Round)
        }

        // 休息：咖啡杯
        "coffee" -> {
            drawRoundRect(color, p(0.18f, 0.38f), Size(w * 0.50f, h * 0.42f), CornerRadius(w * 0.10f), style = stroke)
            drawArc(color, -90f, 180f, false, p(0.62f, 0.44f), Size(w * 0.22f, h * 0.26f), style = stroke)
            drawLine(color, p(0.32f, 0.20f), p(0.32f, 0.28f), thinStroke.width, StrokeCap.Round)
            drawLine(color, p(0.50f, 0.20f), p(0.50f, 0.28f), thinStroke.width, StrokeCap.Round)
        }

        // 请假：纸飞机
        "leave" -> {
            val plane = Path().apply {
                moveTo(w * 0.84f, h * 0.18f)
                lineTo(w * 0.16f, h * 0.46f)
                lineTo(w * 0.46f, h * 0.56f)
                lineTo(w * 0.56f, h * 0.84f)
                close()
            }
            drawPath(plane, color, style = stroke)
            drawLine(color, p(0.46f, 0.56f), p(0.84f, 0.18f), thinStroke.width, StrokeCap.Round)
        }

        // 加号
        "plus" -> {
            drawLine(color, p(0.50f, 0.22f), p(0.50f, 0.78f), stroke.width * 1.15f, StrokeCap.Round)
            drawLine(color, p(0.22f, 0.50f), p(0.78f, 0.50f), stroke.width * 1.15f, StrokeCap.Round)
        }

        // 编辑笔
        "pen" -> {
            val pen = Path().apply {
                moveTo(w * 0.66f, h * 0.18f)
                lineTo(w * 0.82f, h * 0.34f)
                lineTo(w * 0.34f, h * 0.82f)
                lineTo(w * 0.18f, h * 0.84f)
                lineTo(w * 0.20f, h * 0.66f)
                close()
            }
            drawPath(pen, color, style = stroke)
        }

        // 切换双向箭头
        "swap" -> {
            drawLine(color, p(0.32f, 0.22f), p(0.32f, 0.78f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.20f, 0.34f), p(0.32f, 0.22f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.44f, 0.34f), p(0.32f, 0.22f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.68f, 0.22f), p(0.68f, 0.78f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.56f, 0.66f), p(0.68f, 0.78f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.80f, 0.66f), p(0.68f, 0.78f), stroke.width, StrokeCap.Round)
        }

        // 箭头
        "chevL" -> {
            drawLine(color, p(0.62f, 0.22f), p(0.34f, 0.50f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.34f, 0.50f), p(0.62f, 0.78f), stroke.width, StrokeCap.Round)
        }
        "chevR" -> {
            drawLine(color, p(0.38f, 0.22f), p(0.66f, 0.50f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.66f, 0.50f), p(0.38f, 0.78f), stroke.width, StrokeCap.Round)
        }
        "chevD" -> {
            drawLine(color, p(0.24f, 0.38f), p(0.50f, 0.64f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.50f, 0.64f), p(0.76f, 0.38f), stroke.width, StrokeCap.Round)
        }

        // 告警提示
        "alert" -> {
            drawCircle(color, w * 0.36f, p(0.50f, 0.50f), style = stroke)
            drawLine(color, p(0.50f, 0.32f), p(0.50f, 0.54f), stroke.width, StrokeCap.Round)
            drawCircle(color, w * 0.045f, p(0.50f, 0.67f))
        }

        // 关闭 ×
        "close" -> {
            drawLine(color, p(0.25f, 0.25f), p(0.75f, 0.75f), stroke.width, StrokeCap.Round)
            drawLine(color, p(0.75f, 0.25f), p(0.25f, 0.75f), stroke.width, StrokeCap.Round)
        }

        // 备注文档
        "note" -> {
            val doc = Path().apply {
                moveTo(w * 0.24f, h * 0.16f)
                lineTo(w * 0.58f, h * 0.16f)
                lineTo(w * 0.76f, h * 0.34f)
                lineTo(w * 0.76f, h * 0.84f)
                lineTo(w * 0.24f, h * 0.84f)
                close()
            }
            drawPath(doc, color, style = stroke)
            drawLine(color, p(0.58f, 0.16f), p(0.58f, 0.34f), thinStroke.width, StrokeCap.Round)
            drawLine(color, p(0.58f, 0.34f), p(0.76f, 0.34f), thinStroke.width, StrokeCap.Round)
            drawLine(color, p(0.35f, 0.54f), p(0.65f, 0.54f), thinStroke.width, StrokeCap.Round)
            drawLine(color, p(0.35f, 0.68f), p(0.54f, 0.68f), thinStroke.width, StrokeCap.Round)
        }

        // 结算凭条/账单
        "receipt" -> {
            val rec = Path().apply {
                moveTo(w * 0.22f, h * 0.15f)
                lineTo(w * 0.78f, h * 0.15f)
                lineTo(w * 0.78f, h * 0.85f)
                lineTo(w * 0.67f, h * 0.78f)
                lineTo(w * 0.56f, h * 0.85f)
                lineTo(w * 0.44f, h * 0.78f)
                lineTo(w * 0.33f, h * 0.85f)
                lineTo(w * 0.22f, h * 0.78f)
                close()
            }
            drawPath(rec, color, style = stroke)
            drawLine(color, p(0.35f, 0.35f), p(0.65f, 0.35f), thinStroke.width, StrokeCap.Round)
            drawLine(color, p(0.35f, 0.50f), p(0.65f, 0.50f), thinStroke.width, StrokeCap.Round)
            drawLine(color, p(0.35f, 0.64f), p(0.50f, 0.64f), thinStroke.width, StrokeCap.Round)
        }
    }
}

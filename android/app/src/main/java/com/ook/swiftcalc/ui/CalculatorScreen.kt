package com.ook.swiftcalc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ook.swiftcalc.NativeCalc
import kotlin.math.abs

private val Ink = Color(0xFF0B0B0F)
private val KeyGray = Color(0xFF2C2C2E)
private val KeyLight = Color(0xFFA5A5A5)
private val Accent = Color(0xFFFF9F0A)
private val Muted = Color(0xFF8E8E93)

/**
 * 界面全用 Jetpack Compose 写，一行 SwiftUI 都没有。
 * 但只要按下「=」，数字就跑到 Swift 编出来的 .so 里去算了。
 */
@Composable
fun CalculatorScreen() {
    var display by remember { mutableStateOf("0") }
    var operand by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<Int?>(null) }
    var justEvaluated by remember { mutableStateOf(false) }

    // 加载 Swift 库、读版本号。失败就把原因原样贴出来，别让人瞎猜。
    val engineResult = remember { runCatching { NativeCalc.engineVersion() } }
    val engineVersion = engineResult.getOrNull()
    val engineError = engineResult.exceptionOrNull()

    val statusText = when (engineVersion) {
        null -> buildString {
            append("Swift 引擎没加载起来")
            val detail = engineError?.let { "${it::class.simpleName}: ${it.message.orEmpty()}" }
            if (!detail.isNullOrBlank()) append("\n").append(detail.take(180))
        }
        else -> "起于 Swift ${engineVersion / 100}.${engineVersion % 100} 引擎" +
            " · JNI 直连 · 四则运算全部在 Swift 里算"
    }
    val statusColor = if (engineVersion == null) Color(0xFFFF453A) else Color(0xFF30D158)

    fun pushDigit(digit: String) {
        display = when {
            justEvaluated -> digit
            display == "0" -> digit
            display.length >= 12 -> display
            else -> display + digit
        }
        justEvaluated = false
    }

    fun pushDot() {
        if (justEvaluated) {
            display = "0."
            justEvaluated = false
            return
        }
        if (!display.contains(".")) display += "."
    }

    fun reset() {
        display = "0"
        operand = null
        pendingOp = null
        justEvaluated = false
    }

    fun chooseOperator(op: Int) {
        val current = display.toDoubleOrNull() ?: return
        val left = operand
        val previous = pendingOp
        val value = if (left != null && previous != null) {
            runCatching { NativeCalc.evaluate(left, current, previous) }
                .getOrNull()
                ?.takeUnless { it.isNaN() }
                ?: current
        } else {
            current
        }
        display = formatNumber(value)
        operand = value
        pendingOp = op
        justEvaluated = false
    }

    fun evaluateNow() {
        val left = operand ?: return
        val op = pendingOp ?: return
        val right = display.toDoubleOrNull() ?: return
        val result = runCatching { NativeCalc.evaluate(left, right, op) }.getOrNull()
        display = if (result == null || result.isNaN()) "错误" else formatNumber(result)
        operand = null
        pendingOp = null
        justEvaluated = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // 引擎状态条：这一行字就是本项目的结论
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1B1B20))
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Text(
                text = statusText,
                color = statusColor,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        Spacer(Modifier.weight(1f))

        Text(
            text = display,
            color = Color.White,
            fontSize = if (display.length > 8) 46.sp else 70.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(22.dp))

        val gap = 11.dp

        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("C", Modifier.weight(1f), bg = KeyLight, fg = Color.Black) { reset() }
            CalcKey("±", Modifier.weight(1f), bg = KeyLight, fg = Color.Black) {
                display = formatNumber((display.toDoubleOrNull() ?: 0.0) * -1)
            }
            CalcKey("⌫", Modifier.weight(1f), bg = KeyLight, fg = Color.Black) {
                display = if (display.length <= 1) "0" else display.dropLast(1)
            }
            CalcKey("÷", Modifier.weight(1f), bg = Accent) { chooseOperator(3) }
        }

        Spacer(Modifier.height(gap))

        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            listOf("7", "8", "9").forEach { digit ->
                CalcKey(digit, Modifier.weight(1f)) { pushDigit(digit) }
            }
            CalcKey("×", Modifier.weight(1f), bg = Accent) { chooseOperator(2) }
        }

        Spacer(Modifier.height(gap))

        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            listOf("4", "5", "6").forEach { digit ->
                CalcKey(digit, Modifier.weight(1f)) { pushDigit(digit) }
            }
            CalcKey("−", Modifier.weight(1f), bg = Accent) { chooseOperator(1) }
        }

        Spacer(Modifier.height(gap))

        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            listOf("1", "2", "3").forEach { digit ->
                CalcKey(digit, Modifier.weight(1f)) { pushDigit(digit) }
            }
            CalcKey("+", Modifier.weight(1f), bg = Accent) { chooseOperator(0) }
        }

        Spacer(Modifier.height(gap))

        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("0", Modifier.weight(2f)) { pushDigit("0") }
            CalcKey(".", Modifier.weight(1f)) { pushDot() }
            CalcKey("=", Modifier.weight(1f), bg = Accent) { evaluateNow() }
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun CalcKey(
    label: String,
    modifier: Modifier = Modifier,
    bg: Color = KeyGray,
    fg: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 26.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/** 修掉浮点尾巴：3.0 显示成 3，0.30000000000000004 显示成 0.3 */
private fun formatNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "错误"
    if (value == value.toLong().toDouble() && abs(value) < 1e15) {
        return value.toLong().toString()
    }
    return String.format("%.10f", value).trimEnd('0').trimEnd('.')
}

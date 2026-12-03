package com.example.glasslauncher.ui.glass

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

object TextFitHelper {

    fun findFittingFontSizeSp(
        desiredSp: Float,
        minSp: Float = 9f,
        availableWidthPx: Float,
        measureWidthAtSp: (Float) -> Float
    ): Float {
        if (availableWidthPx <= 0f) return desiredSp.coerceAtLeast(minSp)
        var current = desiredSp.coerceAtLeast(minSp)
        while (current > minSp) {
            if (measureWidthAtSp(current) <= availableWidthPx) {
                return current
            }
            current = (current - 0.5f).coerceAtLeast(minSp)
        }
        return minSp
    }
}

@Composable
fun AutoFitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    desiredFontSize: TextUnit = 13.sp,
    minFontSize: TextUnit = 9.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = 1,
    style: TextStyle = LocalTextStyle.current,
    availableWidthPx: Float? = null
) {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val resolvedSize = remember(text, desiredFontSize, minFontSize, availableWidthPx, fontWeight, style) {
        if (availableWidthPx == null || availableWidthPx <= 0f) {
            desiredFontSize
        } else {
            val sp = TextFitHelper.findFittingFontSizeSp(
                desiredSp = desiredFontSize.value,
                minSp = minFontSize.value,
                availableWidthPx = availableWidthPx
            ) { candidateSp ->
                measurer.measure(
                    text = AnnotatedString(text),
                    style = style.copy(fontSize = candidateSp.sp, fontWeight = fontWeight),
                    maxLines = maxLines
                ).size.width.toFloat()
            }
            sp.sp
        }
    }

    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = resolvedSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
        style = style
    )
}

package com.pingo.core.designsystem.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.pingo.core.designsystem.theme.PingoTheme

@Composable
fun PingoText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = PingoTheme.typography.body,
    color: Color = PingoTheme.colors.onBackground,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style
            .copy(color = color)
            .let { if (textAlign == null) it else it.copy(textAlign = textAlign) },
        overflow = overflow,
        maxLines = maxLines,
    )
}

@Composable
fun PingoText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = PingoTheme.typography.body,
    color: Color = PingoTheme.colors.onBackground,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style
            .copy(color = color)
            .let { if (textAlign == null) it else it.copy(textAlign = textAlign) },
        overflow = overflow,
        maxLines = maxLines,
    )
}

@Composable
fun PingoAutoSizeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = PingoTheme.typography.amount,
    color: Color = PingoTheme.colors.onBackground,
    minFontSize: TextUnit = 10.sp,
    maxFontSize: TextUnit = style.fontSize,
    textAlign: TextAlign? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style
            .copy(color = color)
            .let { if (textAlign == null) it else it.copy(textAlign = textAlign) },
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = maxFontSize,
            stepSize = 0.5.sp,
        ),
    )
}

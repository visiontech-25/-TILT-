package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.Vec2
import com.example.ui.theme.CardNavy
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.NeonCyan
import kotlin.math.hypot

@Composable
fun DirectionPad(
    onVectorChanged: (Vec2) -> Unit,
    modifier: Modifier = Modifier,
) {
    var upPressed by remember { mutableStateOf(false) }
    var downPressed by remember { mutableStateOf(false) }
    var leftPressed by remember { mutableStateOf(false) }
    var rightPressed by remember { mutableStateOf(false) }

    LaunchedEffect(upPressed, downPressed, leftPressed, rightPressed) {
        val rawX = (if (rightPressed) 1f else 0f) - (if (leftPressed) 1f else 0f)
        val rawY = (if (downPressed) 1f else 0f) - (if (upPressed) 1f else 0f)
        val mag = hypot(rawX, rawY)
        val vec = if (mag > 1f) Vec2(rawX / mag, rawY / mag) else Vec2(rawX, rawY)
        onVectorChanged(vec)
    }

    DisposableEffect(Unit) {
        onDispose {
            onVectorChanged(Vec2(0f, 0f))
        }
    }

    Column(
        modifier = modifier.testTag("direction_pad"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DirectionKeyButton(
            icon = Icons.Filled.KeyboardArrowUp,
            contentDescription = "Move ball up",
            pressed = upPressed,
            onPressedChange = { upPressed = it },
            testTag = "dpad_up_button",
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DirectionKeyButton(
                icon = Icons.Filled.KeyboardArrowLeft,
                contentDescription = "Move ball left",
                pressed = leftPressed,
                onPressedChange = { leftPressed = it },
                testTag = "dpad_left_button",
            )
            DirectionKeyButton(
                icon = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Move ball down",
                pressed = downPressed,
                onPressedChange = { downPressed = it },
                testTag = "dpad_down_button",
            )
            DirectionKeyButton(
                icon = Icons.Filled.KeyboardArrowRight,
                contentDescription = "Move ball right",
                pressed = rightPressed,
                onPressedChange = { rightPressed = it },
                testTag = "dpad_right_button",
            )
        }
    }
}

@Composable
private fun DirectionKeyButton(
    icon: ImageVector,
    contentDescription: String,
    pressed: Boolean,
    onPressedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .width(64.dp)
            .height(52.dp)
            .clip(shape)
            .background(
                if (pressed) NeonCyan.copy(alpha = 0.34f) else CardNavy.copy(alpha = 0.88f),
            )
            .border(
                width = if (pressed) 2.dp else 1.25.dp,
                color = if (pressed) NeonCyan else NeonCyan.copy(alpha = 0.55f),
                shape = shape,
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressedChange(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        onPressedChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (pressed) com.example.ui.theme.PureWhite else NeonCyan,
            modifier = Modifier.size(32.dp),
        )
    }
}

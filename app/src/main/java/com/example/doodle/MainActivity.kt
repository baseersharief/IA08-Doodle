
package com.example.doodle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF6750A4)
                )
            ) {
                DoodleScreen()
            }
        }
    }
}

// Stores each stroke with its original color and size.
data class DrawingStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float
)

@Composable
fun DoodleScreen() {

    var brushColor by remember { mutableStateOf(Color.Black) }
    var brushSize by remember { mutableStateOf(8f) }
    var isEraser by remember { mutableStateOf(false) }

    val strokes = remember {
        mutableStateListOf<DrawingStroke>()
    }

    val colors = listOf(
        "Black" to Color.Black,
        "Red" to Color(0xFFE53935),
        "Blue" to Color(0xFF1976D2),
        "Green" to Color(0xFF43A047),
        "Orange" to Color(0xFFFF9800),
        "Purple" to Color(0xFF8E24AA)
    )

    val currentColor by rememberUpdatedState(
        if (isEraser) Color.White else brushColor
    )

    val currentSize by rememberUpdatedState(brushSize)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3FA))
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "Doodle",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Draw, create, and have fun!",
            color = Color.Gray,
            style = MaterialTheme.typography.bodyMedium
        )

        // Brush settings and drawing tools.
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Text(
                    text = "Brush Color",
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    colors.forEach { (name, color) ->

                        val selected =
                            brushColor == color && !isEraser

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected)
                                        MaterialTheme.colorScheme.primary
                                    else Color.LightGray,
                                    shape = CircleShape
                                )
                                .semantics {
                                    contentDescription =
                                        "$name brush color"
                                }
                                .clickable {
                                    brushColor = color
                                    isEraser = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Text(
                                    text = "✓",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Brush Size",
                        fontWeight = FontWeight.SemiBold
                    )

                    Text("${brushSize.toInt()} dp")
                }

                Slider(
                    value = brushSize,
                    onValueChange = { brushSize = it },
                    valueRange = 2f..40f
                )

                // Bonus features: undo and eraser.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    OutlinedButton(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                strokes.removeAt(strokes.lastIndex)
                            }
                        },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Text("Undo")
                    }

                    Button(
                        onClick = {
                            isEraser = !isEraser
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isEraser)
                                Color(0xFF6750A4)
                            else Color(0xFFE8DEF8),
                            contentColor = if (isEraser)
                                Color.White
                            else Color(0xFF33205E)
                        )
                    ) {
                        Text(if (isEraser) "Brush" else "Eraser")
                    }

                    OutlinedButton(
                        onClick = { strokes.clear() },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Text("Clear")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isEraser)
                    "Eraser mode"
                else "Drawing mode",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "${strokes.size} strokes",
                color = Color.Gray
            )
        }

        // Drawing surface: records touch positions in Compose state.
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(
                    1.dp,
                    Color.LightGray,
                    RoundedCornerShape(12.dp)
                )
                .pointerInput(Unit) {
                    awaitEachGesture {

                        val down = awaitFirstDown()

                        strokes.add(
                            DrawingStroke(
                                points = listOf(down.position),
                                color = currentColor,
                                width = currentSize
                            )
                        )

                        val strokeIndex = strokes.lastIndex

                        down.consume()

                        do {
                            val event = awaitPointerEvent()

                            val change = event.changes
                                .firstOrNull { it.id == down.id }
                                ?: break

                            if (strokeIndex in strokes.indices) {

                                val stroke = strokes[strokeIndex]

                                if (stroke.points.last() != change.position) {
                                    strokes[strokeIndex] = stroke.copy(
                                        points = stroke.points + change.position
                                    )
                                }
                            }

                            change.consume()

                        } while (change.pressed)
                    }
                }
        ) {

            // Redraw saved strokes whenever their state changes.
            strokes.forEach { stroke ->

                val widthPx = stroke.width.dp.toPx()

                if (stroke.points.size == 1) {
                    drawCircle(
                        color = stroke.color,
                        radius = widthPx / 2,
                        center = stroke.points.first()
                    )
                } else {
                    for (i in 0 until stroke.points.lastIndex) {
                        drawLine(
                            color = stroke.color,
                            start = stroke.points[i],
                            end = stroke.points[i + 1],
                            strokeWidth = widthPx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        Text(
            text = "Touch and drag on the canvas to draw.",
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

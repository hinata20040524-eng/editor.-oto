package com.nexus.animation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private data class StrokeData(val points: List<Offset>, val color: Color = Color(0xFFE9EDF8), val width: Float = 7f)
private data class AnimationFrame(val strokes: List<StrokeData> = emptyList())

@Composable
fun AnimationEditorScreen() {
    val frames = remember { mutableStateListOf(AnimationFrame()) }
    var selectedFrame by remember { mutableIntStateOf(0) }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var isPlaying by remember { mutableStateOf(false) }
    var onionSkin by remember { mutableStateOf(true) }
    var fps by remember { mutableIntStateOf(12) }

    LaunchedEffect(isPlaying, fps, frames.size) {
        while (isPlaying && frames.isNotEmpty()) {
            delay(1000L / fps.coerceIn(1, 30))
            selectedFrame = (selectedFrame + 1) % frames.size
        }
    }

    val active = frames.getOrNull(selectedFrame) ?: AnimationFrame()
    Column(Modifier.fillMaxSize().background(Color(0xFF10131B)).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("NEXUS", color = Color(0xFF8EA8FF), fontSize = 12.sp)
                Text("2D ANIMATION STUDIO", color = Color.White, fontSize = 18.sp)
            }
            Text("BUILD 001", color = Color(0xFF8D98AE), fontSize = 11.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction("＋ Frame") {
                val insertion = (selectedFrame + 1).coerceAtMost(frames.size)
                frames.add(insertion, AnimationFrame())
                selectedFrame = insertion
                isPlaying = false
            }
            SmallAction("Hapus") {
                if (frames.size > 1) {
                    frames.removeAt(selectedFrame)
                    selectedFrame = selectedFrame.coerceAtMost(frames.lastIndex)
                }
            }
            SmallAction(if (isPlaying) "Pause" else "▶ Play") { isPlaying = !isPlaying }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ONION SKIN", color = Color(0xFFB9C3D8), fontSize = 11.sp)
            Switch(checked = onionSkin, onCheckedChange = { onionSkin = it })
            Spacer(Modifier.weight(1f))
            Text("FPS $fps", color = Color.White, fontSize = 12.sp)
            TextButton(onClick = { fps = if (fps >= 24) 6 else fps + 6 }) { Text("Ubah") }
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth()
                .background(Color(0xFF252B38), RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFF39445A), RoundedCornerShape(14.dp))
                .padding(8.dp)
        ) {
            Canvas(
                modifier = Modifier.fillMaxSize()
                    .background(Color(0xFF171C27), RoundedCornerShape(8.dp))
                    .pointerInput(selectedFrame, frames.size) {
                        detectDragGestures(
                            onDragStart = { start -> currentStroke = listOf(start) },
                            onDrag = { change, _ ->
                                currentStroke = currentStroke + change.position
                                change.consume()
                            },
                            onDragEnd = {
                                frames[selectedFrame] = frames[selectedFrame].copy(
                                    strokes = frames[selectedFrame].strokes + StrokeData(currentStroke)
                                )
                                currentStroke = emptyList()
                            },
                            onDragCancel = { currentStroke = emptyList() }
                        )
                    }
            ) {
                if (onionSkin && frames.size > 1) {
                    frames[(selectedFrame - 1 + frames.size) % frames.size].strokes.forEach {
                        drawStroke(it, Color(0x557C9CFF))
                    }
                }
                active.strokes.forEach { drawStroke(it, it.color) }
                if (currentStroke.size > 1) {
                    drawPath(pathFrom(currentStroke), Color(0xFFE9EDF8),
                        style = Stroke(width = 7f, cap = StrokeCap.Round))
                }
            }
            Text("GAMBAR DI AREA INI", color = Color(0x557F8CA5), fontSize = 10.sp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("TIMELINE  •  ${frames.size} FRAME", color = Color(0xFFB9C3D8), fontSize = 12.sp)
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            frames.forEachIndexed { index, frame ->
                Surface(
                    onClick = { selectedFrame = index; isPlaying = false },
                    color = if (index == selectedFrame) Color(0xFF34466D) else Color(0xFF202735),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(width = 66.dp, height = 62.dp)
                        .border(1.dp, if (index == selectedFrame) Color(0xFF91ACFF) else Color(0xFF39445A),
                            RoundedCornerShape(8.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text("${index + 1}", color = Color.White, fontSize = 15.sp)
                        Text("${frame.strokes.size} gores", color = Color(0xFF9DAAC0), fontSize = 9.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Frame ${selectedFrame + 1} / ${frames.size} • Tarik jari pada kanvas untuk menggambar",
            color = Color(0xFF8995AA), fontSize = 10.sp)
    }
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
        Text(label, fontSize = 11.sp)
    }
}

private fun pathFrom(points: List<Offset>): Path = Path().apply {
    if (points.isNotEmpty()) {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStroke(stroke: StrokeData, tint: Color) {
    if (stroke.points.size > 1) {
        drawPath(pathFrom(stroke.points), tint, style = Stroke(width = stroke.width, cap = StrokeCap.Round))
    } else if (stroke.points.size == 1) {
        drawCircle(tint, radius = stroke.width / 2, center = stroke.points.first())
    }
}

package com.nexus.animation

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private data class StrokeData(
    val points: List<Offset>,
    val color: Color = Color(0xFFE9EDF8),
    val width: Float = 7f,
    val eraser: Boolean = false
)
private data class AnimationFrame(val strokes: List<StrokeData> = emptyList())

private val palette = listOf(
    Color(0xFFE9EDF8), Color(0xFF111111), Color(0xFFFF5252),
    Color(0xFFFFC107), Color(0xFF4CAF50), Color(0xFF2196F3),
    Color(0xFFB388FF), Color(0xFFFF80AB)
)

@Composable
fun AnimationEditorScreen() {
    val context = LocalContext.current
    val frames = remember { mutableStateListOf(AnimationFrame()) }
    val undoStack = remember { mutableStateListOf<List<AnimationFrame>>() }
    val redoStack = remember { mutableStateListOf<List<AnimationFrame>>() }
    var selectedFrame by remember { mutableIntStateOf(0) }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var isPlaying by remember { mutableStateOf(false) }
    var onionSkin by remember { mutableStateOf(true) }
    var fps by remember { mutableIntStateOf(12) }
    var brushColor by remember { mutableStateOf(palette.first()) }
    var brushWidth by remember { mutableFloatStateOf(7f) }
    var eraserMode by remember { mutableStateOf(false) }

    fun snapshot() {
        undoStack.add(frames.toList())
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()
    }
    fun restore(snapshot: List<AnimationFrame>) {
        frames.clear()
        frames.addAll(snapshot)
        selectedFrame = selectedFrame.coerceIn(0, frames.lastIndex)
    }
    fun saveProject() {
        try {
            context.openFileOutput("nexus_project.json", Context.MODE_PRIVATE).use { out ->
                out.write(encodeProject(frames).toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(context, "Proyek tersimpan di penyimpanan aplikasi", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    fun loadProject() {
        try {
            val json = context.openFileInput("nexus_project.json").bufferedReader().use { it.readText() }
            val loaded = decodeProject(json)
            if (loaded.isNotEmpty()) {
                snapshot()
                frames.clear()
                frames.addAll(loaded)
                selectedFrame = 0
                isPlaying = false
                Toast.makeText(context, "Proyek berhasil dibuka", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Belum ada proyek tersimpan atau file rusak", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(isPlaying, fps, frames.size) {
        while (isPlaying && frames.isNotEmpty()) {
            delay(1000L / fps.coerceIn(1, 30))
            selectedFrame = (selectedFrame + 1) % frames.size
        }
    }

    val active = frames.getOrNull(selectedFrame) ?: AnimationFrame()
    Column(Modifier.fillMaxSize().background(Color(0xFF10131B)).padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("NEXUS", color = Color(0xFF8EA8FF), fontSize = 12.sp)
                Text("2D ANIMATION STUDIO", color = Color.White, fontSize = 17.sp)
            }
            Text("BUILD 002", color = Color(0xFF8D98AE), fontSize = 10.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallAction("+ Frame") {
                isPlaying = false
                snapshot()
                val insertion = (selectedFrame + 1).coerceAtMost(frames.size)
                frames.add(insertion, AnimationFrame())
                selectedFrame = insertion
            }
            SmallAction("Duplicate") {
                isPlaying = false
                snapshot()
                val insertion = selectedFrame + 1
                frames.add(insertion, frames[selectedFrame].copy(strokes = frames[selectedFrame].strokes.toList()))
                selectedFrame = insertion
            }
            SmallAction("Hapus") {
                if (frames.size > 1) {
                    snapshot()
                    frames.removeAt(selectedFrame)
                    selectedFrame = selectedFrame.coerceAtMost(frames.lastIndex)
                }
            }
            SmallAction("Undo") {
                if (undoStack.isNotEmpty()) {
                    redoStack.add(frames.toList())
                    val previous = undoStack.removeAt(undoStack.lastIndex)
                    restore(previous)
                }
            }
            SmallAction("Redo") {
                if (redoStack.isNotEmpty()) {
                    undoStack.add(frames.toList())
                    val next = redoStack.removeAt(redoStack.lastIndex)
                    restore(next)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallAction(if (eraserMode) "Eraser: ON" else "Brush") { eraserMode = !eraserMode }
            SmallAction("Save") { saveProject() }
            SmallAction("Load") { loadProject() }
            SmallAction(if (isPlaying) "Pause" else "▶ Play") { isPlaying = !isPlaying }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ONION", color = Color(0xFFB9C3D8), fontSize = 10.sp)
            Switch(checked = onionSkin, onCheckedChange = { onionSkin = it })
            Spacer(Modifier.weight(1f))
            Text("FPS $fps", color = Color.White, fontSize = 11.sp)
            TextButton(onClick = { fps = if (fps >= 30) 6 else fps + 6 }) { Text("Ubah") }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            palette.forEach { color ->
                Surface(
                    onClick = { brushColor = color; eraserMode = false },
                    shape = CircleShape,
                    color = color,
                    modifier = Modifier.size(25.dp).border(
                        if (brushColor == color && !eraserMode) 3.dp else 1.dp,
                        if (brushColor == color && !eraserMode) Color(0xFF8EA8FF) else Color.Gray,
                        CircleShape
                    )
                ) {}
            }
            Text("Kuas", color = Color(0xFFB9C3D8), fontSize = 10.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SIZE", color = Color(0xFFB9C3D8), fontSize = 10.sp)
            Slider(value = brushWidth, onValueChange = { brushWidth = it }, valueRange = 2f..30f,
                modifier = Modifier.weight(1f))
            Text("${brushWidth.toInt()}", color = Color.White, fontSize = 10.sp)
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
                    .pointerInput(selectedFrame, frames.size, brushColor, brushWidth, eraserMode, isPlaying) {
                        detectDragGestures(
                            onDragStart = { start ->
                                if (!isPlaying) currentStroke = listOf(start)
                            },
                            onDrag = { change, _ ->
                                if (!isPlaying) {
                                    currentStroke = currentStroke + change.position
                                    change.consume()
                                }
                            },
                            onDragEnd = {
                                if (!isPlaying && currentStroke.isNotEmpty()) {
                                    snapshot()
                                    frames[selectedFrame] = frames[selectedFrame].copy(
                                        strokes = frames[selectedFrame].strokes + StrokeData(
                                            currentStroke, brushColor, brushWidth, eraserMode
                                        )
                                    )
                                }
                                currentStroke = emptyList()
                            },
                            onDragCancel = { currentStroke = emptyList() }
                        )
                    }
            ) {
                if (onionSkin && selectedFrame > 0) {
                    frames[selectedFrame - 1].strokes.forEach { drawStroke(it, Color(0x557C9CFF)) }
                }
                active.strokes.forEach { drawStroke(it, if (it.eraser) Color(0xFF171C27) else it.color) }
                if (currentStroke.isNotEmpty()) {
                    val previewColor = if (eraserMode) Color(0xFF171C27) else brushColor
                    if (currentStroke.size > 1) {
                        drawPath(pathFrom(currentStroke), previewColor,
                            style = Stroke(width = brushWidth, cap = StrokeCap.Round))
                    } else {
                        drawCircle(previewColor, radius = brushWidth / 2, center = currentStroke.first())
                    }
                }
            }
            Text("AREA GAMBAR", color = Color(0x557F8CA5), fontSize = 10.sp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text("TIMELINE • ${frames.size} FRAME", color = Color(0xFFB9C3D8), fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            frames.forEachIndexed { index, frame ->
                Surface(
                    onClick = { selectedFrame = index; isPlaying = false },
                    color = if (index == selectedFrame) Color(0xFF34466D) else Color(0xFF202735),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(width = 66.dp, height = 60.dp)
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
        Spacer(Modifier.height(5.dp))
        Text("Frame ${selectedFrame + 1}/${frames.size} • Tarik jari untuk menggambar",
            color = Color(0xFF8995AA), fontSize = 10.sp)
    }
}

private fun encodeProject(frames: List<AnimationFrame>): String {
    val root = JSONObject()
    root.put("format", "nexus2d")
    root.put("version", 2)
    val frameArray = JSONArray()
    frames.forEach { frame ->
        val strokes = JSONArray()
        frame.strokes.forEach { stroke ->
            val item = JSONObject()
            item.put("color", stroke.color.toArgb())
            item.put("width", stroke.width.toDouble())
            item.put("eraser", stroke.eraser)
            val points = JSONArray()
            stroke.points.forEach { point ->
                points.put(JSONObject().put("x", point.x.toDouble()).put("y", point.y.toDouble()))
            }
            item.put("points", points)
            strokes.put(item)
        }
        frameArray.put(JSONObject().put("strokes", strokes))
    }
    root.put("frames", frameArray)
    return root.toString()
}

private fun decodeProject(raw: String): List<AnimationFrame> {
    val root = JSONObject(raw)
    require(root.optString("format") == "nexus2d") { "Format proyek tidak dikenali" }
    val frameArray = root.getJSONArray("frames")
    val result = mutableListOf<AnimationFrame>()
    for (i in 0 until frameArray.length()) {
        val strokeArray = frameArray.getJSONObject(i).getJSONArray("strokes")
        val strokes = mutableListOf<StrokeData>()
        for (j in 0 until strokeArray.length()) {
            val item = strokeArray.getJSONObject(j)
            val pointArray = item.getJSONArray("points")
            val points = mutableListOf<Offset>()
            for (k in 0 until pointArray.length()) {
                val point = pointArray.getJSONObject(k)
                points.add(Offset(point.getDouble("x").toFloat(), point.getDouble("y").toFloat()))
            }
            strokes.add(StrokeData(
                points = points,
                color = Color(item.getInt("color")),
                width = item.getDouble("width").toFloat(),
                eraser = item.optBoolean("eraser", false)
            ))
        }
        result.add(AnimationFrame(strokes))
    }
    return result
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick,
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)) {
        Text(label, fontSize = 10.sp)
    }
}

private fun pathFrom(points: List<Offset>): Path = Path().apply {
    if (points.isNotEmpty()) {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
}

private fun DrawScope.drawStroke(stroke: StrokeData, tint: Color) {
    if (stroke.points.size > 1) {
        drawPath(pathFrom(stroke.points), tint,
            style = Stroke(width = stroke.width, cap = StrokeCap.Round))
    } else if (stroke.points.size == 1) {
        drawCircle(tint, radius = stroke.width / 2, center = stroke.points.first())
    }
}

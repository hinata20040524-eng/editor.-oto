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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class StrokeData(
    val points: List<Offset>,
    val color: Color = Color(0xFFE9EDF8),
    val width: Float = 7f,
    val eraser: Boolean = false,
    val objectId: String = UUID.randomUUID().toString()
)
private data class AnimationFrame(val strokes: List<StrokeData> = emptyList())

private data class NexusAsset(
    val id: String,
    val name: String,
    val category: String,
    val width: Float,
    val height: Float,
    val paths: List<List<Offset>>
)

private val palette = listOf(
    Color(0xFFE9EDF8), Color(0xFF111111), Color(0xFFFF5252),
    Color(0xFFFFC107), Color(0xFF4CAF50), Color(0xFF2196F3),
    Color(0xFFB388FF), Color(0xFFFF80AB)
)

private fun poly(points: List<Pair<Float, Float>>) = points.map { Offset(it.first, it.second) }

private val assetCatalog = listOf(
    NexusAsset("stick-person", "Stickman", "Karakter", .34f, .62f, listOf(
        poly(listOf(.5f to .04f, .66f to .13f, .5f to .22f, .34f to .13f, .5f to .04f)),
        poly(listOf(.5f to .22f, .5f to .62f)),
        poly(listOf(.5f to .32f, .18f to .48f)),
        poly(listOf(.5f to .32f, .82f to .48f)),
        poly(listOf(.5f to .62f, .25f to .98f)),
        poly(listOf(.5f to .62f, .76f to .98f))
    )),
    NexusAsset("person", "Karakter sederhana", "Karakter", .38f, .68f, listOf(
        poly(listOf(.5f to .03f, .72f to .12f, .68f to .28f, .5f to .34f, .32f to .28f, .28f to .12f, .5f to .03f)),
        poly(listOf(.5f to .34f, .5f to .72f)),
        poly(listOf(.5f to .42f, .12f to .62f)),
        poly(listOf(.5f to .42f, .88f to .62f)),
        poly(listOf(.5f to .72f, .22f to .99f)),
        poly(listOf(.5f to .72f, .78f to .99f))
    )),
    NexusAsset("tree", "Pohon", "Alam", .48f, .62f, listOf(
        poly(listOf(.5f to .03f, .12f to .48f, .35f to .43f, .2f to .68f, .42f to .62f, .42f to .82f, .58f to .82f, .58f to .62f, .8f to .68f, .65f to .43f, .88f to .48f, .5f to .03f)),
        poly(listOf(.44f to .82f, .44f to .99f, .56f to .99f, .56f to .82f))
    )),
    NexusAsset("house", "Rumah", "Bangunan", .62f, .52f, listOf(
        poly(listOf(.08f to .42f, .5f to .04f, .92f to .42f)),
        poly(listOf(.18f to .36f, .18f to .96f, .82f to .96f, .82f to .36f)),
        poly(listOf(.42f to .96f, .42f to .64f, .58f to .64f, .58f to .96f)),
        poly(listOf(.25f to .52f, .38f to .52f, .38f to .66f, .25f to .66f, .25f to .52f)),
        poly(listOf(.62f to .52f, .75f to .52f, .75f to .66f, .62f to .66f, .62f to .52f))
    )),
    NexusAsset("car", "Mobil", "Kendaraan", .68f, .36f, listOf(
        poly(listOf(.05f to .65f, .16f to .38f, .34f to .32f, .65f to .32f, .82f to .48f, .95f to .58f, .95f to .82f, .05f to .82f, .05f to .65f)),
        poly(listOf(.25f to .43f, .35f to .18f, .64f to .18f, .8f to .48f)),
        poly(listOf(.2f to .82f, .2f to .94f, .36f to .94f, .36f to .82f)),
        poly(listOf(.66f to .82f, .66f to .94f, .82f to .94f, .82f to .82f))
    )),
    NexusAsset("ball", "Bola", "Objek", .42f, .42f, listOf(
        poly((0..32).map { i -> val a = i * Math.PI * 2 / 32; (.5 + .47 * kotlin.math.cos(a)).toFloat() to (.5 + .47 * kotlin.math.sin(a)).toFloat() }),
        poly(listOf(.18f to .35f, .5f to .5f, .78f to .28f)),
        poly(listOf(.5f to .5f, .42f to .94f))
    )),
    NexusAsset("star", "Bintang", "Objek", .42f, .42f, listOf(
        poly((0..10).map { i -> val a = -Math.PI / 2 + i * Math.PI / 5; val r = if (i % 2 == 0) .48 else .21; (.5 + r * kotlin.math.cos(a)).toFloat() to (.5 + r * kotlin.math.sin(a)).toFloat() })
    )),
    NexusAsset("cloud", "Awan", "Alam", .58f, .36f, listOf(
        poly(listOf(.12f to .76f, .05f to .62f, .08f to .44f, .22f to .38f, .32f to .15f, .53f to .12f, .68f to .34f, .84f to .35f, .96f to .52f, .91f to .72f, .8f to .82f, .2f to .82f, .12f to .76f))
    ))
)

@Composable
fun AnimationEditorScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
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
    var showAssets by remember { mutableStateOf(false) }
    var assetQuery by remember { mutableStateOf("") }
    var assetCategory by remember { mutableStateOf("Semua") }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var moveMode by remember { mutableStateOf(false) }
    var selectedObjectId by remember { mutableStateOf<String?>(null) }
    var movingObjectId by remember { mutableStateOf<String?>(null) }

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
    fun transformSelected(scale: Float = 1f, degrees: Float = 0f) {
        val id = selectedObjectId ?: return
        val selected = frames[selectedFrame].strokes.filter { it.objectId == id }
        val points = selected.flatMap { it.points }
        if (points.isEmpty()) return
        snapshot()
        val center = Offset(points.map { it.x }.average().toFloat(), points.map { it.y }.average().toFloat())
        val radians = Math.toRadians(degrees.toDouble())
        val cosA = kotlin.math.cos(radians).toFloat()
        val sinA = kotlin.math.sin(radians).toFloat()
        frames[selectedFrame] = frames[selectedFrame].copy(strokes = frames[selectedFrame].strokes.map { stroke ->
            if (stroke.objectId != id) stroke else stroke.copy(
                points = stroke.points.map { point ->
                    val dx = (point.x - center.x) * scale
                    val dy = (point.y - center.y) * scale
                    Offset(center.x + dx * cosA - dy * sinA, center.y + dx * sinA + dy * cosA)
                },
                width = (stroke.width * scale).coerceIn(1f, 80f)
            )
        })
    }

    fun insertAsset(asset: NexusAsset) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) {
            Toast.makeText(context, "Kanvas belum siap", Toast.LENGTH_SHORT).show()
            return
        }
        snapshot()
        val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
        val w = canvasSize.width * asset.width
        val h = canvasSize.height * asset.height
        val groupId = UUID.randomUUID().toString()
        val added = asset.paths.map { normalized ->
            StrokeData(
                points = normalized.map { p ->
                    Offset(center.x + (p.x - .5f) * w, center.y + (p.y - .5f) * h)
                },
                color = brushColor,
                width = brushWidth.coerceAtLeast(3f),
                objectId = groupId
            )
        }
        frames[selectedFrame] = frames[selectedFrame].copy(strokes = frames[selectedFrame].strokes + added)
        selectedObjectId = groupId
        moveMode = true
        showAssets = false
        Toast.makeText(context, "${asset.name} ditambahkan. Geser untuk memindahkan.", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        for (command in NexusCommandBus.commands) {
            try {
                val payload = command.payload
                val action = payload.optString("action")
                val response = when (action) {
                    "status" -> JSONObject().put("ok", true).put("frame_count", frames.size)
                        .put("selected_frame", selectedFrame).put("selected_object", selectedObjectId)
                    "add_frame" -> {
                        snapshot()
                        val index = (selectedFrame + 1).coerceAtMost(frames.size)
                        frames.add(index, AnimationFrame())
                        selectedFrame = index
                        JSONObject().put("ok", true).put("selected_frame", selectedFrame)
                    }
                    "duplicate_frame" -> {
                        snapshot()
                        val index = selectedFrame + 1
                        frames.add(index, frames[selectedFrame].copy(strokes = frames[selectedFrame].strokes.toList()))
                        selectedFrame = index
                        JSONObject().put("ok", true).put("selected_frame", selectedFrame)
                    }
                    "select_frame" -> {
                        val index = payload.optInt("index", -1)
                        if (index !in frames.indices) JSONObject().put("ok", false).put("error", "frame_index_out_of_range")
                        else {
                            selectedFrame = index
                            isPlaying = false
                            JSONObject().put("ok", true).put("selected_frame", selectedFrame)
                        }
                    }
                    "add_asset" -> {
                        val asset = assetCatalog.firstOrNull { it.id == payload.optString("asset_id") }
                        if (asset == null) JSONObject().put("ok", false).put("error", "asset_not_found")
                        else {
                            insertAsset(asset)
                            JSONObject().put("ok", true).put("asset_id", asset.id).put("object_id", selectedObjectId)
                        }
                    }
                    "delete_selected_object" -> {
                        val id = selectedObjectId
                        if (id == null) JSONObject().put("ok", false).put("error", "no_object_selected")
                        else {
                            snapshot()
                            frames[selectedFrame] = frames[selectedFrame].copy(
                                strokes = frames[selectedFrame].strokes.filterNot { it.objectId == id }
                            )
                            selectedObjectId = null
                            JSONObject().put("ok", true)
                        }
                    }
                    "move_selected_object" -> {
                        val id = selectedObjectId
                        if (id == null) JSONObject().put("ok", false).put("error", "no_object_selected")
                        else {
                            val dx = payload.optDouble("dx", 0.0).toFloat()
                            val dy = payload.optDouble("dy", 0.0).toFloat()
                            if (!dx.isFinite() || !dy.isFinite() || kotlin.math.abs(dx) > 2000f || kotlin.math.abs(dy) > 2000f) {
                                JSONObject().put("ok", false).put("error", "invalid_offset")
                            } else {
                                snapshot()
                                frames[selectedFrame] = frames[selectedFrame].copy(strokes = frames[selectedFrame].strokes.map {
                                    if (it.objectId == id) it.copy(points = it.points.map { point -> point + Offset(dx, dy) }) else it
                                })
                                JSONObject().put("ok", true)
                            }
                        }
                    }
                    "transform_selected_object" -> {
                        if (selectedObjectId == null) JSONObject().put("ok", false).put("error", "no_object_selected")
                        else {
                            val scale = payload.optDouble("scale", 1.0).toFloat()
                            val degrees = payload.optDouble("degrees", 0.0).toFloat()
                            if (!scale.isFinite() || scale !in 0.1f..5f || !degrees.isFinite() || kotlin.math.abs(degrees) > 360f) {
                                JSONObject().put("ok", false).put("error", "invalid_transform")
                            } else {
                                transformSelected(scale = scale, degrees = degrees)
                                JSONObject().put("ok", true)
                            }
                        }
                    }
                    else -> JSONObject().put("ok", false).put("error", "unknown_action")
                }
                command.result.complete(response)
            } catch (e: Exception) {
                command.result.complete(JSONObject().put("ok", false).put("error", e.message ?: "command_failed"))
            }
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
            Text("BUILD 006", color = Color(0xFF8D98AE), fontSize = 10.sp)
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
            SmallAction("Hapus Objek") {
                val target = selectedObjectId
                if (target == null) {
                    Toast.makeText(context, "Pilih objek dengan mode Pindah terlebih dahulu", Toast.LENGTH_SHORT).show()
                } else {
                    snapshot()
                    frames[selectedFrame] = frames[selectedFrame].copy(
                        strokes = frames[selectedFrame].strokes.filterNot { it.objectId == target }
                    )
                    selectedObjectId = null
                }
            }
            SmallAction("Ukuran −") { transformSelected(scale = 0.85f) }
            SmallAction("Ukuran +") { transformSelected(scale = 1.18f) }
            SmallAction("Putar −15°") { transformSelected(degrees = -15f) }
            SmallAction("Putar +15°") { transformSelected(degrees = 15f) }
            SmallAction("Hapus Frame") {
                if (frames.size > 1) {
                    snapshot()
                    frames.removeAt(selectedFrame)
                    selectedFrame = selectedFrame.coerceAtMost(frames.lastIndex)
                    selectedObjectId = null
                } else {
                    Toast.makeText(context, "Minimal harus ada satu frame", Toast.LENGTH_SHORT).show()
                }
            }
            SmallAction("Undo") {
                if (undoStack.isNotEmpty()) {
                    redoStack.add(frames.toList())
                    restore(undoStack.removeAt(undoStack.lastIndex))
                }
            }
            SmallAction("Redo") {
                if (redoStack.isNotEmpty()) {
                    undoStack.add(frames.toList())
                    restore(redoStack.removeAt(redoStack.lastIndex))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallAction("Assets") { showAssets = true }
            SmallAction(if (moveMode) "Pindah: ON" else "Pindah") {
                moveMode = !moveMode
                eraserMode = false
                currentStroke = emptyList()
            }
            SmallAction(if (eraserMode) "Eraser: ON" else "Brush") {
                eraserMode = !eraserMode
                if (eraserMode) moveMode = false
            }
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
                    .onSizeChanged { canvasSize = it }
                    .background(Color(0xFF171C27), RoundedCornerShape(8.dp))
                    .pointerInput(selectedFrame, frames.size, brushColor, brushWidth, eraserMode, isPlaying, moveMode) {
                        detectDragGestures(
                            onDragStart = { start ->
                                if (!isPlaying) {
                                    if (moveMode) {
                                        val hit = hitTestObject(frames[selectedFrame], start)
                                        selectedObjectId = hit
                                        movingObjectId = hit
                                        if (hit != null) snapshot()
                                    } else {
                                        currentStroke = listOf(start)
                                    }
                                }
                            },
                            onDrag = { change, dragAmount ->
                                if (!isPlaying) {
                                    if (moveMode) {
                                        val id = movingObjectId
                                        if (id != null) {
                                            frames[selectedFrame] = frames[selectedFrame].copy(
                                                strokes = frames[selectedFrame].strokes.map { stroke ->
                                                    if (stroke.objectId == id) stroke.copy(
                                                        points = stroke.points.map { it + dragAmount }
                                                    ) else stroke
                                                }
                                            )
                                            change.consume()
                                        }
                                    } else {
                                        currentStroke = currentStroke + change.position
                                        change.consume()
                                    }
                                }
                            },
                            onDragEnd = {
                                if (!isPlaying && !moveMode && currentStroke.isNotEmpty()) {
                                    snapshot()
                                    frames[selectedFrame] = frames[selectedFrame].copy(
                                        strokes = frames[selectedFrame].strokes + StrokeData(
                                            points = currentStroke,
                                            color = brushColor,
                                            width = brushWidth,
                                            eraser = eraserMode
                                        )
                                    )
                                }
                                currentStroke = emptyList()
                                movingObjectId = null
                            },
                            onDragCancel = {
                                currentStroke = emptyList()
                                movingObjectId = null
                            }
                        )
                    }
            ) {
                if (onionSkin && selectedFrame > 0) {
                    frames[selectedFrame - 1].strokes.forEach { drawStroke(it, Color(0x557C9CFF)) }
                }
                active.strokes.filter { it.objectId == selectedObjectId }.forEach {
                    drawStroke(it, Color(0xFF67DCC2))
                }
                active.strokes.forEach { drawStroke(it, if (it.eraser) Color(0xFF171C27) else it.color) }
                if (currentStroke.isNotEmpty()) {
                    val previewColor = if (eraserMode) Color(0xFF171C27) else brushColor
                    if (currentStroke.size > 1) drawPath(pathFrom(currentStroke), previewColor,
                        style = Stroke(width = brushWidth, cap = StrokeCap.Round))
                    else drawCircle(previewColor, radius = brushWidth / 2, center = currentStroke.first())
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
                        .border(1.dp, if (index == selectedFrame) Color(0xFF91ACFF) else Color(0xFF39445A), RoundedCornerShape(8.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("${index + 1}", color = Color.White, fontSize = 15.sp)
                        Text("${frame.strokes.size} gores", color = Color(0xFF9DAAC0), fontSize = 9.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "BRIDGE 127.0.0.1:8765 • TOKEN ${NexusBridgeRuntime.token.take(8)}…",
                color = Color(0xFF64748B), fontSize = 8.sp, maxLines = 1
            )
            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(NexusBridgeRuntime.token))
                    Toast.makeText(context, "Token bridge disalin", Toast.LENGTH_SHORT).show()
                },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) { Text("Salin token", fontSize = 9.sp) }
        }
        Text(
            if (selectedObjectId != null) "OBJEK TERPILIH • Gunakan Ukuran dan Putar"
            else if (moveMode) "MODE PINDAH • Sentuh lalu geser objek"
            else "Frame ${selectedFrame + 1}/${frames.size} • Tarik jari untuk menggambar",
            color = Color(0xFF8995AA), fontSize = 10.sp
        )
    }

    if (showAssets) {
        val categories = listOf("Semua", "Karakter", "Alam", "Bangunan", "Kendaraan", "Objek")
        val filtered = assetCatalog.filter {
            (assetCategory == "Semua" || it.category == assetCategory) &&
                (assetQuery.isBlank() || it.name.contains(assetQuery, ignoreCase = true))
        }
        AlertDialog(
            onDismissRequest = { showAssets = false },
            title = { Text("NEXUS ASSET LIBRARY") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = assetQuery, onValueChange = { assetQuery = it },
                        label = { Text("Cari aset") }, singleLine = true)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        categories.forEach { category ->
                            FilterChip(selected = assetCategory == category,
                                onClick = { assetCategory = category }, label = { Text(category) })
                        }
                    }
                    filtered.forEach { asset ->
                        TextButton(onClick = { insertAsset(asset) }, modifier = Modifier.fillMaxWidth()) {
                            Text("${asset.name}  •  ${asset.category}")
                        }
                    }
                    if (filtered.isEmpty()) Text("Aset tidak ditemukan.")
                    Text("Pilih aset untuk menambahkannya ke tengah kanvas pada frame aktif. Aktifkan Pindah untuk memilih dan menggeser objek.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showAssets = false }) { Text("Tutup") } }
        )
    }
}

private fun encodeProject(frames: List<AnimationFrame>): String {
    val root = JSONObject().put("format", "nexus2d").put("version", 4)
    val frameArray = JSONArray()
    frames.forEach { frame ->
        val strokes = JSONArray()
        frame.strokes.forEach { stroke ->
            val points = JSONArray()
            stroke.points.forEach { point -> points.put(JSONObject().put("x", point.x.toDouble()).put("y", point.y.toDouble())) }
            strokes.put(JSONObject().put("color", stroke.color.toArgb()).put("width", stroke.width.toDouble())
                .put("eraser", stroke.eraser).put("objectId", stroke.objectId).put("points", points))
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
                eraser = item.optBoolean("eraser", false),
                objectId = item.optString("objectId").ifBlank { UUID.randomUUID().toString() }
            ))
        }
        result.add(AnimationFrame(strokes))
    }
    return result
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)) {
        Text(label, fontSize = 10.sp)
    }
}


private fun hitTestObject(frame: AnimationFrame, point: Offset): String? {
    val candidates = frame.strokes.groupBy { it.objectId }
    return candidates.mapNotNull { (id, strokes) ->
        val all = strokes.flatMap { it.points }
        if (all.isEmpty()) return@mapNotNull null
        val minX = all.minOf { it.x } - 30f
        val maxX = all.maxOf { it.x } + 30f
        val minY = all.minOf { it.y } - 30f
        val maxY = all.maxOf { it.y } + 30f
        if (point.x in minX..maxX && point.y in minY..maxY) {
            val center = Offset((minX + maxX) / 2f, (minY + maxY) / 2f)
            id to (point - center).getDistance()
        } else null
    }.minByOrNull { it.second }?.first
}

private fun pathFrom(points: List<Offset>): Path = Path().apply {
    if (points.isNotEmpty()) {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
}

private fun DrawScope.drawStroke(stroke: StrokeData, tint: Color) {
    if (stroke.points.size > 1) drawPath(pathFrom(stroke.points), tint,
        style = Stroke(width = stroke.width, cap = StrokeCap.Round))
    else if (stroke.points.size == 1) drawCircle(tint, radius = stroke.width / 2, center = stroke.points.first())
}

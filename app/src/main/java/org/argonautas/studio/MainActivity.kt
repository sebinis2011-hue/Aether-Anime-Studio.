package org.argonautas.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = ProjectStore(filesDir)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF78A9FF), secondary = Color(0xFFFF526B),
                background = Color(0xFF0B1020), surface = Color(0xFF151D31)
            )) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ArgonautasApp(store)
                }
            }
        }
    }
}

private data class DrawPoint(val x: Float, val y: Float)
private data class DrawStroke(val points: List<DrawPoint>, val color: Int = 0xFFFFFFFF.toInt(), val width: Float = 5f)
private data class AnimationFrame(val strokes: List<DrawStroke> = emptyList())
private data class LocalProject(val id: String, val name: String, val updated: Long, val frames: List<AnimationFrame>)

private class ProjectStore(private val root: File) {
    private val folder = File(root, "argonautas-projects").apply { mkdirs() }

    fun list(): List<LocalProject> = folder.listFiles()
        ?.filter { it.isDirectory && File(it, "project.json").exists() }
        ?.mapNotNull { read(it) }?.sortedByDescending { it.updated } ?: emptyList()

    fun create(name: String): LocalProject {
        val project = LocalProject(UUID.randomUUID().toString(),
            name.trim().ifBlank { "Sin título" }, System.currentTimeMillis(), listOf(AnimationFrame()))
        save(project)
        return project
    }

    fun save(project: LocalProject) {
        val dir = File(folder, project.id).apply { mkdirs() }
        val json = JSONObject().put("schemaVersion", 1).put("id", project.id)
            .put("name", project.name).put("updated", System.currentTimeMillis())
        val frames = JSONArray()
        project.frames.forEach { frame ->
            val strokes = JSONArray()
            frame.strokes.forEach { stroke ->
                val points = JSONArray()
                stroke.points.forEach { p -> points.put(JSONObject().put("x", p.x).put("y", p.y)) }
                strokes.put(JSONObject().put("points", points).put("color", stroke.color)
                    .put("width", stroke.width))
            }
            frames.put(JSONObject().put("strokes", strokes))
        }
        json.put("frames", frames)
        val target = File(dir, "project.json")
        val temp = File(dir, "project.json.tmp")
        temp.writeText(json.toString())
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }

    fun rename(project: LocalProject, name: String): LocalProject =
        project.copy(name = name.trim().ifBlank { project.name }).also(::save)

    fun delete(project: LocalProject) { File(folder, project.id).deleteRecursively() }

    private fun read(dir: File): LocalProject? = runCatching {
        val json = JSONObject(File(dir, "project.json").readText())
        val framesJson = json.optJSONArray("frames") ?: JSONArray()
        val frames = (0 until framesJson.length()).map { i ->
            val strokeJson = framesJson.getJSONObject(i).optJSONArray("strokes") ?: JSONArray()
            val strokes = (0 until strokeJson.length()).map { j ->
                val s = strokeJson.getJSONObject(j)
                val pointsJson = s.optJSONArray("points") ?: JSONArray()
                val points = (0 until pointsJson.length()).map { k ->
                    val p = pointsJson.getJSONObject(k)
                    DrawPoint(p.optDouble("x").toFloat(), p.optDouble("y").toFloat())
                }
                DrawStroke(points, s.optInt("color", -1), s.optDouble("width", 5.0).toFloat())
            }
            AnimationFrame(strokes)
        }.ifEmpty { listOf(AnimationFrame()) }
        LocalProject(json.getString("id"), json.optString("name", "Sin título"),
            json.optLong("updated"), frames)
    }.getOrNull()
}

@Composable
private fun ArgonautasApp(store: ProjectStore) {
    var projects by remember { mutableStateOf(store.list()) }
    var active by remember { mutableStateOf<LocalProject?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("Mi proyecto") }

    if (active == null) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text("ARGONAUTAS", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF78A9FF))
            Text("Estudio creativo móvil · M1", color = Color.LightGray)
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mis proyectos", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Button(onClick = { showCreate = true }) { Text("＋ Crear") }
            }
            Spacer(Modifier.height(12.dp))
            if (projects.isEmpty()) {
                Text("Todavía no hay proyectos. Crea uno para empezar a dibujar.",
                    color = Color.LightGray, modifier = Modifier.padding(top = 24.dp))
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(projects, key = { it.id }) { project ->
                    Card(onClick = { active = project }) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(project.name, style = MaterialTheme.typography.titleMedium)
                            Text("${project.frames.size} fotograma(s)", color = Color.LightGray,
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        if (showCreate) {
            AlertDialog(onDismissRequest = { showCreate = false }, title = { Text("Nuevo proyecto") },
                text = { OutlinedTextField(value = newName, onValueChange = { newName = it },
                    label = { Text("Nombre") }, singleLine = true) },
                confirmButton = { TextButton(onClick = {
                    active = store.create(newName); projects = store.list(); showCreate = false
                }) { Text("Crear") } },
                dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancelar") } })
        }
    } else {
        val selected = active!!
        EditorScreen(selected,
            onBack = { store.save(active!!); projects = store.list(); active = null },
            onSave = { updated -> store.save(updated); active = updated; projects = store.list() },
            onRename = { project, name -> active = store.rename(project, name); projects = store.list() },
            onDelete = { project -> store.delete(project); projects = store.list(); active = null })
    }
}

@Composable
private fun EditorScreen(
    initial: LocalProject,
    onBack: () -> Unit,
    onSave: (LocalProject) -> Unit,
    onRename: (LocalProject, String) -> Unit,
    onDelete: (LocalProject) -> Unit
) {
    var project by remember(initial.id) { mutableStateOf(initial) }
    var frameIndex by remember(initial.id) { mutableIntStateOf(0) }
    var draftPoints by remember { mutableStateOf<List<DrawPoint>>(emptyList()) }
    var onionSkin by remember { mutableStateOf(true) }
    var eraser by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf(project.name) }
    val frame = project.frames.getOrElse(frameIndex) { AnimationFrame() }

    // El gesto de dibujo vive en un pointerInput que solo se reinicia al
    // cambiar de proyecto. Sin estas referencias actualizadas, el cierre
    // capturaba el `project` del primer fotograma y cada trazo nuevo
    // sobrescribia los anteriores.
    val latestProject by rememberUpdatedState(project)
    val latestFrameIndex by rememberUpdatedState(frameIndex)
    val latestEraser by rememberUpdatedState(eraser)

    fun commit(updated: LocalProject) {
        project = updated.copy(updated = System.currentTimeMillis())
        onSave(project)
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Proyectos") }
            Text(project.name, modifier = Modifier.weight(1f), maxLines = 1)
            TextButton(onClick = { renameText = project.name; showRename = true }) { Text("Renombrar") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = !eraser, onClick = { eraser = false }, label = { Text("Lápiz") })
            FilterChip(selected = eraser, onClick = { eraser = true }, label = { Text("Borrador") })
            FilterChip(selected = onionSkin, onClick = { onionSkin = !onionSkin },
                label = { Text("Piel de cebolla") })
            TextButton(onClick = {
                val updatedFrames = project.frames.toMutableList()
                updatedFrames[frameIndex] = frame.copy(strokes = frame.strokes.dropLast(1))
                commit(project.copy(frames = updatedFrames))
            }, enabled = frame.strokes.isNotEmpty()) { Text("Deshacer") }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
            .background(Color(0xFF080C16), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF293754), RoundedCornerShape(12.dp))) {
            Canvas(Modifier.fillMaxSize().padding(8.dp).pointerInput(project.id) {
                detectDragGestures(
                    onDragStart = { start -> draftPoints = listOf(DrawPoint(start.x, start.y)) },
                    onDrag = { change, _ -> draftPoints = draftPoints + DrawPoint(change.position.x, change.position.y) },
                    onDragEnd = {
                        if (draftPoints.isNotEmpty()) {
                            val current = latestProject
                            val index = latestFrameIndex
                            val currentFrame = current.frames.getOrElse(index) { AnimationFrame() }
                            val stroke = DrawStroke(draftPoints, if (latestEraser) 0xFF101827.toInt() else 0xFFFFFFFF.toInt(),
                                if (latestEraser) 22f else 5f)
                            val updatedFrames = current.frames.toMutableList()
                            updatedFrames[index] = currentFrame.copy(strokes = currentFrame.strokes + stroke)
                            commit(current.copy(frames = updatedFrames))
                        }
                        draftPoints = emptyList()
                    },
                    onDragCancel = { draftPoints = emptyList() }
                )
            }) {
                drawRect(Color(0xFF101827))
                if (onionSkin && frameIndex > 0) {
                    project.frames[frameIndex - 1].strokes.forEach { drawStroke(it, 0.20f) }
                }
                frame.strokes.forEach { drawStroke(it, 1f) }
                if (draftPoints.isNotEmpty()) drawStroke(DrawStroke(draftPoints,
                    if (eraser) 0xFF101827.toInt() else 0xFFFFFFFF.toInt(), if (eraser) 22f else 5f), 1f)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Fotograma ${frameIndex + 1} / ${project.frames.size}", fontSize = 13.sp,
                modifier = Modifier.weight(1f))
            TextButton(onClick = { if (frameIndex > 0) frameIndex-- }, enabled = frameIndex > 0) { Text("Anterior") }
            TextButton(onClick = { if (frameIndex < project.frames.lastIndex) frameIndex++ },
                enabled = frameIndex < project.frames.lastIndex) { Text("Siguiente") }
            Button(onClick = {
                val next = project.frames + AnimationFrame()
                commit(project.copy(frames = next)); frameIndex = next.lastIndex
            }) { Text("+ Frame") }
        }
        Text("M1 · Dibujo y fotogramas. Guardado local en este dispositivo.",
            color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
    }

    if (showRename) {
        AlertDialog(onDismissRequest = { showRename = false }, title = { Text("Renombrar proyecto") },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }) },
            confirmButton = { TextButton(onClick = {
                onRename(project, renameText); project = project.copy(name = renameText); showRename = false
            }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancelar") } })
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStroke(stroke: DrawStroke, alpha: Float) {
    if (stroke.points.isEmpty()) return
    val path = Path().apply {
        moveTo(stroke.points.first().x, stroke.points.first().y)
        stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
        if (stroke.points.size == 1) lineTo(stroke.points.first().x + 0.1f, stroke.points.first().y + 0.1f)
    }
    drawPath(path, Color(stroke.color).copy(alpha = alpha),
        style = Stroke(width = stroke.width, cap = StrokeCap.Round))
}

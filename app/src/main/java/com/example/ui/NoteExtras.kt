package com.example.ui

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

// --- EXTRA NOTE STRUCTURES ---
data class NoteSticker(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: String, // "image", "sketch", "voice", "file"
    val uri: String,
    var x: Float = 0.3f, // Relative percentage (0.0 to 1.0)
    var y: Float = 0.3f, // Relative percentage (0.0 to 1.0)
    var scale: Float = 1.0f,
    var rotation: Float = 0f,
    var width: Float = 150f, // in dp
    var height: Float = 150f, // in dp
    var cropShape: String = "Normal", // "Normal", "Square", "Circle", "Oval"
    var label: String = "" // Document name
)

data class NoteCheckItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isChecked: Boolean = false,
    val isCrossedOut: Boolean = false
)

data class NoteExtraData(
    val attachments: List<NoteSticker> = emptyList(),
    val checklist: List<NoteCheckItem> = emptyList()
)

// --- JSON SERIALIZATION & PARSING HELPERS ---
fun parseNoteExtraData(jsonStr: String): NoteExtraData {
    if (jsonStr.isBlank()) return NoteExtraData()
    if (!jsonStr.trim().startsWith("{")) {
        // Fallback for older legacy notes: treat raw path/base64 string as a single image/sketch sticker
        val trimmed = jsonStr.trim()
        val type = if (trimmed.startsWith("sketch://")) "sketch" else "image"
        val sticker = NoteSticker(
            type = type,
            uri = trimmed,
            x = 0.1f,
            y = 0.1f,
            width = 200f,
            height = 200f
        )
        return NoteExtraData(attachments = listOf(sticker))
    }
    return try {
        val rootObj = JSONObject(jsonStr)
        val attachments = mutableListOf<NoteSticker>()
        val checklist = mutableListOf<NoteCheckItem>()
        
        if (rootObj.has("attachments")) {
            val arr = rootObj.getJSONArray("attachments")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                attachments.add(
                    NoteSticker(
                        id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                        type = obj.optString("type", "image"),
                        uri = obj.optString("uri", ""),
                        x = obj.optDouble("x", 0.3).toFloat(),
                        y = obj.optDouble("y", 0.3).toFloat(),
                        scale = obj.optDouble("scale", 1.0).toFloat(),
                        rotation = obj.optDouble("rotation", 0.0).toFloat(),
                        width = obj.optDouble("width", 150.0).toFloat(),
                        height = obj.optDouble("height", 150.0).toFloat(),
                        cropShape = obj.optString("cropShape", "Normal"),
                        label = obj.optString("label", "")
                    )
                )
            }
        }
        
        if (rootObj.has("checklist")) {
            val arr = rootObj.getJSONArray("checklist")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                checklist.add(
                    NoteCheckItem(
                        id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                        text = obj.optString("text", ""),
                        isChecked = obj.optBoolean("isChecked", false),
                        isCrossedOut = obj.optBoolean("isCrossedOut", false)
                    )
                )
            }
        }
        
        NoteExtraData(attachments, checklist)
    } catch (e: Exception) {
        e.printStackTrace()
        NoteExtraData()
    }
}

fun serializeNoteExtraData(data: NoteExtraData): String {
    return try {
        val rootObj = JSONObject()
        val attachmentsArr = JSONArray()
        data.attachments.forEach { sticker ->
            val obj = JSONObject()
            obj.put("id", sticker.id)
            obj.put("type", sticker.type)
            obj.put("uri", sticker.uri)
            obj.put("x", sticker.x)
            obj.put("y", sticker.y)
            obj.put("scale", sticker.scale)
            obj.put("rotation", sticker.rotation)
            obj.put("width", sticker.width)
            obj.put("height", sticker.height)
            obj.put("cropShape", sticker.cropShape)
            obj.put("label", sticker.label)
            attachmentsArr.put(obj)
        }
        rootObj.put("attachments", attachmentsArr)
        
        val checklistArr = JSONArray()
        data.checklist.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("text", item.text)
            obj.put("isChecked", item.isChecked)
            obj.put("isCrossedOut", item.isCrossedOut)
            checklistArr.put(obj)
        }
        rootObj.put("checklist", checklistArr)
        
        rootObj.toString()
    } catch (e: Exception) {
        e.printStackTrace()
        ""
    }
}

// --- BEAUTIFUL LIST OF NOTE ATTACHMENTS (NON-OVERLAPPING LIST) ---
@Composable
fun NoteAttachmentsList(
    attachments: List<NoteSticker>,
    isEditing: Boolean,
    onDeleteSticker: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (attachments.isEmpty()) return
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        attachments.forEach { sticker ->
            var inlinePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
            var isPlaying by remember { mutableStateOf(false) }

            DisposableEffect(sticker.id) {
                onDispose {
                    inlinePlayer?.release()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF9F7F2)) // Cohesive elegant paper tone background
                    .border(1.dp, Color(0xFFE9E5DC), RoundedCornerShape(12.dp))
                    .clickable {
                        if (sticker.type == "file") {
                            try {
                                val fileUri = Uri.parse(sticker.uri)
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(fileUri, "*/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Open file attachment"))
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (sticker.type) {
                        "image" -> {
                            Image(
                                painter = rememberAsyncImagePainter(model = sticker.uri),
                                contentDescription = "Image Attachment",
                                contentScale = ContentScale.Fit, // Always Fit to avoid cropping!
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        "sketch" -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                            ) {
                                SketchViewer(
                                    sketchStr = sticker.uri,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        "voice" -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isPlaying) {
                                            inlinePlayer?.pause()
                                            isPlaying = false
                                        } else {
                                            try {
                                                if (inlinePlayer == null) {
                                                    inlinePlayer = MediaPlayer().apply {
                                                        setDataSource(sticker.uri)
                                                        prepare()
                                                    }
                                                }
                                                inlinePlayer?.start()
                                                isPlaying = true
                                                inlinePlayer?.setOnCompletionListener {
                                                    isPlaying = false
                                                }
                                            } catch (e: Exception) {
                                                e.printStackTrace()
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play Audio",
                                        tint = Color(0xFFC71585),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "🎙️ Voice Memo Attachment",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFFC71585)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    // Elegant real-time voice memo waveform representation
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val waveHeights = listOf(4, 12, 6, 16, 5, 14, 8, 4, 10, 6, 12, 8, 14, 5, 10, 6, 12)
                                        waveHeights.forEach { h ->
                                            Box(
                                                modifier = Modifier
                                                    .width(2.5.dp)
                                                    .height(h.dp)
                                                    .clip(RoundedCornerShape(1.dp))
                                                    .background(if (isPlaying) Color(0xFFE91E63) else Color.LightGray)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        "file" -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.InsertDriveFile,
                                    contentDescription = "File Icon",
                                    tint = Color(0xFF4682B4),
                                    modifier = Modifier.size(32.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sticker.label.ifEmpty { "Attached File" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF1C39BB),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Tap to open or share file",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }

                // Elegant close circle on top right for deleting attachment in edit mode
                if (isEditing) {
                    IconButton(
                        onClick = { onDeleteSticker(sticker.id) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(24.dp)
                            .background(Color.White.copy(alpha = 0.85f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Remove File Attachment",
                            tint = Color.Red,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

// --- MINIMAL DOCKED CHECKLIST WITH THE AUTHENTIC COZY LOOK ---
@Composable
fun DockedChecklistComponent(
    checklist: List<NoteCheckItem>,
    isEditing: Boolean,
    onUpdateChecklist: (List<NoteCheckItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (checklist.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        checklist.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Circular checkbox target (48dp inclusive clickable bounds inside row)
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (item.isChecked) Color(0xFFE8F5E9) else Color.Transparent)
                        .border(
                            1.5.dp,
                            if (item.isChecked) Color(0xFF4CAF50) else Color(0xFFC2BEB5),
                            CircleShape
                        )
                        .clickable {
                            val updatedList = checklist.map {
                                if (it.id == item.id) it.copy(isChecked = !item.isChecked, isCrossedOut = false) else it
                            }
                            onUpdateChecklist(updatedList)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isChecked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Checked task",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (item.isCrossedOut) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Crossed task",
                            tint = Color.Red,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Description field - live inline editor if editable, or clean static text with appropriate strikethrough styling
                if (isEditing) {
                    BasicTextField(
                        value = item.text,
                        onValueChange = { newText ->
                            val updatedList = checklist.map {
                                if (it.id == item.id) it.copy(text = newText) else it
                            }
                            onUpdateChecklist(updatedList)
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            color = when {
                                item.isChecked -> Color.LightGray
                                item.isCrossedOut -> Color.Red.copy(alpha = 0.5f)
                                else -> Color(0xFF2E2D2B)
                            },
                            textDecoration = when {
                                item.isChecked || item.isCrossedOut -> TextDecoration.LineThrough
                                else -> TextDecoration.None
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        text = item.text,
                        fontSize = 15.sp,
                        color = when {
                            item.isChecked -> Color.LightGray
                            item.isCrossedOut -> Color.Red.copy(alpha = 0.5f)
                            else -> Color(0xFF2E2D2B)
                        },
                        textDecoration = when {
                            item.isChecked || item.isCrossedOut -> TextDecoration.LineThrough
                            else -> TextDecoration.None
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isEditing) {
                    // Mark crossed out toggler system
                    IconButton(
                        onClick = {
                            val updatedList = checklist.map {
                                if (it.id == item.id) it.copy(isCrossedOut = !item.isCrossedOut, isChecked = false) else it
                            }
                            onUpdateChecklist(updatedList)
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cross Out",
                            tint = if (item.isCrossedOut) Color.Red else Color.LightGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Delete checkbox row trash icon
                    IconButton(
                        onClick = {
                            val updatedList = checklist.filterNot { it.id == item.id }
                            onUpdateChecklist(updatedList)
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete checkbox item",
                            tint = Color.Gray.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

// Helper to query actual filename from Uri nicely
fun getFileName(context: Context, uri: Uri): String {
    return try {
        var name: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (index != -1) {
                        name = cursor.getString(index)
                    }
                }
            }
        }
        if (name == null) {
            val path = uri.path
            name = path?.substringAfterLast('/') ?: uri.lastPathSegment
        }
        name ?: "Document"
    } catch (e: Exception) {
        "Document"
    }
}


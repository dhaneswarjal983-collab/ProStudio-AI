package com.dhanesh.prostudiopro

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.Canvas as AndroidCanvas
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

private val Ink = Color(0xFF101114)
private val SurfaceDark = Color(0xFF1B1D22)
private val SurfaceRaised = Color(0xFF252830)
private val Accent = Color(0xFFD5F36A)
private val SecondaryText = Color(0xFFA7ABB4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(16, 17, 20)
        window.navigationBarColor = android.graphics.Color.rgb(16, 17, 20)
        setContent { StudioApp() }
    }
}

private enum class StudioTab(val label: String) {
    HOME("Home"), LIBRARY("Library"), EDIT("Edit"), PROJECTS("Projects"), PRESETS("Looks"), PROFILE("Profile")
}

private data class Adjustments(
    val exposure: Float = 0f,
    val contrast: Float = 1f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val whites: Float = 0f,
    val blacks: Float = 0f,
    val toneShadows: Float = 0f,
    val toneMidtones: Float = 0f,
    val toneHighlights: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val saturation: Float = 1f,
    val vibrance: Float = 0f,
    val clarity: Float = 0f,
    val dehaze: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f,
    val sharpening: Float = 0f,
    val noiseReduction: Float = 0f,
    val shadowTintHue: Float = 220f,
    val shadowTintAmount: Float = 0f,
    val highlightTintHue: Float = 45f,
    val highlightTintAmount: Float = 0f,
    val midtoneTintHue: Float = 35f,
    val midtoneTintAmount: Float = 0f,
    val colorGradeBalance: Float = 0f,
    val rotation: Int = 0,
    val rotationFine: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropRatio: Float = 0f,
    val cropOffsetX: Float = 0f,
    val cropOffsetY: Float = 0f,
    val perspectiveHorizontal: Float = 0f,
    val perspectiveVertical: Float = 0f,
    val colorMixer: List<ColorMix> = List(8) { ColorMix() },
    val gradientMaskEnabled: Boolean = false,
    val gradientMaskCenterX: Float = 0f,
    val gradientMaskCenterY: Float = 0f,
    val gradientMaskAngle: Float = 0f,
    val gradientMaskFeather: Float = 0.55f,
    val gradientMaskExposure: Float = 0f,
    val radialMaskEnabled: Boolean = false,
    val radialMaskCenterX: Float = 0f,
    val radialMaskCenterY: Float = 0f,
    val radialMaskRadius: Float = 0.35f,
    val radialMaskFeather: Float = 0.5f,
    val radialMaskExposure: Float = 0f,
    val brushMaskEnabled: Boolean = false,
    val brushExposure: Float = 0f,
    val brushSize: Float = 0.045f,
    val brushFeather: Float = 0.45f,
    val brushStrokes: List<BrushStroke> = emptyList(),
    val spotRemovalRadius: Float = 0.028f,
    val spotRemovalEnabled: Boolean = false,
    val spotRepairs: List<SpotRepair> = emptyList()
)

private data class BrushPoint(val x: Float, val y: Float)
private data class BrushStroke(val points: List<BrushPoint>, val size: Float, val feather: Float, val erase: Boolean = false)
private data class SpotRepair(val x: Float, val y: Float, val radius: Float, val sourceOffsetX: Float, val sourceOffsetY: Float)

private data class ColorMix(
    val hue: Float = 0f,
    val saturation: Float = 0f,
    val luminance: Float = 0f
)

private data class Look(val name: String, val values: Adjustments)
private data class SavedProject(val id: String, val name: String, val uri: Uri, val values: Adjustments, val updatedAt: Long)

private val looks = listOf(
    Look("Original", Adjustments()),
    Look("Soft Light", Adjustments(exposure = .25f, contrast = .92f, highlights = -.18f, shadows = .22f, saturation = 1.04f)),
    Look("Golden Hour", Adjustments(exposure = .12f, temperature = .32f, tint = .06f, saturation = 1.12f, vibrance = .18f)),
    Look("Cinematic", Adjustments(contrast = 1.22f, highlights = -.25f, shadows = -.08f, temperature = -.12f, saturation = .88f, dehaze = .12f, vignette = .2f)),
    Look("Matte", Adjustments(contrast = .86f, blacks = .18f, highlights = -.16f, saturation = .9f, grain = .12f)),
    Look("Mono", Adjustments(saturation = 0f, contrast = 1.12f))
)

@Composable
private fun StudioApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(StudioTab.HOME) }
    val restoredSession = remember(context) { loadEditingSession(context) }
    var selectedUri by remember { mutableStateOf<Uri?>(restoredSession?.first) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var savedCount by remember { mutableIntStateOf(0) }
    var projectRevision by remember { mutableIntStateOf(0) }
    var pendingLook by remember { mutableStateOf(restoredSession?.second ?: Adjustments()) }
    var savedProjects by remember(context) { mutableStateOf(loadSavedProjects(context)) }
    LaunchedEffect(selectedUri) {
        val uri = selectedUri
        if (uri != null && selectedBitmap == null) {
            val restored = withContext(Dispatchers.IO) {
                decodePhotoBitmap(context, uri)
            }
            if (selectedUri == uri) selectedBitmap = restored
        }
    }
    var customLooks by remember(context) { mutableStateOf(loadCustomLooks(context)) }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = SurfaceDark, primary = Accent,
        onPrimary = Ink, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = SurfaceDark, contentColor = Color.White) {
                    StudioTab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item },
                            icon = { Text(item.label.take(1), fontWeight = FontWeight.Bold) },
                            label = { Text(item.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent, selectedTextColor = Accent,
                                indicatorColor = SurfaceRaised, unselectedIconColor = SecondaryText,
                                unselectedTextColor = SecondaryText
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    StudioTab.HOME -> HomeScreen(
                        hasPhoto = selectedBitmap != null,
                        onOpen = { tab = StudioTab.EDIT },
                        onPick = { tab = StudioTab.LIBRARY }
                    )
                    StudioTab.LIBRARY -> LibraryScreen(
                        selectedUri = selectedUri,
                        onSelected = { uri, bitmap ->
                            try { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
                            selectedUri = uri
                            selectedBitmap = bitmap
                            persistEditingSession(context, uri, pendingLook)
                            tab = StudioTab.EDIT
                        }
                    )
                    StudioTab.EDIT -> EditorScreen(
                        source = selectedBitmap,
                        sourceUri = selectedUri,
                        initialValues = pendingLook,
                        sessionKey = projectRevision,
                        onPick = { tab = StudioTab.LIBRARY },
                        onSaved = { savedCount++ },
                        onAdjustmentsChange = { values ->
                            pendingLook = values
                            selectedUri?.let { persistEditingSession(context, it, values) }
                        },
                        onSaveLook = { values ->
                            val updated = customLooks + Look("My Look ${customLooks.size + 1}", values)
                            customLooks = updated
                            persistCustomLooks(context, updated)
                        }
                    )
                    StudioTab.PROJECTS -> ProjectsScreen(
                        projects = savedProjects,
                        hasCurrentPhoto = selectedUri != null,
                        onSaveCurrent = {
                            selectedUri?.let { uri ->
                                val sourceName = queryImageSourceDetails(context, uri).first?.substringBeforeLast(".")?.takeIf { it.isNotBlank() } ?: "Photo"
                                val project = SavedProject(
                                    id = java.util.UUID.randomUUID().toString(),
                                    name = "$sourceName ${savedProjects.size + 1}",
                                    uri = uri,
                                    values = pendingLook,
                                    updatedAt = System.currentTimeMillis()
                                )
                                val updated = listOf(project) + savedProjects
                                savedProjects = updated
                                persistSavedProjects(context, updated)
                            }
                        },
                        onOpen = { project ->
                            if (selectedUri != project.uri) {
                                selectedUri = project.uri
                                selectedBitmap = null
                            }
                            projectRevision++
                            pendingLook = project.values
                            persistEditingSession(context, project.uri, project.values)
                            tab = StudioTab.EDIT
                        },
                        onDelete = { project ->
                            val updated = savedProjects.filterNot { it.id == project.id }
                            savedProjects = updated
                            persistSavedProjects(context, updated)
                        },
                        onRename = { project, newName ->
                            val updated = savedProjects.map {
                                if (it.id == project.id) it.copy(name = newName, updatedAt = System.currentTimeMillis()) else it
                            }
                            savedProjects = updated
                            persistSavedProjects(context, updated)
                        }
                    )
                    StudioTab.PRESETS -> LooksScreen(
                        customLooks = customLooks,
                        onApply = { look -> pendingLook = look.values; tab = if (selectedBitmap != null) StudioTab.EDIT else StudioTab.LIBRARY },
                        onDelete = { look ->
                            val updated = customLooks.filterNot { it === look }
                            customLooks = updated
                            persistCustomLooks(context, updated)
                        }
                    )
                    StudioTab.PROFILE -> ProfileScreen(savedCount)
                }
            }
        }
    }
}

@Composable
private fun Page(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        content = content
    )
}

@Composable
private fun BrandHeader(kicker: String = "PRO PHOTO STUDIO") {
    Row(
        Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("LUMEN", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text(kicker, color = SecondaryText, fontSize = 9.sp, letterSpacing = 2.sp)
        }
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Accent), contentAlignment = Alignment.Center) {
            Text("L", color = Ink, fontWeight = FontWeight.Black, fontSize = 23.sp)
        }
    }
}

@Composable
private fun HomeScreen(hasPhoto: Boolean, onOpen: () -> Unit, onPick: () -> Unit) {
    Page {
        BrandHeader("CREATIVE PHOTO WORKSPACE")
        Text("Your photos.\nYour vision.", color = Color.White, fontSize = 34.sp, lineHeight = 39.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("A powerful mobile editing workspace, built to grow with your creativity.", color = SecondaryText, fontSize = 14.sp)
        Spacer(Modifier.height(26.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                .background(SurfaceRaised).padding(22.dp)
        ) {
            Text("THE CREATIVE EDIT", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Text(if (hasPhoto) "Continue your edit" else "Start with a photo", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Light, color and detail controls in one focused editor.", color = SecondaryText, fontSize = 13.sp)
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = if (hasPhoto) onOpen else onPick,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                shape = RoundedCornerShape(15.dp)
            ) { Text(if (hasPhoto) "CONTINUE EDITING" else "CHOOSE A PHOTO", color = Ink, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(26.dp))
        Text("YOUR TOOLKIT", color = SecondaryText, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureTile("01", "Light", "Exposure & tone", Modifier.weight(1f))
            FeatureTile("02", "Color", "Temperature & mix", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureTile("03", "Effects", "Clarity & grain", Modifier.weight(1f))
            FeatureTile("04", "Looks", "Creative presets", Modifier.weight(1f))
        }
        Spacer(Modifier.height(28.dp))
        Text("Designed as an original editing app. Feature availability will expand as each audited workflow is implemented and tested.", color = SecondaryText, fontSize = 11.sp)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FeatureTile(number: String, title: String, detail: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(SurfaceDark).padding(15.dp)) {
        Text(number, color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(detail, color = SecondaryText, fontSize = 10.sp)
    }
}

@Composable
private fun LibraryScreen(selectedUri: Uri?, onSelected: (Uri, Bitmap) -> Unit) {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            loading = true
            error = ""
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    decodePhotoBitmap(context, uri)
                }
                loading = false
                if (bitmap != null) onSelected(uri, bitmap) else error = "Photo load nahi hui. Dusri image select karein."
            }
        }
    }
    Page {
        BrandHeader("PHOTO LIBRARY")
        Text("Bring a photo into your workspace.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("Photos are selected using Android's system photo picker. The original file is not changed.", color = SecondaryText, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Accent),
            shape = RoundedCornerShape(15.dp)
        ) { Text(if (loading) "LOADING PHOTO..." else "SELECT FROM DEVICE", color = Ink, fontWeight = FontWeight.Bold) }
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF8B8B), modifier = Modifier.padding(top = 12.dp))
        if (selectedUri != null) Text("A photo is loaded in the editor.", color = Accent, modifier = Modifier.padding(top = 18.dp))
        Spacer(Modifier.height(30.dp))
        Text("SUPPORTED WORKFLOW", color = SecondaryText, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(10.dp))
        Text("Select → Edit → Compare → Export", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EditorScreen(source: Bitmap?, sourceUri: Uri?, initialValues: Adjustments, sessionKey: Int, onPick: () -> Unit, onSaved: () -> Unit, onAdjustmentsChange: (Adjustments) -> Unit, onSaveLook: (Adjustments) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sourceDetails = remember(sourceUri) { sourceUri?.let { queryImageSourceDetails(context, it) } }
    val exifDetails = remember(sourceUri) { sourceUri?.let { queryImageExifDetails(context, it) } ?: emptyList() }
    var values by remember(source, sessionKey) { mutableStateOf(initialValues) }
    var rendered by remember { mutableStateOf<Bitmap?>(null) }
    DisposableEffect(rendered, source) {
        val previewBitmap = rendered
        onDispose {
            previewBitmap?.takeIf { it !== source && !it.isRecycled }?.recycle()
        }
    }
    var busy by remember { mutableStateOf(false) }
    var previewError by remember { mutableStateOf(false) }
    var showOriginal by remember { mutableStateOf(false) }
    var whiteBalancePicker by remember { mutableStateOf(false) }
    var clippingWarning by remember { mutableStateOf(false) }
    var compositionGuide by remember { mutableIntStateOf(0) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    val exportPreferences = remember(context) {
        context.getSharedPreferences(EXPORT_SETTINGS_PREFS, android.content.Context.MODE_PRIVATE)
    }
    var exportFormat by remember(context) { mutableStateOf(exportPreferences.getString("format", "JPEG") ?: "JPEG") }
    var exportQuality by remember(context) { mutableFloatStateOf(exportPreferences.getInt("quality", 96).toFloat().coerceIn(70f, 100f)) }
    var exportSize by remember(context) { mutableStateOf(exportPreferences.getString("size", "Original") ?: "Original") }
    var watermarkEnabled by remember(context) { mutableStateOf(exportPreferences.getBoolean("watermark_enabled", false)) }
    var preserveCameraMetadata by remember(context) { mutableStateOf(exportPreferences.getBoolean("preserve_metadata", false)) }
    var exportFileName by remember(context) { mutableStateOf(exportPreferences.getString("file_name", "Lumen_Edit") ?: "Lumen_Edit") }
    var watermarkText by remember(context) { mutableStateOf(exportPreferences.getString("watermark_text", "Lumen Studio") ?: "Lumen Studio") }
    var notice by remember { mutableStateOf("") }
    val batchPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { selectedUris ->
        if (selectedUris.isNotEmpty() && !busy) {
            val batchValues = values
            val batchFormat = exportFormat
            val batchQuality = exportQuality.roundToInt()
            val batchSize = exportSize
            val batchWatermarkEnabled = watermarkEnabled
            val batchWatermarkText = watermarkText
            val batchPreserveMetadata = preserveCameraMetadata
            scope.launch {
                busy = true
                notice = "Preparing batch export..."
                var exportedCount = 0
                var failedCount = 0
                val batchStartedAt = System.currentTimeMillis()
                val maxDimension = when (batchSize) {
                    "2048 px" -> 2048
                    "1600 px" -> 1600
                    "1200 px" -> 1200
                    else -> Int.MAX_VALUE
                }
                try {
                    for ((index, uri) in selectedUris.withIndex()) {
                        var originalBitmap: Bitmap? = null
                        var renderedOutput: Bitmap? = null
                        var exportBitmap: Bitmap? = null
                        try {
                            originalBitmap = withContext(Dispatchers.IO) {
                                decodePhotoBitmap(context, uri)
                            }
                            if (originalBitmap == null) {
                                failedCount++
                            } else {
                                renderedOutput = withContext(Dispatchers.Default) {
                                    renderPhoto(originalBitmap!!, batchValues, maxDimension)
                                }
                                exportBitmap = if (batchWatermarkEnabled && batchWatermarkText.isNotBlank()) {
                                    withContext(Dispatchers.Default) {
                                        applyWatermark(renderedOutput!!, batchWatermarkText)
                                    }
                                } else renderedOutput
                                val sourceName = withContext(Dispatchers.IO) {
                                    queryImageSourceDetails(context, uri).first
                                        ?.substringBeforeLast(".")
                                        ?.takeIf { it.isNotBlank() }
                                        ?: "Photo_${index + 1}"
                                }
                                val uniqueBatchName = "Batch_${batchStartedAt}_${index + 1}_${sourceName}_edited"
                                val saved = withContext(Dispatchers.IO) {
                                    savePhoto(
                                        context,
                                        exportBitmap!!,
                                        batchFormat,
                                        batchQuality,
                                        uri,
                                        batchPreserveMetadata,
                                        uniqueBatchName
                                    )
                                }
                                if (saved) exportedCount++ else failedCount++
                            }
                        } catch (_: OutOfMemoryError) {
                            failedCount++
                        } catch (_: Exception) {
                            failedCount++
                        } finally {
                            exportBitmap?.takeIf { it !== originalBitmap && !it.isRecycled }?.recycle()
                            renderedOutput?.takeIf { it !== originalBitmap && it !== exportBitmap && !it.isRecycled }?.recycle()
                            originalBitmap?.takeIf { !it.isRecycled }?.recycle()
                        }
                        notice = "Batch export: ${index + 1}/${selectedUris.size} processed"
                    }
                } finally {
                    busy = false
                }
                repeat(exportedCount) { onSaved() }
                notice = "Batch complete: $exportedCount exported, $failedCount failed."
            }
        }
    }
    var undo by remember(source, sessionKey) { mutableStateOf(listOf(initialValues)) }
    var undoIndex by remember(source, sessionKey) { mutableIntStateOf(0) }
    val latestValues by rememberUpdatedState(values)
    var activeBrushPoints by remember { mutableStateOf(emptyList<BrushPoint>()) }
    var brushEraseMode by remember { mutableStateOf(false) }

    fun update(next: Adjustments) {
        undo = (undo.take(undoIndex + 1) + next).takeLast(30)
        undoIndex = undo.lastIndex
        values = next
    }

    LaunchedEffect(values) { onAdjustmentsChange(values) }

    LaunchedEffect(exportFormat, exportQuality, exportSize, watermarkEnabled, preserveCameraMetadata, exportFileName, watermarkText) {
        exportPreferences.edit()
            .putString("format", exportFormat)
            .putInt("quality", exportQuality.roundToInt().coerceIn(70, 100))
            .putString("size", exportSize)
            .putBoolean("watermark_enabled", watermarkEnabled)
            .putBoolean("preserve_metadata", preserveCameraMetadata)
            .putString("file_name", exportFileName)
            .putString("watermark_text", watermarkText)
            .apply()
    }

    LaunchedEffect(source, values) {
        delay(120)
        if (source == null) {
            rendered = null
            previewError = false
            busy = false
        } else {
            busy = true
            previewError = false
            try {
                rendered = withContext(Dispatchers.Default) { renderPhoto(source, values, 1500) }
            } catch (_: OutOfMemoryError) {
                rendered = null
                previewError = true
            } catch (_: Exception) {
                rendered = null
                previewError = true
            } finally {
                busy = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            BrandHeader("PHOTO EDITOR")
            if (previewError) {
                Text("Preview could not be rendered. Try selecting the photo again.", color = Color(0xFFFF8B8B), fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
            if (source == null) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(SurfaceDark).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Your editing canvas", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Choose a photo to begin editing.", color = SecondaryText)
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = onPick, colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                        Text("CHOOSE PHOTO", color = Ink, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Box(
                    Modifier.fillMaxWidth().height(310.dp).clip(RoundedCornerShape(20.dp)).background(SurfaceRaised)
                        .onSizeChanged { previewSize = it }
                        .pointerInput(whiteBalancePicker, source, previewSize, values) {
                            if (whiteBalancePicker && source != null) {
                                detectTapGestures { tap ->
                                    val boxW = previewSize.width.toFloat()
                                    val boxH = previewSize.height.toFloat()
                                    val scale = minOf(boxW / source.width, boxH / source.height)
                                    val imageW = source.width * scale
                                    val imageH = source.height * scale
                                    val left = (boxW - imageW) / 2f
                                    val top = (boxH - imageH) / 2f
                                    val imageX = ((tap.x - left) / scale).toInt()
                                    val imageY = ((tap.y - top) / scale).toInt()
                                    if (imageX in 0 until source.width && imageY in 0 until source.height) {
                                        val sampled = sampleWhiteBalance(source, imageX, imageY)
                                        update(values.copy(
                                            temperature = (values.temperature + sampled.first).coerceIn(-1f, 1f),
                                            tint = (values.tint + sampled.second).coerceIn(-1f, 1f)
                                        ))
                                        whiteBalancePicker = false
                                        notice = "White balance sampled from selected point."
                                    } else {
                                        notice = "Photo ke andar kisi neutral ya white area par tap karein."
                                    }
                                }
                            }
                        }
                        .pointerInput(values.spotRemovalEnabled, whiteBalancePicker, values.brushMaskEnabled, source, previewSize, rendered) {
                            if (values.spotRemovalEnabled && !whiteBalancePicker && !values.brushMaskEnabled && source != null) {
                                detectTapGestures { tap ->
                                    val preview = rendered ?: source
                                    val boxW = previewSize.width.toFloat(); val boxH = previewSize.height.toFloat()
                                    val fit = minOf(boxW / preview.width, boxH / preview.height)
                                    val imageW = preview.width * fit; val imageH = preview.height * fit
                                    val left = (boxW - imageW) / 2f; val top = (boxH - imageH) / 2f
                                    val rawX = (tap.x - left) / imageW
                                    val rawY = (tap.y - top) / imageH
                                    if (rawX !in 0f..1f || rawY !in 0f..1f) return@detectTapGestures
                                    val nx = rawX
                                    val ny = rawY
                                    val radius = latestValues.spotRemovalRadius
                                    val offset = radius * 2.8f
                                    val sourceX = if (nx + offset <= 1f) nx + offset else (nx - offset).coerceAtLeast(0f)
                                    update(latestValues.copy(spotRepairs = (latestValues.spotRepairs + SpotRepair(nx, ny, radius, sourceX - nx, 0f)).takeLast(40)))
                                }
                            }
                        }
                        .pointerInput(values.brushMaskEnabled, values.brushSize, values.brushFeather, whiteBalancePicker, source, previewSize, rendered, brushEraseMode) {
                        if (values.brushMaskEnabled && !whiteBalancePicker && source != null) {
                            fun mapBrushPoint(position: Offset): BrushPoint? {
                                val preview = rendered ?: source
                                val boxW = previewSize.width.toFloat()
                                val boxH = previewSize.height.toFloat()
                                if (boxW <= 0f || boxH <= 0f) return null
                                val fit = minOf(boxW / preview.width, boxH / preview.height)
                                val imageW = preview.width * fit
                                val imageH = preview.height * fit
                                val left = (boxW - imageW) / 2f
                                val top = (boxH - imageH) / 2f
                                val nx = (position.x - left) / imageW
                                val ny = (position.y - top) / imageH
                                return if (nx in 0f..1f && ny in 0f..1f) BrushPoint(nx, ny) else null
                            }
                            detectDragGestures(
                                onDragStart = { position ->
                                    activeBrushPoints = listOfNotNull(mapBrushPoint(position))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val point = mapBrushPoint(change.position)
                                    if (point != null && activeBrushPoints.size < 300) {
                                        val last = activeBrushPoints.lastOrNull()
                                        if (last == null || kotlin.math.hypot(
                                                (point.x - last.x).toDouble(),
                                                (point.y - last.y).toDouble()
                                            ) >= 0.0015) {
                                            activeBrushPoints = activeBrushPoints + point
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (activeBrushPoints.isNotEmpty()) {
                                        update(latestValues.copy(
                                            brushStrokes = (latestValues.brushStrokes + BrushStroke(
                                                activeBrushPoints,
                                                latestValues.brushSize,
                                                latestValues.brushFeather,
                                                brushEraseMode
                                             )).takeLast(40)
                                        ))
                                    }
                                    activeBrushPoints = emptyList()
                                },
                                onDragCancel = { activeBrushPoints = emptyList() }
                            )
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    val image = if (showOriginal) source else rendered
                    if (image != null) Image(
                        bitmap = image.asImageBitmap(),
                        contentDescription = "Edited photo preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    if (values.brushMaskEnabled && image != null) {
                        Canvas(Modifier.fillMaxSize()) {
                            val fit = minOf(size.width / image.width, size.height / image.height)
                            val drawnWidth = image.width * fit
                            val drawnHeight = image.height * fit
                            val left = (size.width - drawnWidth) / 2f
                            val top = (size.height - drawnHeight) / 2f
                            val brushWidth = (values.brushSize * minOf(drawnWidth, drawnHeight)).coerceAtLeast(2f)
                            (values.brushStrokes.map { Triple(it.points, it.size, it.erase) } + listOf(Triple(activeBrushPoints, values.brushSize, brushEraseMode))).forEach { (points, sizeFraction, erase) ->
                                val strokeWidth = (sizeFraction * minOf(drawnWidth, drawnHeight)).coerceAtLeast(2f)
                                val overlayColor = (if (erase) Color(0xFFFF8A65) else Color(0xFFD5F36A)).copy(alpha = .72f)
                                if (points.size == 1) {
                                    drawCircle(overlayColor, strokeWidth / 2f,
                                        Offset(left + points[0].x * drawnWidth, top + points[0].y * drawnHeight))
                                } else if (points.size > 1) {
                                    val path = Path().apply {
                                        moveTo(left + points.first().x * drawnWidth, top + points.first().y * drawnHeight)
                                        points.drop(1).forEach { lineTo(left + it.x * drawnWidth, top + it.y * drawnHeight) }
                                    }
                                    drawPath(path, overlayColor, style = Stroke(width = strokeWidth))
                                }
                            }
                        }
                    }
                    if (compositionGuide != 0 && image != null) {
                        Canvas(Modifier.fillMaxSize()) {
                            val fit = minOf(size.width / image.width, size.height / image.height)
                            val drawnWidth = image.width * fit
                            val drawnHeight = image.height * fit
                            val left = (size.width - drawnWidth) / 2f
                            val top = (size.height - drawnHeight) / 2f
                            val right = left + drawnWidth
                            val bottom = top + drawnHeight
                            val centerX = (left + right) / 2f
                            val centerY = (top + bottom) / 2f
                            val guideColor = Color.White.copy(alpha = .68f)
                            val stroke = 1.dp.toPx()
                            when (compositionGuide) {
                                1 -> {
                                    for (division in 1..2) {
                                        val x = left + drawnWidth * division / 3f
                                        val y = top + drawnHeight * division / 3f
                                        drawLine(guideColor, Offset(x, top), Offset(x, bottom), strokeWidth = stroke)
                                        drawLine(guideColor, Offset(left, y), Offset(right, y), strokeWidth = stroke)
                                    }
                                }
                                2 -> {
                                    drawLine(guideColor, Offset(centerX, top), Offset(centerX, bottom), strokeWidth = stroke)
                                    drawLine(guideColor, Offset(left, centerY), Offset(right, centerY), strokeWidth = stroke)
                                }
                                3 -> {
                                    drawLine(guideColor, Offset(left, top), Offset(right, bottom), strokeWidth = stroke)
                                    drawLine(guideColor, Offset(right, top), Offset(left, bottom), strokeWidth = stroke)
                                }
                                4 -> {
                                    val golden = .382f
                                    for (fraction in listOf(golden, 1f - golden)) {
                                        val x = left + drawnWidth * fraction
                                        val y = top + drawnHeight * fraction
                                        drawLine(guideColor, Offset(x, top), Offset(x, bottom), strokeWidth = stroke)
                                        drawLine(guideColor, Offset(left, y), Offset(right, y), strokeWidth = stroke)
                                    }
                                }
                                5 -> {
                                    for (division in 1..3) {
                                        val x = left + drawnWidth * division / 4f
                                        val y = top + drawnHeight * division / 4f
                                        drawLine(guideColor, Offset(x, top), Offset(x, bottom), strokeWidth = stroke)
                                        drawLine(guideColor, Offset(left, y), Offset(right, y), strokeWidth = stroke)
                                    }
                                }
                            }
                        }
                    }
                    if (clippingWarning && image != null) {
                        val markers = remember(image, clippingWarning) { sampleClippingMarkers(image) }
                        Canvas(Modifier.fillMaxSize()) {
                            val fit = minOf(size.width / image.width, size.height / image.height)
                            val drawnWidth = image.width * fit
                            val drawnHeight = image.height * fit
                            val left = (size.width - drawnWidth) / 2f
                            val top = (size.height - drawnHeight) / 2f
                            val radius = (size.minDimension * .006f).coerceIn(2.5f, 5f)
                            markers.forEach { marker ->
                                drawCircle(
                                    color = if (marker.highlight) Color(0xFFFF5364).copy(alpha = .82f) else Color(0xFF55B9FF).copy(alpha = .82f),
                                    radius = radius,
                                    center = Offset(left + marker.x * drawnWidth, top + marker.y * drawnHeight)
                                )
                            }
                        }
                    }
                    if (whiteBalancePicker) {
                        Text("TAP A NEUTRAL OR WHITE AREA", color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp).clip(RoundedCornerShape(9.dp)).background(Accent).padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                    if (busy) CircularProgressIndicator(color = Accent, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(22.dp), strokeWidth = 2.dp)
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)
                        .clip(RoundedCornerShape(14.dp)).background(SurfaceDark).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SOURCE IMAGE", color = Accent, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                        Text(sourceDetails?.first ?: "Picked photo", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("${source.width} × ${source.height} px", color = SecondaryText, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("RESOLUTION", color = SecondaryText, fontSize = 9.sp, letterSpacing = 1.sp)
                        Text(String.format("%.1f MP", source.width.toLong() * source.height.toLong() / 1_000_000f), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        sourceDetails?.second?.let { size -> Text(formatImageFileSize(size), color = SecondaryText, fontSize = 10.sp) }
                    }
                }
                if (exifDetails.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceDark).padding(12.dp)) {
                        Text("CAPTURE METADATA", color = Accent, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                        exifDetails.forEach { (label, value) ->
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label, color = SecondaryText, fontSize = 11.sp)
                                Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
                if (rendered != null && !showOriginal) {
                    val colorAnalysis = remember(rendered) { samplePhotoColorAnalysis(rendered!!) }
                    val levels = colorAnalysis.channelLevels
                    val histogram = colorAnalysis.histogram
                    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                        Text("RGB HISTOGRAM", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Canvas(Modifier.fillMaxWidth().height(74.dp).padding(top = 7.dp, bottom = 5.dp)) {
                            val maxBin = (histogram.maxOfOrNull { it.maxOrNull() ?: 0 } ?: 0)
                                .coerceAtLeast(1).toFloat()
                            val slot = size.width / histogram[0].size
                            val channelColors = listOf(
                                Color(0xBFFF5C5C), Color(0xBF62D98B), Color(0xBF659BFF)
                            )
                            histogram.forEachIndexed { channel, bins ->
                                bins.forEachIndexed { index, count ->
                                    val barHeight = (count / maxBin) * size.height
                                    val x = index * slot
                                    drawLine(
                                        color = channelColors[channel],
                                        start = Offset(x + slot * .5f, size.height),
                                        end = Offset(x + slot * .5f, size.height - barHeight),
                                        strokeWidth = (slot * .72f).coerceAtLeast(1f)
                                    )
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("SHADOWS", color = SecondaryText, fontSize = 8.sp)
                            Text("MIDTONES", color = SecondaryText, fontSize = 8.sp)
                            Text("HIGHLIGHTS", color = SecondaryText, fontSize = 8.sp)
                        }
                        Text("LUMINANCE HISTOGRAM", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                        Canvas(Modifier.fillMaxWidth().height(48.dp).padding(top = 5.dp, bottom = 3.dp)) {
                            val bins = colorAnalysis.luminanceHistogram
                            val maxBin = (bins.maxOrNull() ?: 0).coerceAtLeast(1).toFloat()
                            val slot = size.width / bins.size
                            bins.forEachIndexed { index, count ->
                                val barHeight = count / maxBin * size.height
                                val x = index * slot
                                drawLine(
                                    color = Color(0xFFD5F36A).copy(alpha = .82f),
                                    start = Offset(x + slot * .5f, size.height),
                                    end = Offset(x + slot * .5f, size.height - barHeight),
                                    strokeWidth = (slot * .72f).coerceAtLeast(1f)
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("DARK", color = SecondaryText, fontSize = 8.sp)
                            Text("MID", color = SecondaryText, fontSize = 8.sp)
                            Text("BRIGHT", color = SecondaryText, fontSize = 8.sp)
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("SHADOW CLIPPING", color = SecondaryText, fontSize = 8.sp)
                                Text(String.format("%.2f%%", colorAnalysis.shadowClippingPercent), color = Color(0xFF55B9FF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("HIGHLIGHT CLIPPING", color = SecondaryText, fontSize = 8.sp)
                                Text(String.format("%.2f%%", colorAnalysis.highlightClippingPercent), color = Color(0xFFFF5364), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text("RGB LEVELS", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        listOf("R" to levels[0], "G" to levels[1], "B" to levels[2]).forEach { (channel, level) ->
                            Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(channel, color = SecondaryText, fontSize = 10.sp, modifier = Modifier.width(18.dp))
                                Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(4.dp)).background(SurfaceDark)) {
                                    Box(Modifier.fillMaxWidth(level.coerceIn(0f, 1f)).height(5.dp).background(Accent, RoundedCornerShape(4.dp)))
                                }
                                Text("${(level * 100).roundToInt()}%", color = SecondaryText, fontSize = 9.sp, modifier = Modifier.width(36.dp), textAlign = TextAlign.End)
                            }
                        }
                    }
                }
                Button(
                    onClick = { onSaveLook(values); notice = "Look saved on this device" },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceRaised)
                ) {
                    Text("SAVE CURRENT LOOK", color = Accent, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallAction(if (clippingWarning) "CLIPPING: ON" else "CLIPPING: OFF", { clippingWarning = !clippingWarning }, Modifier.weight(1f), clippingWarning)
                    SmallAction(
                        when (compositionGuide) { 1 -> "GUIDE: THIRDS"; 2 -> "GUIDE: CENTER"; 3 -> "GUIDE: DIAGONAL"; 4 -> "GUIDE: GOLDEN RATIO"; 5 -> "GUIDE: 4×4 GRID"; else -> "GUIDE: OFF" },
                        { compositionGuide = (compositionGuide + 1) % 6 },
                        Modifier.weight(1f),
                        compositionGuide != 0
                    )
                    SmallAction("BEFORE / AFTER", { showOriginal = !showOriginal }, Modifier.weight(1f))
                }
                if (clippingWarning) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("● Highlights", color = Color(0xFFFF5364), fontSize = 10.sp)
                        Text("● Shadows", color = Color(0xFF55B9FF), fontSize = 10.sp)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("UNDO", { if (undoIndex > 0) { undoIndex--; values = undo[undoIndex] } }, Modifier.weight(1f), undoIndex == 0)
                    SmallAction("REDO", { if (undoIndex < undo.lastIndex) { undoIndex++; values = undo[undoIndex] } }, Modifier.weight(1f), undoIndex >= undo.lastIndex)
                    SmallAction("RESET", { update(Adjustments()) }, Modifier.weight(1f), values == Adjustments())
                }
                Text("TRANSFORM", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("ROTATE LEFT", { update(values.copy(rotation = (values.rotation + 270) % 360)) }, Modifier.weight(1f))
                    SmallAction("ROTATE RIGHT", { update(values.copy(rotation = (values.rotation + 90) % 360)) }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("FLIP H", { update(values.copy(flipHorizontal = !values.flipHorizontal)) }, Modifier.weight(1f))
                    SmallAction("FLIP V", { update(values.copy(flipVertical = !values.flipVertical)) }, Modifier.weight(1f))
                }
                Text("CROP & ASPECT", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("Center crop presets. Original keeps the full frame.", color = SecondaryText, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("ORIGINAL" to 0f, "1:1" to 1f, "4:3" to (4f / 3f), "3:2" to 1.5f, "16:9" to (16f / 9f)).forEach { (label, ratio) ->
                        SmallAction(label, { update(values.copy(cropRatio = ratio)) }, Modifier.weight(1f), values.cropRatio == ratio)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("4:5" to .8f, "5:4" to 1.25f, "9:16" to (9f / 16f), "2:1" to 2f, "2.39:1" to 2.39f).forEach { (label, ratio) ->
                        SmallAction(label, { update(values.copy(cropRatio = ratio)) }, Modifier.weight(1f), values.cropRatio == ratio)
                    }
                }
                if (values.cropRatio > 0f) {
                    Text("CUSTOM ASPECT RATIO", color = Accent, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                    Text(
                        if (values.cropRatio >= 1f) "${String.format("%.2f", values.cropRatio)} : 1  •  LANDSCAPE"
                        else "1 : ${String.format("%.2f", 1f / values.cropRatio)}  •  PORTRAIT",
                        color = SecondaryText, fontSize = 11.sp
                    )
                    AdjustmentSlider("Fine tune ratio", values.cropRatio, .3f, 3.333f, resetValue = 1f) {
                        update(values.copy(cropRatio = it))
                    }
                }
                SmallAction(
                    "SWAP CROP ORIENTATION",
                    {
                        val swappedRatio = (1f / values.cropRatio).coerceIn(.3f, 3.333f)
                        update(values.copy(cropRatio = swappedRatio))
                    },
                    Modifier.fillMaxWidth(),
                    values.cropRatio <= 0f
                )
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    SmallAction("RESET CROP", {
                        update(values.copy(cropRatio = 0f, cropOffsetX = 0f, cropOffsetY = 0f))
                    }, Modifier.weight(1f), values.cropRatio == 0f && values.cropOffsetX == 0f && values.cropOffsetY == 0f)
                    SmallAction("RESET STRAIGHTEN", {
                        update(values.copy(rotationFine = 0f))
                    }, Modifier.weight(1f), values.rotationFine == 0f)
                    SmallAction("RESET TRANSFORM", {
                        update(values.copy(rotation = 0, rotationFine = 0f, flipHorizontal = false, flipVertical = false))
                    }, Modifier.weight(1f), values.rotation == 0 && values.rotationFine == 0f && !values.flipHorizontal && !values.flipVertical)
                }
                AdjustmentSlider("Crop horizontal", values.cropOffsetX, -1f, 1f) { update(values.copy(cropOffsetX = it)) }
                AdjustmentSlider("Crop vertical", values.cropOffsetY, -1f, 1f) { update(values.copy(cropOffsetY = it)) }
                Text(
                    "POSITION  •  H: ${if (kotlin.math.abs(values.cropOffsetX) < .01f) "CENTER" else String.format("%.0f%% TOWARD %s", kotlin.math.abs(values.cropOffsetX) * 50f, if (values.cropOffsetX < 0f) "LEFT" else "RIGHT")}  •  V: ${if (kotlin.math.abs(values.cropOffsetY) < .01f) "CENTER" else String.format("%.0f%% TOWARD %s", kotlin.math.abs(values.cropOffsetY) * 50f, if (values.cropOffsetY < 0f) "TOP" else "BOTTOM")}",
                    color = SecondaryText, fontSize = 10.sp, letterSpacing = .4.sp
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallAction("CENTER HORIZONTAL", {
                        update(values.copy(cropOffsetX = 0f))
                    }, Modifier.weight(1f), values.cropOffsetX == 0f)
                    SmallAction("CENTER VERTICAL", {
                        update(values.copy(cropOffsetY = 0f))
                    }, Modifier.weight(1f), values.cropOffsetY == 0f)
                }
                SmallAction("CENTER CROP POSITION", {
                    update(values.copy(cropOffsetX = 0f, cropOffsetY = 0f))
                }, Modifier.fillMaxWidth(), values.cropOffsetX == 0f && values.cropOffsetY == 0f)
                AdjustmentSlider("Straighten", values.rotationFine, -45f, 45f) { update(values.copy(rotationFine = it)) }
                Text("PERSPECTIVE", color = Accent, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                Text("Correct converging lines with a subtle four-corner perspective warp.", color = SecondaryText, fontSize = 11.sp)
                AdjustmentSlider("Horizontal perspective", values.perspectiveHorizontal, -1f, 1f) { update(values.copy(perspectiveHorizontal = it)) }
                AdjustmentSlider("Vertical perspective", values.perspectiveVertical, -1f, 1f) { update(values.copy(perspectiveVertical = it)) }
                SmallAction("RESET PERSPECTIVE", { update(values.copy(perspectiveHorizontal = 0f, perspectiveVertical = 0f)) }, Modifier.fillMaxWidth(), values.perspectiveHorizontal == 0f && values.perspectiveVertical == 0f)
                Spacer(Modifier.height(14.dp))
                Text("LINEAR GRADIENT MASK", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("Feathered selective exposure adjustment.", color = SecondaryText, fontSize = 11.sp)
                SmallAction(if (values.gradientMaskEnabled) "GRADIENT MASK: ON" else "GRADIENT MASK: OFF", { update(values.copy(gradientMaskEnabled = !values.gradientMaskEnabled)) }, Modifier.fillMaxWidth(), values.gradientMaskEnabled)
                if (values.gradientMaskEnabled) {
                    AdjustmentSlider("Mask exposure", values.gradientMaskExposure, -2f, 2f) { update(values.copy(gradientMaskExposure = it)) }
                    AdjustmentSlider("Mask angle", values.gradientMaskAngle, -180f, 180f) { update(values.copy(gradientMaskAngle = it)) }
                    AdjustmentSlider("Mask horizontal position", values.gradientMaskCenterX, -0.5f, 0.5f) { update(values.copy(gradientMaskCenterX = it)) }
                    AdjustmentSlider("Mask vertical position", values.gradientMaskCenterY, -0.5f, 0.5f) { update(values.copy(gradientMaskCenterY = it)) }
                    AdjustmentSlider("Mask feather", values.gradientMaskFeather, 0.05f, 1f) { update(values.copy(gradientMaskFeather = it)) }
                    SmallAction("RESET GRADIENT MASK", { update(values.copy(gradientMaskEnabled = false, gradientMaskCenterX = 0f, gradientMaskCenterY = 0f, gradientMaskAngle = 0f, gradientMaskFeather = 0.55f, gradientMaskExposure = 0f)) }, Modifier.fillMaxWidth())
                }
                Text("HEALING / SPOT REMOVAL", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                Text("Tap a small distraction; a nearby clean sample is blended into the selected area.", color = SecondaryText, fontSize = 11.sp)
                SmallAction(if (values.spotRemovalEnabled) "SPOT REMOVAL: ON" else "SPOT REMOVAL: OFF", {
                    update(values.copy(spotRemovalEnabled = !values.spotRemovalEnabled, brushMaskEnabled = false))
                    whiteBalancePicker = false
                }, Modifier.fillMaxWidth(), values.spotRemovalEnabled)
                if (values.spotRemovalEnabled) {
                    AdjustmentSlider("Repair size", values.spotRemovalRadius, 0.008f, 0.09f) { update(values.copy(spotRemovalRadius = it)) }
                    Text("Tap directly on the preview. Each repair is one Undo step.", color = SecondaryText, fontSize = 10.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction("UNDO REPAIR", { if (values.spotRepairs.isNotEmpty()) update(values.copy(spotRepairs = values.spotRepairs.dropLast(1))) }, Modifier.weight(1f), values.spotRepairs.isEmpty())
                        SmallAction("CLEAR REPAIRS", { update(values.copy(spotRepairs = emptyList(), spotRemovalEnabled = false)) }, Modifier.weight(1f), values.spotRepairs.isEmpty())
                    }
                }
                Text("BRUSH MASK", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                Text("Paint directly on the photo to apply selective exposure.", color = SecondaryText, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction(if (values.brushMaskEnabled) "BRUSH PAINT: ON" else "BRUSH PAINT: OFF", {
                    update(values.copy(brushMaskEnabled = !values.brushMaskEnabled))
                    whiteBalancePicker = false
                    }, Modifier.weight(1f), values.brushMaskEnabled)
                    SmallAction(if (brushEraseMode) "ERASER: ON" else "ERASER: OFF", { brushEraseMode = !brushEraseMode }, Modifier.weight(1f), brushEraseMode)
                }
                if (values.brushMaskEnabled) {
                    AdjustmentSlider("Brush exposure", values.brushExposure, -2f, 2f) { update(values.copy(brushExposure = it)) }
                    AdjustmentSlider("Brush size", values.brushSize, 0.005f, 0.14f) { update(values.copy(brushSize = it)) }
                    AdjustmentSlider("Brush feather", values.brushFeather, 0f, 1f) { update(values.copy(brushFeather = it)) }
                    Text("Paint over the preview image. Each completed stroke is one Undo step.", color = SecondaryText, fontSize = 10.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction("UNDO BRUSH", {
                            if (values.brushStrokes.isNotEmpty()) update(values.copy(brushStrokes = values.brushStrokes.dropLast(1)))
                        }, Modifier.weight(1f), values.brushStrokes.isEmpty())
                        SmallAction("CLEAR BRUSH", {
                            update(values.copy(brushStrokes = emptyList(), brushMaskEnabled = false, brushExposure = 0f))
                            activeBrushPoints = emptyList()
                        }, Modifier.weight(1f), values.brushStrokes.isEmpty())
                    }
                }
                Text("RADIAL MASK", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                Text("Feathered circular selective exposure adjustment.", color = SecondaryText, fontSize = 11.sp)
                SmallAction(if (values.radialMaskEnabled) "RADIAL MASK: ON" else "RADIAL MASK: OFF", { update(values.copy(radialMaskEnabled = !values.radialMaskEnabled)) }, Modifier.fillMaxWidth(), values.radialMaskEnabled)
                if (values.radialMaskEnabled) {
                    AdjustmentSlider("Radial exposure", values.radialMaskExposure, -2f, 2f) { update(values.copy(radialMaskExposure = it)) }
                    AdjustmentSlider("Radial horizontal position", values.radialMaskCenterX, -0.5f, 0.5f) { update(values.copy(radialMaskCenterX = it)) }
                    AdjustmentSlider("Radial vertical position", values.radialMaskCenterY, -0.5f, 0.5f) { update(values.copy(radialMaskCenterY = it)) }
                    AdjustmentSlider("Radial size", values.radialMaskRadius, 0.05f, 0.75f) { update(values.copy(radialMaskRadius = it)) }
                    AdjustmentSlider("Radial feather", values.radialMaskFeather, 0.05f, 1f) { update(values.copy(radialMaskFeather = it)) }
                    SmallAction("RESET RADIAL MASK", { update(values.copy(radialMaskEnabled = false, radialMaskCenterX = 0f, radialMaskCenterY = 0f, radialMaskRadius = 0.35f, radialMaskFeather = 0.5f, radialMaskExposure = 0f)) }, Modifier.fillMaxWidth())
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LIGHT", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    SmallAction("AUTO", { source?.let { update(autoAdjust(it, values)) } })
                }
                SmallAction("RESET LIGHT", { update(values.copy(exposure = 0f, contrast = 1f, highlights = 0f, shadows = 0f, whites = 0f, blacks = 0f)) }, Modifier.fillMaxWidth())
                AdjustmentSlider("Exposure", values.exposure, -1f, 1f) { update(values.copy(exposure = it)) }
                AdjustmentSlider("Contrast", values.contrast, .5f, 1.8f, resetValue = 1f) { update(values.copy(contrast = it)) }
                AdjustmentSlider("Highlights", values.highlights, -1f, 1f) { update(values.copy(highlights = it)) }
                AdjustmentSlider("Shadows", values.shadows, -1f, 1f) { update(values.copy(shadows = it)) }
                AdjustmentSlider("Whites", values.whites, -1f, 1f) { update(values.copy(whites = it)) }
                AdjustmentSlider("Blacks", values.blacks, -1f, 1f) { update(values.copy(blacks = it)) }
                Spacer(Modifier.height(14.dp))
                Text("TONE CURVE", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                SmallAction("RESET TONE CURVE", { update(values.copy(toneShadows = 0f, toneMidtones = 0f, toneHighlights = 0f)) }, Modifier.fillMaxWidth())
                Text("Parametric control for shadow, midtone and highlight regions.", color = SecondaryText, fontSize = 11.sp)
                AdjustmentSlider("Shadow curve", values.toneShadows, -1f, 1f) { update(values.copy(toneShadows = it)) }
                AdjustmentSlider("Midtone curve", values.toneMidtones, -1f, 1f) { update(values.copy(toneMidtones = it)) }
                AdjustmentSlider("Highlight curve", values.toneHighlights, -1f, 1f) { update(values.copy(toneHighlights = it)) }
                Spacer(Modifier.height(14.dp))
                Text("COLOR", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                SmallAction("RESET COLOR", { update(values.copy(temperature = 0f, tint = 0f, saturation = 1f, vibrance = 0f)) }, Modifier.fillMaxWidth())
                SmallAction(if (whiteBalancePicker) "CANCEL WHITE BALANCE PICKER" else "WHITE BALANCE PICKER",
                    { whiteBalancePicker = !whiteBalancePicker; notice = if (!whiteBalancePicker) "White balance picker cancelled." else "Preview par neutral ya white area select karein." },
                    Modifier.fillMaxWidth(), source == null)
                AdjustmentSlider("Temperature", values.temperature, -1f, 1f) { update(values.copy(temperature = it)) }
                AdjustmentSlider("Tint", values.tint, -1f, 1f) { update(values.copy(tint = it)) }
                AdjustmentSlider("Saturation", values.saturation, 0f, 2f, resetValue = 1f) { update(values.copy(saturation = it)) }
                AdjustmentSlider("Vibrance", values.vibrance, -1f, 1f) { update(values.copy(vibrance = it)) }
                Spacer(Modifier.height(14.dp))
                var selectedMix by remember { mutableIntStateOf(0) }
                val mixNames = listOf("Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Magenta")
                Text("COLOR MIX", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("Adjust individual color ranges without changing every color in the photo.", color = SecondaryText, fontSize = 11.sp)
                SmallAction("RESET ALL COLOR MIX", {
                    update(values.copy(colorMixer = List(8) { ColorMix() }))
                }, Modifier.fillMaxWidth(), values.colorMixer.all { it == ColorMix() })
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    mixNames.forEachIndexed { index, name ->
                        SmallAction(name.uppercase(), { selectedMix = index }, Modifier.weight(1f))
                    }
                }
                val activeMix = values.colorMixer[selectedMix]
                SmallAction("RESET ${mixNames[selectedMix].uppercase()} MIX", {
                    val updated = values.colorMixer.toMutableList()
                    updated[selectedMix] = ColorMix()
                    update(values.copy(colorMixer = updated))
                }, Modifier.fillMaxWidth(), activeMix == ColorMix())
                AdjustmentSlider("Hue", activeMix.hue, -100f, 100f) {
                    val updated = values.colorMixer.toMutableList()
                    updated[selectedMix] = activeMix.copy(hue = it)
                    update(values.copy(colorMixer = updated))
                }
                AdjustmentSlider("Saturation", activeMix.saturation, -100f, 100f) {
                    val updated = values.colorMixer.toMutableList()
                    updated[selectedMix] = activeMix.copy(saturation = it)
                    update(values.copy(colorMixer = updated))
                }
                AdjustmentSlider("Luminance", activeMix.luminance, -100f, 100f) {
                    val updated = values.colorMixer.toMutableList()
                    updated[selectedMix] = activeMix.copy(luminance = it)
                    update(values.copy(colorMixer = updated))
                }
                Spacer(Modifier.height(14.dp))
                Text("EFFECTS", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                SmallAction("RESET EFFECTS", { update(values.copy(clarity = 0f, dehaze = 0f, vignette = 0f, grain = 0f)) }, Modifier.fillMaxWidth())
                AdjustmentSlider("Clarity", values.clarity, 0f, 1f) { update(values.copy(clarity = it)) }
                AdjustmentSlider("Dehaze", values.dehaze, 0f, 1f) { update(values.copy(dehaze = it)) }
                AdjustmentSlider("Vignette", values.vignette, 0f, 1f) { update(values.copy(vignette = it)) }
                AdjustmentSlider("Grain", values.grain, 0f, 1f) { update(values.copy(grain = it)) }
                Spacer(Modifier.height(14.dp))
                Text("DETAIL", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                SmallAction("RESET DETAIL", { update(values.copy(sharpening = 0f, noiseReduction = 0f)) }, Modifier.fillMaxWidth())
                AdjustmentSlider("Sharpening", values.sharpening, 0f, 1f) { update(values.copy(sharpening = it)) }
                AdjustmentSlider("Noise reduction", values.noiseReduction, 0f, 1f) { update(values.copy(noiseReduction = it)) }
                Spacer(Modifier.height(14.dp))
                Text("COLOR GRADING", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                SmallAction("RESET COLOR GRADING", { update(values.copy(shadowTintHue = 220f, shadowTintAmount = 0f, highlightTintHue = 45f, highlightTintAmount = 0f, midtoneTintHue = 35f, midtoneTintAmount = 0f, colorGradeBalance = 0f)) }, Modifier.fillMaxWidth())
                Text("Tint shadows and highlights independently.", color = SecondaryText, fontSize = 11.sp)
                AdjustmentSlider("Shadow hue", values.shadowTintHue, 0f, 360f, resetValue = 220f) { update(values.copy(shadowTintHue = it)) }
                AdjustmentSlider("Shadow amount", values.shadowTintAmount, 0f, 1f) { update(values.copy(shadowTintAmount = it)) }
                AdjustmentSlider("Highlight hue", values.highlightTintHue, 0f, 360f, resetValue = 45f) { update(values.copy(highlightTintHue = it)) }
                AdjustmentSlider("Highlight amount", values.highlightTintAmount, 0f, 1f) { update(values.copy(highlightTintAmount = it)) }
                AdjustmentSlider("Midtone hue", values.midtoneTintHue, 0f, 360f, resetValue = 35f) { update(values.copy(midtoneTintHue = it)) }
                AdjustmentSlider("Midtone amount", values.midtoneTintAmount, 0f, 1f) { update(values.copy(midtoneTintAmount = it)) }
                AdjustmentSlider("Balance", values.colorGradeBalance, -1f, 1f) { update(values.copy(colorGradeBalance = it)) }
                Spacer(Modifier.height(14.dp))
                Text("QUICK LOOKS", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    looks.take(3).forEach { look ->
                        SmallAction(look.name.uppercase(), { update(look.values) }, Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    looks.drop(3).forEach { look ->
                        SmallAction(look.name.uppercase(), { update(look.values) }, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("EXPORT SETTINGS", color = Accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("Choose format, quality, size and optional watermark.", color = SecondaryText, fontSize = 11.sp)
                OutlinedTextField(
                    value = exportFileName,
                    onValueChange = { exportFileName = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' || ch == ' ' }.take(40) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    singleLine = true,
                    label = { Text("Export file name") },
                    supportingText = { Text("${exportFileName.length}/40 characters") },
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Accent, unfocusedBorderColor = SecondaryText,
                        focusedLabelColor = Accent, unfocusedLabelColor = SecondaryText,
                        cursorColor = Accent
                    )
                )
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("JPEG", { exportFormat = "JPEG" }, Modifier.weight(1f), exportFormat == "JPEG")
                    SmallAction("PNG", { exportFormat = "PNG" }, Modifier.weight(1f), exportFormat == "PNG")
                    SmallAction("WEBP", { exportFormat = "WEBP" }, Modifier.weight(1f), exportFormat == "WEBP")
                }
                if (exportFormat == "JPEG" || exportFormat == "WEBP") {
                    AdjustmentSlider("${exportFormat} quality", exportQuality, 70f, 100f) { exportQuality = it }
                    if (exportFormat == "WEBP") {
                        Text("WebP uses Android's built-in encoder; lossless mode is not selected.", color = SecondaryText, fontSize = 10.sp)
                    }
                } else {
                    Text("PNG export is lossless; quality and camera-metadata options do not apply.", color = SecondaryText, fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Original", "2048 px", "1600 px", "1200 px").forEach { size ->
                        SmallAction(size.uppercase(), { exportSize = size }, Modifier.weight(1f), exportSize == size)
                    }
                }
                Text(
                    text = source?.let { bitmap ->
                        val maxDimension = when (exportSize) {
                            "2048 px" -> 2048
                            "1600 px" -> 1600
                            "1200 px" -> 1200
                            else -> Int.MAX_VALUE
                        }
                        val scale = if (maxDimension == Int.MAX_VALUE) 1f else minOf(
                            1f,
                            maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height)
                        )
                        "Output dimensions: ${(bitmap.width * scale).roundToInt()} × ${(bitmap.height * scale).roundToInt()} px"
                    } ?: "Output dimensions unavailable",
                    color = SecondaryText,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
                if (exportFormat == "JPEG") {
                    SmallAction(if (preserveCameraMetadata) "CAMERA METADATA: ON" else "CAMERA METADATA: OFF", { preserveCameraMetadata = !preserveCameraMetadata }, Modifier.fillMaxWidth(), preserveCameraMetadata)
                    Text("Optional camera details only. GPS and device serial data are never copied.", color = SecondaryText, fontSize = 10.sp)
                } else if (preserveCameraMetadata) {
                    Text("Camera metadata is available for JPEG export only.", color = SecondaryText, fontSize = 10.sp)
                }
                SmallAction(if (watermarkEnabled) "WATERMARK: ON" else "WATERMARK: OFF", { watermarkEnabled = !watermarkEnabled }, Modifier.fillMaxWidth(), watermarkEnabled)
                if (watermarkEnabled) {
                    OutlinedTextField(
                        value = watermarkText,
                        onValueChange = { watermarkText = it.take(32) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        singleLine = true,
                        label = { Text("Watermark text") },
                        placeholder = { Text("Lumen Studio") },
                        supportingText = { Text("${watermarkText.length}/32 characters") },
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedBorderColor = Accent, unfocusedBorderColor = SecondaryText,
                            focusedLabelColor = Accent, unfocusedLabelColor = SecondaryText,
                            cursorColor = Accent
                        )
                    )
                }
                SmallAction("RESET EXPORT SETTINGS", {
                    exportFormat = "JPEG"
                    exportQuality = 96f
                    exportSize = "Original"
                    watermarkEnabled = false
                    preserveCameraMetadata = false
                    exportFileName = "Lumen_Edit"
                    watermarkText = "Lumen Studio"
                    notice = "Export settings restored to defaults."
                }, Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val original = source
                        if (original != null) scope.launch {
                            busy = true
                            notice = ""
                            var renderedOutput: Bitmap? = null
                            var exportBitmap: Bitmap? = null
                            try {
                                val exportMaxSize = when (exportSize) {
                                    "2048 px" -> 2048
                                    "1600 px" -> 1600
                                    "1200 px" -> 1200
                                    else -> Int.MAX_VALUE
                                }
                                renderedOutput = withContext(Dispatchers.Default) { renderPhoto(original, values, exportMaxSize) }
                                exportBitmap = if (watermarkEnabled && watermarkText.isNotBlank()) {
                                    withContext(Dispatchers.Default) { applyWatermark(renderedOutput!!, watermarkText) }
                                } else renderedOutput
                                val saved = withContext(Dispatchers.IO) {
                                    savePhoto(context, exportBitmap!!, exportFormat, exportQuality.roundToInt(), sourceUri, preserveCameraMetadata, exportFileName)
                                }
                                notice = if (saved) "Photo exported to Pictures/Lumen Studio." else "Export failed. Check available storage and try again."
                                if (saved) onSaved()
                            } catch (_: OutOfMemoryError) {
                                notice = "Not enough memory to export this photo. Try a smaller export size."
                            } catch (_: Exception) {
                                notice = "Export could not finish. Check available storage and try again."
                            } finally {
                                exportBitmap?.takeIf { it !== original && !it.isRecycled }?.recycle()
                                renderedOutput?.takeIf { it !== original && it !== exportBitmap && !it.isRecycled }?.recycle()
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    shape = RoundedCornerShape(15.dp)
                ) { Text(if (busy) "PROCESSING..." else "EXPORT PHOTO", color = Ink, fontWeight = FontWeight.Bold) }
                SmallAction(
                    "BATCH EXPORT UP TO 20 PHOTOS",
                    { batchPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    Modifier.fillMaxWidth(),
                    disabled = busy
                )
                if (notice.isNotBlank()) Text(notice, color = Accent, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SmallAction(label: String, action: () -> Unit, modifier: Modifier = Modifier, disabled: Boolean = false) {
    OutlinedButton(
        onClick = action, enabled = !disabled, modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Accent)
    ) { Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

@Composable
private fun AdjustmentSlider(label: String, value: Float, min: Float, max: Float, resetValue: Float = 0f, onChange: (Float) -> Unit) {
    val atDefault = value.coerceIn(min, max) == resetValue.coerceIn(min, max)
    Column(Modifier.padding(top = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(String.format("%.2f", value), color = SecondaryText, fontSize = 11.sp)
                Text(
                    "RESET",
                    color = if (atDefault) SecondaryText else Accent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = !atDefault) { onChange(resetValue.coerceIn(min, max)) }
                )
            }
        }
        Slider(
            value = value.coerceIn(min, max),
            onValueChange = onChange,
            valueRange = min..max,
            colors = SliderDefaults.colors(
                thumbColor = Accent, activeTrackColor = Accent,
                inactiveTrackColor = SurfaceRaised
            )
        )
    }
}

@Composable
private fun LooksScreen(customLooks: List<Look>, onApply: (Look) -> Unit, onDelete: (Look) -> Unit) {
    var deleteTarget by remember { mutableStateOf<Look?>(null) }
    Page {
        BrandHeader("CREATIVE LOOKS")
        Text("A starting point, not a limit.", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Original built-in looks can be applied in the editor and fine-tuned with sliders.", color = SecondaryText, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))
        (looks + customLooks).forEach { look ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(17.dp))
                    .background(SurfaceDark).clickable { onApply(look) }.padding(17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Accent.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                    Text(look.name.take(1), color = Accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text(look.name, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(if (customLooks.any { it === look }) "Saved on this device" else "Original Lumen preset", color = SecondaryText, fontSize = 11.sp)
                }
                if (customLooks.any { it === look }) {
                    Text("DELETE", color = Color(0xFFFF8A80), fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { deleteTarget = look }.padding(6.dp))
                } else {
                    Text("OPEN EDITOR  ›", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        deleteTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Delete custom look?") },
                text = { Text("This saved look will be removed from this device.") },
                confirmButton = {
                    TextButton(onClick = { onDelete(target); deleteTarget = null }) {
                        Text("DELETE", color = Color(0xFFFF8A80))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text("CANCEL") }
                },
                containerColor = SurfaceDark,
                titleContentColor = Color.White,
                textContentColor = SecondaryText
            )
        }
    }
}

@Composable
private fun ProjectsScreen(
    projects: List<SavedProject>,
    hasCurrentPhoto: Boolean,
    onSaveCurrent: () -> Unit,
    onOpen: (SavedProject) -> Unit,
    onDelete: (SavedProject) -> Unit,
    onRename: (SavedProject, String) -> Unit
) {
    var deleteTarget by remember { mutableStateOf<SavedProject?>(null) }
    var renameTarget by remember { mutableStateOf<SavedProject?>(null) }
    var renameText by remember { mutableStateOf("") }
    Page {
        BrandHeader("YOUR PROJECTS")
        Text("Keep your edits ready to continue.", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Projects save the selected photo reference and all current editing settings on this device.", color = SecondaryText, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onSaveCurrent,
            enabled = hasCurrentPhoto,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Accent, disabledContainerColor = SurfaceRaised),
            shape = RoundedCornerShape(15.dp)
        ) { Text("SAVE CURRENT EDIT AS PROJECT", color = if (hasCurrentPhoto) Ink else SecondaryText, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(20.dp))
        Text("SAVED ON THIS DEVICE  ·  ${projects.size}", color = SecondaryText, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (projects.isEmpty()) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SurfaceDark).padding(22.dp), contentAlignment = Alignment.Center) {
                Text("No saved projects yet. Open a photo, make an edit and save it here.", color = SecondaryText, fontSize = 13.sp)
            }
        }
        projects.forEach { project ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(16.dp))
                    .background(SurfaceDark).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Accent.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                    Text("P", color = Accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(project.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(project.updatedAt)), color = SecondaryText, fontSize = 10.sp)
                }
                Text("OPEN", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onOpen(project) }.padding(6.dp))
                Text("EDIT", color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { renameText = project.name; renameTarget = project }.padding(6.dp))
                Text("×", color = Color(0xFFFF8A80), fontSize = 20.sp, modifier = Modifier.clickable { deleteTarget = project }.padding(6.dp))
            }
        }
        renameTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { renameTarget = null },
                title = { Text("Rename project") },
                text = {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it.take(48) },
                        singleLine = true,
                        label = { Text("Project name") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val cleanName = renameText.trim()
                        if (cleanName.isNotEmpty()) onRename(target, cleanName)
                        renameTarget = null
                    }) { Text("SAVE", color = Accent) }
                },
                dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("CANCEL") } },
                containerColor = SurfaceDark, titleContentColor = Color.White, textContentColor = SecondaryText
            )
        }
        deleteTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Delete project?") },
                text = { Text("This saved project entry and its edit settings will be removed from this device. The original photo will not be deleted.") },
                confirmButton = { TextButton(onClick = { onDelete(target); deleteTarget = null }) { Text("DELETE", color = Color(0xFFFF8A80)) } },
                dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("CANCEL") } },
                containerColor = SurfaceDark, titleContentColor = Color.White, textContentColor = SecondaryText
            )
        }
    }
}

@Composable
private fun ProfileScreen(savedCount: Int) {
    Page {
        BrandHeader("YOUR STUDIO")
        Text("Made for your creative workflow.", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        InfoRow("App", "Lumen Photo Studio")
        InfoRow("Workspace", "On-device editing")
        InfoRow("Exports this session", savedCount.toString())
        InfoRow("Original photos", "Kept unchanged")
        Spacer(Modifier.height(22.dp))
        Text("AI-powered tools, cloud sync, advanced masking, RAW workflow and additional audited controls are planned modules. They are not represented as active until implemented and tested.", color = SecondaryText, fontSize = 12.sp)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = SecondaryText, fontSize = 13.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
    HorizontalDivider(color = SurfaceRaised)
}

private data class PhotoColorAnalysis(
    val histogram: Array<IntArray>,
    val luminanceHistogram: IntArray,
    val channelLevels: FloatArray,
    val shadowClippingPercent: Float,
    val highlightClippingPercent: Float
)

private fun samplePhotoColorAnalysis(bitmap: Bitmap): PhotoColorAnalysis {
    val sample = Bitmap.createScaledBitmap(bitmap, 128, 128, true)
    try {
        val pixels = IntArray(128 * 128)
        sample.getPixels(pixels, 0, 128, 0, 0, 128, 128)
        val redBins = IntArray(32)
        val greenBins = IntArray(32)
        val blueBins = IntArray(32)
        val luminanceBins = IntArray(32)
        var redTotal = 0L
        var greenTotal = 0L
        var blueTotal = 0L
        var shadowClipped = 0
        var highlightClipped = 0
        pixels.forEach { pixel ->
            val red = (pixel shr 16) and 255
            val green = (pixel shr 8) and 255
            val blue = pixel and 255
            redBins[red * 32 / 256]++
            greenBins[green * 32 / 256]++
            blueBins[blue * 32 / 256]++
            val luminanceValue = red * 0.2126f + green * 0.7152f + blue * 0.0722f
            val luminanceBin = luminanceValue.roundToInt().coerceIn(0, 255)
            luminanceBins[luminanceBin * 32 / 256]++
            redTotal += red
            greenTotal += green
            blueTotal += blue
            if (luminanceValue <= 5f) shadowClipped++
            if (luminanceValue >= 250f) highlightClipped++
        }
        val denominator = pixels.size.toFloat() * 255f
        val pixelPercent = 100f / pixels.size
        return PhotoColorAnalysis(
            histogram = arrayOf(redBins, greenBins, blueBins),
            luminanceHistogram = luminanceBins,
            channelLevels = floatArrayOf(
                redTotal / denominator,
                greenTotal / denominator,
                blueTotal / denominator
            ),
            shadowClippingPercent = shadowClipped * pixelPercent,
            highlightClippingPercent = highlightClipped * pixelPercent
        )
    } finally {
        if (sample !== bitmap && !sample.isRecycled) sample.recycle()
    }
}

private data class ClippingMarker(val x: Float, val y: Float, val highlight: Boolean)

private fun sampleClippingMarkers(bitmap: Bitmap): List<ClippingMarker> {
    // Keep the overlay lightweight even when large areas are fully clipped.
    // A 36-step long edge bounds the marker count to roughly 1,300 points.
    val maxSide = 180
    val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height))
    val sample = if (scale < 1f) Bitmap.createScaledBitmap(bitmap,
        (bitmap.width * scale).roundToInt().coerceAtLeast(1),
        (bitmap.height * scale).roundToInt().coerceAtLeast(1), true) else bitmap
    try {
        val markers = ArrayList<ClippingMarker>()
        val step = maxOf(1, (maxOf(sample.width, sample.height) + 35) / 36)
        val row = IntArray(sample.width)
        for (y in 0 until sample.height step step) {
            sample.getPixels(row, 0, sample.width, 0, y, sample.width, 1)
            for (x in 0 until sample.width step step) {
                val pixel = row[x]
                val red = (pixel shr 16) and 255
                val green = (pixel shr 8) and 255
                val blue = pixel and 255
                val luminance = (red * 0.2126f + green * 0.7152f + blue * 0.0722f)
                if (luminance >= 250f || luminance <= 5f) {
                    markers.add(ClippingMarker(
                        x = x.toFloat() / sample.width.coerceAtLeast(1),
                        y = y.toFloat() / sample.height.coerceAtLeast(1),
                        highlight = luminance >= 250f
                    ))
                }
            }
        }
        return markers
    } finally {
        if (sample !== bitmap && !sample.isRecycled) sample.recycle()
    }
}
private fun sampleChannelLevels(bitmap: Bitmap): FloatArray {
    val sample = Bitmap.createScaledBitmap(bitmap, 32, 32, true)
    try {
        val pixels = IntArray(32 * 32)
        sample.getPixels(pixels, 0, 32, 0, 0, 32, 32)
        var red = 0L
        var green = 0L
        var blue = 0L
        pixels.forEach { pixel ->
            red += (pixel shr 16) and 255
            green += (pixel shr 8) and 255
            blue += pixel and 255
        }
        val count = pixels.size.toFloat() * 255f
        return floatArrayOf(red / count, green / count, blue / count)
    } finally {
        if (sample !== bitmap && !sample.isRecycled) sample.recycle()
    }
}

private fun autoAdjust(source: Bitmap, current: Adjustments): Adjustments {
    val sample = Bitmap.createScaledBitmap(source, 64, 64, true)
    try {
        val pixels = IntArray(64 * 64)
        sample.getPixels(pixels, 0, 64, 0, 0, 64, 64)
        var sum = 0.0
        var sumSquares = 0.0
        pixels.forEach { pixel ->
            val r = ((pixel shr 16) and 255).toDouble()
            val g = ((pixel shr 8) and 255).toDouble()
            val b = (pixel and 255).toDouble()
            val luma = .2126 * r + .7152 * g + .0722 * b
            sum += luma
            sumSquares += luma * luma
        }
        val mean = (sum / pixels.size).coerceAtLeast(1.0)
        val variance = (sumSquares / pixels.size - mean * mean).coerceAtLeast(0.0)
        val deviation = kotlin.math.sqrt(variance)
        val exposureCorrection = (kotlin.math.ln(118.0 / mean) / kotlin.math.ln(2.0)).toFloat().coerceIn(-1f, 1f)
        val contrastCorrection = (1.12f - deviation.toFloat() / 255f * .35f).coerceIn(.85f, 1.25f)
        return current.copy(
            exposure = exposureCorrection,
            contrast = contrastCorrection,
            highlights = if (mean > 145.0) -.12f else 0f,
            shadows = if (mean < 105.0) .18f else 0f
        )
    } finally {
        if (sample !== source && !sample.isRecycled) sample.recycle()
    }
}

private fun renderPhoto(source: Bitmap, a: Adjustments, maxDimension: Int): Bitmap {
    val scale = if (maxDimension == Int.MAX_VALUE) 1f else minOf(1f, maxDimension.toFloat() / maxOf(source.width, source.height))
    val scaledW = (source.width * scale).roundToInt().coerceAtLeast(1)
    val scaledH = (source.height * scale).roundToInt().coerceAtLeast(1)
    val scaled = if (scaledW != source.width || scaledH != source.height) Bitmap.createScaledBitmap(source, scaledW, scaledH, true) else source
    var inputBitmap: Bitmap? = null
    var croppedBitmap: Bitmap? = null
    var outputBitmap: Bitmap? = null
    var brushMaskBitmap: Bitmap? = null
    var spotHealedBitmap: Bitmap? = null
    var completed = false
    try {
    val matrix = android.graphics.Matrix().apply {
        postRotate(a.rotation.toFloat() + a.rotationFine)
        postScale(if (a.flipHorizontal) -1f else 1f, if (a.flipVertical) -1f else 1f)
    }
    if (a.perspectiveHorizontal != 0f || a.perspectiveVertical != 0f) {
        val width = scaled.width.toFloat()
        val height = scaled.height.toFloat()
        val horizontal = a.perspectiveHorizontal.coerceIn(-1f, 1f) * width * 0.18f
        val vertical = a.perspectiveVertical.coerceIn(-1f, 1f) * height * 0.18f
        val sourceCorners = floatArrayOf(0f, 0f, width, 0f, width, height, 0f, height)
        val targetCorners = floatArrayOf(
            horizontal.coerceAtLeast(0f) + vertical.coerceAtLeast(0f),
            vertical.coerceAtLeast(0f) + horizontal.coerceAtMost(0f).let { -it },
            width - horizontal.coerceAtLeast(0f) + vertical.coerceAtLeast(0f),
            vertical.coerceAtLeast(0f) - horizontal.coerceAtLeast(0f),
            width - horizontal.coerceAtMost(0f).let { -it } - vertical.coerceAtLeast(0f),
            height - vertical.coerceAtLeast(0f) - horizontal.coerceAtMost(0f).let { -it },
            -horizontal.coerceAtMost(0f).let { -it } - vertical.coerceAtLeast(0f),
            height - vertical.coerceAtLeast(0f) + horizontal.coerceAtLeast(0f)
        )
        val perspectiveMatrix = android.graphics.Matrix()
        if (perspectiveMatrix.setPolyToPoly(sourceCorners, 0, targetCorners, 0, 4)) matrix.postConcat(perspectiveMatrix)
    }
    val input = if (a.rotation % 360 != 0 || a.rotationFine != 0f || a.flipHorizontal || a.flipVertical)
        Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true) else scaled
    inputBitmap = input
    val cropped = if (a.cropRatio > 0f) {
        val currentRatio = input.width.toFloat() / input.height.toFloat()
        if (currentRatio > a.cropRatio) {
            val cropW = (input.height * a.cropRatio).roundToInt().coerceIn(1, input.width)
            val maxLeft = input.width - cropW
            val left = ((maxLeft / 2f) + a.cropOffsetX * maxLeft / 2f).roundToInt().coerceIn(0, maxLeft)
            Bitmap.createBitmap(input, left, 0, cropW, input.height)
        } else {
            val cropH = (input.width / a.cropRatio).roundToInt().coerceIn(1, input.height)
            val maxTop = input.height - cropH
            val top = ((maxTop / 2f) + a.cropOffsetY * maxTop / 2f).roundToInt().coerceIn(0, maxTop)
            Bitmap.createBitmap(input, 0, top, input.width, cropH)
        }
    } else input
    croppedBitmap = cropped
    val w = cropped.width
    val h = cropped.height
    val working = if (a.spotRemovalEnabled && a.spotRepairs.isNotEmpty()) {
        cropped.copy(Bitmap.Config.ARGB_8888, true).also { healed ->
            spotHealedBitmap = healed
            a.spotRepairs.takeLast(40).forEach { spot ->
                val cx = spot.x * (w - 1)
                val cy = spot.y * (h - 1)
                val radius = (spot.radius * minOf(w, h)).coerceAtLeast(1f)
                val left = (cx - radius).toInt().coerceAtLeast(0)
                val top = (cy - radius).toInt().coerceAtLeast(0)
                val right = (cx + radius).toInt().coerceAtMost(w - 1)
                val bottom = (cy + radius).toInt().coerceAtMost(h - 1)
                val patchW = right - left + 1
                val patchH = bottom - top + 1
                if (patchW <= 0 || patchH <= 0) return@forEach
                val patch = IntArray(patchW * patchH)
                healed.getPixels(patch, 0, patchW, left, top, patchW, patchH)
                val sourceRow = IntArray(w)
                for (py in 0 until patchH) {
                    val sourceY = (top + py + spot.sourceOffsetY * h).roundToInt().coerceIn(0, h - 1)
                    cropped.getPixels(sourceRow, 0, w, 0, sourceY, w, 1)
                    for (px in 0 until patchW) {
                        val x = left + px
                        val y = top + py
                        val dx = x - cx
                        val dy = y - cy
                        val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                        if (distance < radius) {
                            val sourceX = (x + spot.sourceOffsetX * w).roundToInt().coerceIn(0, w - 1)
                            val sample = sourceRow[sourceX]
                            val t = (1f - distance / radius).coerceIn(0f, 1f)
                            val smooth = t * t * (3f - 2f * t)
                            val blend = smooth * 0.88f
                            val base = patch[py * patchW + px]
                            val br = ((base shr 16) and 255).toFloat()
                            val bg = ((base shr 8) and 255).toFloat()
                            val bb = (base and 255).toFloat()
                            val sr = ((sample shr 16) and 255).toFloat()
                            val sg = ((sample shr 8) and 255).toFloat()
                            val sb = (sample and 255).toFloat()
                            patch[py * patchW + px] = android.graphics.Color.rgb(
                                (br * (1f - blend) + sr * blend).roundToInt().coerceIn(0,255),
                                (bg * (1f - blend) + sg * blend).roundToInt().coerceIn(0,255),
                                (bb * (1f - blend) + sb * blend).roundToInt().coerceIn(0,255)
                            )
                        }
                    }
                }
                healed.setPixels(patch, 0, patchW, left, top, patchW, patchH)
            }
        }
    } else cropped
    val brushMask = if (a.brushMaskEnabled && a.brushExposure != 0f && a.brushStrokes.isNotEmpty()) {
        val maskScale = minOf(1f, 1024f / maxOf(w, h))
        val maskW = (w * maskScale).roundToInt().coerceAtLeast(1)
        val maskH = (h * maskScale).roundToInt().coerceAtLeast(1)
        Bitmap.createBitmap(maskW, maskH, Bitmap.Config.ARGB_8888).also { mask ->
            brushMaskBitmap = mask
            mask.eraseColor(android.graphics.Color.TRANSPARENT)
            val maskCanvas = AndroidCanvas(mask)
            a.brushStrokes.forEach { stroke ->
                if (stroke.points.isNotEmpty()) {
                    val width = (stroke.size.coerceIn(0.005f, 0.14f) * minOf(maskW, maskH)).coerceAtLeast(1f)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        if (stroke.erase) xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT)
                        style = if (stroke.points.size == 1) Paint.Style.FILL else Paint.Style.STROKE
                        strokeWidth = width
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        if (stroke.feather > 0f) {
                            maskFilter = android.graphics.BlurMaskFilter(
                                (width * stroke.feather.coerceIn(0f, 1f) * 0.5f).coerceAtLeast(0.1f),
                                android.graphics.BlurMaskFilter.Blur.NORMAL
                            )
                        }
                    }
                    if (stroke.points.size == 1) {
                        maskCanvas.drawCircle(stroke.points[0].x * maskW, stroke.points[0].y * maskH, width / 2f, paint)
                    } else {
                        val path = android.graphics.Path().apply {
                            moveTo(stroke.points.first().x * maskW, stroke.points.first().y * maskH)
                            stroke.points.drop(1).forEach { lineTo(it.x * maskW, it.y * maskH) }
                        }
                        maskCanvas.drawPath(path, paint)
                    }
                }
            }
        }
    } else null
    val maskRow = brushMask?.let { IntArray(it.width) }
    val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    outputBitmap = output
    val row = IntArray(w)
    val rowAbove = IntArray(w)
    val rowBelow = IntArray(w)
    val exposure = Math.pow(2.0, a.exposure.toDouble()).toFloat()
    val hsv = FloatArray(3)
    val colorMixCenters = floatArrayOf(0f, 30f, 60f, 120f, 180f, 220f, 275f, 320f)
    val shadowTint = android.graphics.Color.HSVToColor(floatArrayOf(a.shadowTintHue, 1f, 1f))
    val highlightTint = android.graphics.Color.HSVToColor(floatArrayOf(a.highlightTintHue, 1f, 1f))
    val midtoneTint = android.graphics.Color.HSVToColor(floatArrayOf(a.midtoneTintHue, 1f, 1f))
    val shadowTintR = ((shadowTint shr 16) and 255).toFloat()
    val shadowTintG = ((shadowTint shr 8) and 255).toFloat()
    val shadowTintB = (shadowTint and 255).toFloat()
    val highlightTintR = ((highlightTint shr 16) and 255).toFloat()
    val highlightTintG = ((highlightTint shr 8) and 255).toFloat()
    val highlightTintB = (highlightTint and 255).toFloat()
    val midtoneTintR = ((midtoneTint shr 16) and 255).toFloat()
    val midtoneTintG = ((midtoneTint shr 8) and 255).toFloat()
    val midtoneTintB = (midtoneTint and 255).toFloat()
    for (y in 0 until h) {
        working.getPixels(row, 0, w, 0, y, w, 1)
        working.getPixels(rowAbove, 0, w, 0, (y - 1).coerceAtLeast(0), w, 1)
        working.getPixels(rowBelow, 0, w, 0, (y + 1).coerceAtMost(h - 1), w, 1)
        if (brushMask != null && maskRow != null) {
            val maskY = (y.toLong() * brushMask.height / h).toInt().coerceIn(0, brushMask.height - 1)
            brushMask.getPixels(maskRow, 0, brushMask.width, 0, maskY, brushMask.width, 1)
        }
        for (x in 0 until w) {
            val p = row[x]
            val gradientWeight = if (a.gradientMaskEnabled && a.gradientMaskExposure != 0f) {
                val nx = x.toFloat() / maxOf(1, w - 1) - 0.5f - a.gradientMaskCenterX
                val ny = y.toFloat() / maxOf(1, h - 1) - 0.5f - a.gradientMaskCenterY
                val angle = Math.toRadians(a.gradientMaskAngle.toDouble())
                val projection = (nx * kotlin.math.cos(angle) + ny * kotlin.math.sin(angle)).toFloat()
                val edge = a.gradientMaskFeather.coerceIn(0.05f, 1f) * 0.5f
                ((0.5f - projection) / edge + 0.5f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
            } else 0f
            val radialWeight = if (a.radialMaskEnabled && a.radialMaskExposure != 0f) {
                val nx = x.toFloat() / maxOf(1, w - 1) - 0.5f - a.radialMaskCenterX
                val ny = y.toFloat() / maxOf(1, h - 1) - 0.5f - a.radialMaskCenterY
                val distance = kotlin.math.sqrt(nx * nx + ny * ny)
                val radius = a.radialMaskRadius.coerceIn(0.05f, 0.75f)
                val inner = radius * (1f - a.radialMaskFeather.coerceIn(0.05f, 1f))
                val t = ((radius - distance) / (radius - inner).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
                t * t * (3f - 2f * t)
            } else 0f
            val brushWeight = if (maskRow != null && brushMask != null) {
                val maskX = (x.toLong() * brushMask.width / w).toInt().coerceIn(0, brushMask.width - 1)
                ((maskRow[maskX] ushr 24) and 255) / 255f
            } else 0f
            val localExposure = Math.pow(2.0, (a.gradientMaskExposure * gradientWeight + a.radialMaskExposure * radialWeight + a.brushExposure * brushWeight).toDouble()).toFloat()
            var r = ((p shr 16) and 255).toFloat()
            var g = ((p shr 8) and 255).toFloat()
            var b = (p and 255).toFloat()
            if (a.sharpening > 0f || a.noiseReduction > 0f) {
                val left = row[(x - 1).coerceAtLeast(0)]
                val right = row[(x + 1).coerceAtMost(w - 1)]
                val up = rowAbove[x]
                val down = rowBelow[x]
                val neighborR = (((left shr 16) and 255) + ((right shr 16) and 255) + ((up shr 16) and 255) + ((down shr 16) and 255)) * .25f
                val neighborG = (((left shr 8) and 255) + ((right shr 8) and 255) + ((up shr 8) and 255) + ((down shr 8) and 255)) * .25f
                val neighborB = ((left and 255) + (right and 255) + (up and 255) + (down and 255)) * .25f
                val sharpen = a.sharpening * .9f
                val denoise = a.noiseReduction * .45f
                r += (r - neighborR) * sharpen
                g += (g - neighborG) * sharpen
                b += (b - neighborB) * sharpen
                r += (neighborR - r) * denoise
                g += (neighborG - g) * denoise
                b += (neighborB - b) * denoise
            }
            val luma = .2126f * r + .7152f * g + .0722f * b
            val shadowMask = 1f - (luma / 255f).coerceIn(0f, 1f)
            val highlightMask = (luma / 255f).coerceIn(0f, 1f)
            val midtoneMask = (1f - abs(luma / 255f - .5f) * 2f).coerceIn(0f, 1f)
            val tonal = (a.shadows * shadowMask * 42f) + (a.highlights * highlightMask * 42f) +
                (a.whites * highlightMask * 24f) + (a.blacks * shadowMask * 24f) +
                (a.toneShadows * shadowMask * 32f) + (a.toneMidtones * midtoneMask * 32f) +
                (a.toneHighlights * highlightMask * 32f)
            val combinedExposure = exposure * localExposure
            r = (r * combinedExposure + tonal - 128f) * a.contrast + 128f
            g = (g * combinedExposure + tonal - 128f) * a.contrast + 128f
            b = (b * combinedExposure + tonal - 128f) * a.contrast + 128f
            val warmth = a.temperature * 28f
            r += warmth + a.tint * 8f
            b -= warmth + a.tint * 8f
            g += a.tint * 4f
            val average = (r + g + b) / 3f
            val saturation = (a.saturation + a.vibrance * (1f - abs(luma - 128f) / 128f)).coerceIn(0f, 2.5f)
            r = average + (r - average) * saturation
            g = average + (g - average) * saturation
            b = average + (b - average) * saturation
            android.graphics.Color.RGBToHSV(
                r.roundToInt().coerceIn(0, 255),
                g.roundToInt().coerceIn(0, 255),
                b.roundToInt().coerceIn(0, 255),
                hsv
            )
            if (hsv[1] > .015f) {
                var hueShift = 0f
                var satShift = 0f
                var lumShift = 0f
                var totalWeight = 0f
                colorMixCenters.forEachIndexed { index, center ->
                    var distance = abs(hsv[0] - center)
                    distance = minOf(distance, 360f - distance)
                    val weight = (1f - distance / 42f).coerceIn(0f, 1f)
                    if (weight > 0f) {
                        val mix = a.colorMixer.getOrNull(index) ?: ColorMix()
                        hueShift += mix.hue * 0.36f * weight
                        satShift += mix.saturation * 0.01f * weight
                        lumShift += mix.luminance * 0.0025f * weight
                        totalWeight += weight
                    }
                }
                if (totalWeight > 0f) {
                    hsv[0] = (hsv[0] + hueShift).let { (it % 360f + 360f) % 360f }
                    hsv[1] = (hsv[1] + satShift).coerceIn(0f, 1f)
                    hsv[2] = (hsv[2] + lumShift).coerceIn(0f, 1f)
                    val mixed = android.graphics.Color.HSVToColor(hsv)
                    r = ((mixed shr 16) and 255).toFloat()
                    g = ((mixed shr 8) and 255).toFloat()
                    b = (mixed and 255).toFloat()
                }
            }
            val shadowGradeWeight = (1f - luma / 255f - a.colorGradeBalance * .35f).coerceIn(0f, 1f) * a.shadowTintAmount
            val highlightGradeWeight = (luma / 255f + a.colorGradeBalance * .35f).coerceIn(0f, 1f) * a.highlightTintAmount
            val shadowBlend = shadowGradeWeight * .22f
            val highlightBlend = highlightGradeWeight * .22f
            val midtoneWeight = (1f - abs(luma - 128f) / 128f).coerceIn(0f, 1f) * a.midtoneTintAmount
            val midtoneBlend = midtoneWeight * .18f
            val totalGradeBlend = shadowBlend + highlightBlend + midtoneBlend
            r = r * (1f - totalGradeBlend) + shadowTintR * shadowBlend + highlightTintR * highlightBlend + midtoneTintR * midtoneBlend
            g = g * (1f - totalGradeBlend) + shadowTintG * shadowBlend + highlightTintG * highlightBlend + midtoneTintG * midtoneBlend
            b = b * (1f - totalGradeBlend) + shadowTintB * shadowBlend + highlightTintB * highlightBlend + midtoneTintB * midtoneBlend
            val nx = (x.toFloat() / w - .5f) * 2f
            val ny = (y.toFloat() / h - .5f) * 2f
            val radius = kotlin.math.sqrt(nx * nx + ny * ny)
            val vignette = 1f - a.vignette * (radius * .55f).coerceIn(0f, .65f)
            r *= vignette; g *= vignette; b *= vignette
            if (a.grain > 0f) {
                val pixelIndex = y.toLong() * w + x
                val noise = (((pixelIndex * 1103515245L + 12345L) shr 16).toInt() and 255) / 127.5f - 1f
                val amount = noise * a.grain * 14f
                r += amount; g += amount; b += amount
            }
            if (a.clarity > 0f || a.dehaze > 0f) {
                val detail = (a.clarity * .08f + a.dehaze * .05f) * (luma - 128f)
                r += detail; g += detail; b += detail
            }
            row[x] = android.graphics.Color.argb(
                android.graphics.Color.alpha(p),
                r.roundToInt().coerceIn(0, 255),
                g.roundToInt().coerceIn(0, 255),
                b.roundToInt().coerceIn(0, 255)
            )
        }
        output.setPixels(row, 0, w, 0, y, w, 1)
    }
    completed = true
    return output
    } finally {
        if (outputBitmap != null && !completed && outputBitmap !== source && !outputBitmap.isRecycled) outputBitmap.recycle()
        if (croppedBitmap != null && croppedBitmap !== inputBitmap && croppedBitmap !== source && !croppedBitmap.isRecycled) croppedBitmap.recycle()
        if (inputBitmap != null && inputBitmap !== scaled && inputBitmap !== source && !inputBitmap.isRecycled) inputBitmap.recycle()
        if (brushMaskBitmap != null && !brushMaskBitmap!!.isRecycled) brushMaskBitmap!!.recycle()
        if (spotHealedBitmap != null && spotHealedBitmap !== source && !spotHealedBitmap!!.isRecycled) spotHealedBitmap!!.recycle()
        if (scaled !== source && !scaled.isRecycled) scaled.recycle()
    }
}


private fun applyWatermark(source: Bitmap, text: String): Bitmap {
    val output = source.copy(Bitmap.Config.ARGB_8888, true)
    var completed = false
    try {
        val label = text.trim().take(32)
        if (label.isNotEmpty()) {
            val canvas = AndroidCanvas(output)
            val margin = source.width * 0.035f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                alpha = 220
                textSize = minOf(source.width * 0.038f, source.height * 0.065f).coerceAtLeast(16f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                textAlign = Paint.Align.RIGHT
                setShadowLayer(source.width * 0.008f, 0f, source.width * 0.003f, android.graphics.Color.BLACK)
            }
            val maxWidth = (source.width - margin * 2f).coerceAtLeast(1f)
            val measured = paint.measureText(label)
            if (measured > maxWidth) paint.textScaleX = maxWidth / measured
            canvas.drawText(label, source.width - margin, source.height - margin, paint)
        }
        completed = true
        return output
    } finally {
        if (!completed && !output.isRecycled) output.recycle()
    }
}
private fun sampleWhiteBalance(bitmap: Bitmap, centerX: Int, centerY: Int): Pair<Float, Float> {
    val radius = 4
    var red = 0L
    var green = 0L
    var blue = 0L
    var count = 0L
    for (y in (centerY - radius).coerceAtLeast(0)..(centerY + radius).coerceAtMost(bitmap.height - 1)) {
        for (x in (centerX - radius).coerceAtLeast(0)..(centerX + radius).coerceAtMost(bitmap.width - 1)) {
            val pixel = bitmap.getPixel(x, y)
            red += (pixel shr 16) and 255
            green += (pixel shr 8) and 255
            blue += pixel and 255
            count++
        }
    }
    if (count == 0L) return 0f to 0f
    val r = red.toFloat() / count
    val g = green.toFloat() / count
    val b = blue.toFloat() / count
    val temperatureCorrection = ((b - r) / 56f).coerceIn(-1f, 1f)
    val tintCorrection = (((r + b) * .5f - g) / 12f).coerceIn(-1f, 1f)
    return temperatureCorrection to tintCorrection
}
private fun applyExifRotation(context: android.content.Context, uri: Uri, bitmap: Bitmap): Bitmap {
    return try {
        val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).let { it.rotationDegrees to it.isFlipped }
        } ?: (0 to false)
        val (rotation, flipped) = orientation
        if (rotation == 0 && !flipped) return bitmap
        val matrix = android.graphics.Matrix().apply {
            postRotate(rotation.toFloat())
            if (flipped) postScale(-1f, 1f)
        }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also { oriented ->
            if (oriented !== bitmap && !bitmap.isRecycled) bitmap.recycle()
        }
    } catch (error: OutOfMemoryError) {
        // Release the decoded source before the caller retries with a smaller sample.
        if (!bitmap.isRecycled) bitmap.recycle()
        throw error
    } catch (_: Exception) {
        bitmap
    }
}

private object NativeDngDecoder {
    private val libraryLoaded = try {
        System.loadLibrary("prostudiodecoder")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    external fun nativeDecode(fileDescriptor: Int, maxDimension: Int): Bitmap?

    fun decode(context: android.content.Context, uri: Uri): Bitmap? {
        if (!libraryLoaded || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                nativeDecode(descriptor.fd, 4096)
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        } catch (_: LinkageError) {
            null
        }
    }
}

private fun isDngPhoto(context: android.content.Context, uri: Uri): Boolean {
    return try {
        val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        val displayName = queryImageSourceDetails(context, uri).first?.lowercase().orEmpty()
        mimeType.contains("dng") || displayName.endsWith(".dng")
    } catch (_: Exception) {
        false
    }
}

private fun decodePhotoBitmap(context: android.content.Context, uri: Uri): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isDngPhoto(context, uri)) {
        val rawDecoded = NativeDngDecoder.decode(context, uri)
        if (rawDecoded != null) return applyExifRotation(context, uri, rawDecoded)
    }

    try {
        val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        if (decoded != null) return applyExifRotation(context, uri, decoded)
        val platformDecoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeWithPlatformImageDecoder(context, uri) else null
        if (platformDecoded != null) return platformDecoded
        return null
    } catch (_: OutOfMemoryError) {
        // Retry at a reduced size only when a full-resolution decode exceeds available memory.
    } catch (_: Exception) {
        val platformDecoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodeWithPlatformImageDecoder(context, uri)
        } else null
        if (platformDecoded != null) return platformDecoded
    }

    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 2
        while (bounds.outWidth / sampleSize > 4096 || bounds.outHeight / sampleSize > 4096) {
            sampleSize *= 2
        }
        var decoded: Bitmap? = null
        while (decoded == null && sampleSize <= 16384) {
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            decoded = try {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            } catch (_: OutOfMemoryError) {
                null
            }
            if (decoded == null) sampleSize *= 2
        }
        decoded?.let { applyExifRotation(context, uri, it) }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
private fun decodeWithPlatformImageDecoder(context: android.content.Context, uri: Uri): Bitmap? {
    return try {
        val imageSource = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
        android.graphics.ImageDecoder.decodeBitmap(imageSource) { decoder, imageInfo, _ ->
            val largestSide = maxOf(imageInfo.size.width, imageInfo.size.height)
            var sampleSize = 1
            while (largestSide / sampleSize > 4096) sampleSize *= 2
            decoder.setTargetSampleSize(sampleSize)
            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }
}

private fun queryImageExifDetails(context: android.content.Context, uri: Uri): List<Pair<String, String>> {
    return try {
        val exif = context.contentResolver.openInputStream(uri)?.use { ExifInterface(it) } ?: return emptyList()
        val fields = listOf(
            "Date taken" to ExifInterface.TAG_DATETIME_ORIGINAL,
            "Camera make" to ExifInterface.TAG_MAKE,
            "Camera model" to ExifInterface.TAG_MODEL,
            "Lens" to ExifInterface.TAG_LENS_MODEL,
            "ISO" to ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            "Exposure" to ExifInterface.TAG_EXPOSURE_TIME,
            "Aperture" to ExifInterface.TAG_F_NUMBER,
            "Focal length" to ExifInterface.TAG_FOCAL_LENGTH
        )
        fields.mapNotNull { (label, tag) ->
            exif.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let { label to it }
        }
    } catch (_: Exception) { emptyList() }
}
private fun queryImageSourceDetails(context: android.content.Context, uri: Uri): Pair<String?, Long?> {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null to null
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            val name = if (nameIndex >= 0) cursor.getString(nameIndex) else null
            val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else null
            name to size
        } ?: (null to null)
    } catch (_: Exception) {
        null to null
    }
}

private fun formatImageFileSize(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024L -> String.format("%.0f KB", bytes / 1024f)
        else -> "$bytes bytes"
    }
}

private const val EXPORT_SETTINGS_PREFS = "lumen_export_settings"
private const val SAVED_PROJECTS_PREFS = "lumen_saved_projects"
private const val SAVED_PROJECTS_KEY = "projects"

private fun persistSavedProjects(context: android.content.Context, projects: List<SavedProject>) {
    try {
        val array = JSONArray()
        projects.forEach { project ->
            array.put(JSONObject().apply {
                put("id", project.id)
                put("name", project.name)
                put("uri", project.uri.toString())
                put("values", adjustmentsToJson(project.values))
                put("updatedAt", project.updatedAt)
            })
        }
        context.getSharedPreferences(SAVED_PROJECTS_PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putString(SAVED_PROJECTS_KEY, array.toString()).apply()
    } catch (_: Exception) { }
}

private fun loadSavedProjects(context: android.content.Context): List<SavedProject> {
    return try {
        val raw = context.getSharedPreferences(SAVED_PROJECTS_PREFS, android.content.Context.MODE_PRIVATE)
            .getString(SAVED_PROJECTS_KEY, null) ?: return emptyList()
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val uri = Uri.parse(item.optString("uri")).takeIf { it.scheme == "content" } ?: continue
                val values = item.optJSONObject("values")?.let(::jsonToAdjustments) ?: continue
                add(SavedProject(
                    id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    name = item.optString("name").ifBlank { "Project ${index + 1}" },
                    uri = uri,
                    values = values,
                    updatedAt = item.optLong("updatedAt", 0L)
                ))
            }
        }
    } catch (_: Exception) { emptyList() }
}

private const val EDITING_SESSION_PREFS = "lumen_editing_session"
private const val EDITING_SESSION_KEY = "last_project"

private fun persistEditingSession(context: android.content.Context, uri: Uri, values: Adjustments) {
    try {
        val session = JSONObject().apply {
            put("uri", uri.toString())
            put("values", adjustmentsToJson(values))
            put("updatedAt", System.currentTimeMillis())
        }
        context.getSharedPreferences(EDITING_SESSION_PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putString(EDITING_SESSION_KEY, session.toString()).apply()
    } catch (_: Exception) { }
}

private fun loadEditingSession(context: android.content.Context): Pair<Uri, Adjustments>? {
    return try {
        val raw = context.getSharedPreferences(EDITING_SESSION_PREFS, android.content.Context.MODE_PRIVATE)
            .getString(EDITING_SESSION_KEY, null) ?: return null
        val session = JSONObject(raw)
        val uri = Uri.parse(session.optString("uri")).takeIf { it.scheme == "content" } ?: return null
        val values = session.optJSONObject("values")?.let(::jsonToAdjustments) ?: Adjustments()
        uri to values
    } catch (_: Exception) { null }
}
private const val CUSTOM_LOOKS_PREFS = "lumen_custom_looks"
private const val CUSTOM_LOOKS_KEY = "saved_looks"

private fun adjustmentsToJson(a: Adjustments): JSONObject = JSONObject().apply {
    put("exposure", a.exposure); put("contrast", a.contrast)
    put("highlights", a.highlights); put("shadows", a.shadows)
    put("whites", a.whites); put("blacks", a.blacks)
    put("toneShadows", a.toneShadows); put("toneMidtones", a.toneMidtones)
    put("toneHighlights", a.toneHighlights); put("temperature", a.temperature)
    put("tint", a.tint); put("saturation", a.saturation); put("vibrance", a.vibrance)
    put("clarity", a.clarity); put("dehaze", a.dehaze); put("vignette", a.vignette)
    put("grain", a.grain); put("sharpening", a.sharpening); put("noiseReduction", a.noiseReduction)
    put("shadowTintHue", a.shadowTintHue); put("shadowTintAmount", a.shadowTintAmount)
    put("highlightTintHue", a.highlightTintHue); put("highlightTintAmount", a.highlightTintAmount)
    put("midtoneTintHue", a.midtoneTintHue); put("midtoneTintAmount", a.midtoneTintAmount)
    put("colorGradeBalance", a.colorGradeBalance); put("rotation", a.rotation)
    put("rotationFine", a.rotationFine); put("flipHorizontal", a.flipHorizontal)
    put("flipVertical", a.flipVertical); put("cropRatio", a.cropRatio)
    put("cropOffsetX", a.cropOffsetX); put("cropOffsetY", a.cropOffsetY)
    put("perspectiveHorizontal", a.perspectiveHorizontal); put("perspectiveVertical", a.perspectiveVertical)
    put("colorMixer", JSONArray().apply {
        a.colorMixer.forEach { mix ->
            put(JSONObject().apply {
                put("hue", mix.hue); put("saturation", mix.saturation); put("luminance", mix.luminance)
            })
        }
    })
    put("gradientMaskEnabled", a.gradientMaskEnabled)
    put("gradientMaskCenterX", a.gradientMaskCenterX)
    put("gradientMaskCenterY", a.gradientMaskCenterY)
    put("gradientMaskAngle", a.gradientMaskAngle)
    put("gradientMaskFeather", a.gradientMaskFeather)
    put("gradientMaskExposure", a.gradientMaskExposure)
    put("radialMaskEnabled", a.radialMaskEnabled)
    put("radialMaskCenterX", a.radialMaskCenterX)
    put("radialMaskCenterY", a.radialMaskCenterY)
    put("radialMaskRadius", a.radialMaskRadius)
    put("radialMaskFeather", a.radialMaskFeather)
    put("radialMaskExposure", a.radialMaskExposure)
    put("brushMaskEnabled", a.brushMaskEnabled)
    put("brushExposure", a.brushExposure)
    put("brushSize", a.brushSize)
    put("brushFeather", a.brushFeather)
    put("spotRemovalEnabled", a.spotRemovalEnabled); put("spotRemovalRadius", a.spotRemovalRadius)
    put("spotRepairs", JSONArray().apply {
        a.spotRepairs.takeLast(40).forEach { spot -> put(JSONObject().apply {
            put("x", spot.x); put("y", spot.y); put("radius", spot.radius)
            put("sourceOffsetX", spot.sourceOffsetX); put("sourceOffsetY", spot.sourceOffsetY)
        }) }
    })
    put("brushStrokes", JSONArray().apply {
        a.brushStrokes.takeLast(40).forEach { stroke ->
            put(JSONObject().apply {
                put("size", stroke.size)
                put("feather", stroke.feather)
                put("erase", stroke.erase)
                put("points", JSONArray().apply {
                    stroke.points.take(300).forEach { point -> put(JSONArray().put(point.x).put(point.y)) }
                })
            })
        }
    })
}

private fun jsonToAdjustments(json: JSONObject): Adjustments {
    val mixerJson = json.optJSONArray("colorMixer")
    val mixer = if (mixerJson == null) List(8) { ColorMix() } else
        List(8) { index ->
            val item = mixerJson.optJSONObject(index) ?: JSONObject()
            ColorMix(
                hue = item.optDouble("hue", 0.0).toFloat(),
                saturation = item.optDouble("saturation", 0.0).toFloat(),
                luminance = item.optDouble("luminance", 0.0).toFloat()
            )
        }
    return Adjustments(
        exposure = json.optDouble("exposure", 0.0).toFloat(),
        contrast = json.optDouble("contrast", 1.0).toFloat(),
        highlights = json.optDouble("highlights", 0.0).toFloat(),
        shadows = json.optDouble("shadows", 0.0).toFloat(),
        whites = json.optDouble("whites", 0.0).toFloat(),
        blacks = json.optDouble("blacks", 0.0).toFloat(),
        toneShadows = json.optDouble("toneShadows", 0.0).toFloat(),
        toneMidtones = json.optDouble("toneMidtones", 0.0).toFloat(),
        toneHighlights = json.optDouble("toneHighlights", 0.0).toFloat(),
        temperature = json.optDouble("temperature", 0.0).toFloat(),
        tint = json.optDouble("tint", 0.0).toFloat(),
        saturation = json.optDouble("saturation", 1.0).toFloat(),
        vibrance = json.optDouble("vibrance", 0.0).toFloat(),
        clarity = json.optDouble("clarity", 0.0).toFloat(),
        dehaze = json.optDouble("dehaze", 0.0).toFloat(),
        vignette = json.optDouble("vignette", 0.0).toFloat(),
        grain = json.optDouble("grain", 0.0).toFloat(),
        sharpening = json.optDouble("sharpening", 0.0).toFloat(),
        noiseReduction = json.optDouble("noiseReduction", 0.0).toFloat(),
        shadowTintHue = json.optDouble("shadowTintHue", 220.0).toFloat(),
        shadowTintAmount = json.optDouble("shadowTintAmount", 0.0).toFloat(),
        highlightTintHue = json.optDouble("highlightTintHue", 45.0).toFloat(),
        highlightTintAmount = json.optDouble("highlightTintAmount", 0.0).toFloat(),
        midtoneTintHue = json.optDouble("midtoneTintHue", 35.0).toFloat(),
        midtoneTintAmount = json.optDouble("midtoneTintAmount", 0.0).toFloat(),
        colorGradeBalance = json.optDouble("colorGradeBalance", 0.0).toFloat(),
        rotation = json.optInt("rotation", 0),
        rotationFine = json.optDouble("rotationFine", 0.0).toFloat(),
        flipHorizontal = json.optBoolean("flipHorizontal", false),
        flipVertical = json.optBoolean("flipVertical", false),
        cropRatio = json.optDouble("cropRatio", 0.0).toFloat(),
        cropOffsetX = json.optDouble("cropOffsetX", 0.0).toFloat(),
        cropOffsetY = json.optDouble("cropOffsetY", 0.0).toFloat(),
        perspectiveHorizontal = json.optDouble("perspectiveHorizontal", 0.0).toFloat().coerceIn(-1f, 1f),
        perspectiveVertical = json.optDouble("perspectiveVertical", 0.0).toFloat().coerceIn(-1f, 1f),
        colorMixer = mixer,
        gradientMaskEnabled = json.optBoolean("gradientMaskEnabled", false),
        gradientMaskCenterX = json.optDouble("gradientMaskCenterX", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
        gradientMaskCenterY = json.optDouble("gradientMaskCenterY", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
        gradientMaskAngle = json.optDouble("gradientMaskAngle", 0.0).toFloat().coerceIn(-180f, 180f),
        gradientMaskFeather = json.optDouble("gradientMaskFeather", 0.55).toFloat().coerceIn(0.05f, 1f),
        gradientMaskExposure = json.optDouble("gradientMaskExposure", 0.0).toFloat().coerceIn(-2f, 2f),
        radialMaskEnabled = json.optBoolean("radialMaskEnabled", false),
        radialMaskCenterX = json.optDouble("radialMaskCenterX", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
        radialMaskCenterY = json.optDouble("radialMaskCenterY", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
        radialMaskRadius = json.optDouble("radialMaskRadius", 0.35).toFloat().coerceIn(0.05f, 0.75f),
        radialMaskFeather = json.optDouble("radialMaskFeather", 0.5).toFloat().coerceIn(0.05f, 1f),
        radialMaskExposure = json.optDouble("radialMaskExposure", 0.0).toFloat().coerceIn(-2f, 2f),
        spotRemovalRadius = json.optDouble("spotRemovalRadius", 0.028).toFloat().coerceIn(0.008f, 0.09f),
        spotRemovalEnabled = json.optBoolean("spotRemovalEnabled", false),
        spotRepairs = json.optJSONArray("spotRepairs")?.let { spots -> buildList {
            for (index in 0 until minOf(spots.length(), 40)) {
                val item = spots.optJSONObject(index) ?: continue
                add(SpotRepair(item.optDouble("x", 0.5).toFloat().coerceIn(0f,1f), item.optDouble("y",0.5).toFloat().coerceIn(0f,1f), item.optDouble("radius",0.028).toFloat().coerceIn(0.008f,0.09f), item.optDouble("sourceOffsetX",0.05).toFloat().coerceIn(-1f,1f), item.optDouble("sourceOffsetY",0.0).toFloat().coerceIn(-1f,1f)))
            }
        } } ?: emptyList(),
        brushMaskEnabled = json.optBoolean("brushMaskEnabled", false),
        brushExposure = json.optDouble("brushExposure", 0.0).toFloat().coerceIn(-2f, 2f),
        brushSize = json.optDouble("brushSize", 0.045).toFloat().coerceIn(0.005f, 0.14f),
        brushFeather = json.optDouble("brushFeather", 0.45).toFloat().coerceIn(0f, 1f),
        brushStrokes = json.optJSONArray("brushStrokes")?.let { strokes ->
            buildList {
                for (index in 0 until minOf(strokes.length(), 40)) {
                    val item = strokes.optJSONObject(index) ?: continue
                    val pointsJson = item.optJSONArray("points") ?: continue
                    val points = buildList {
                        for (pointIndex in 0 until minOf(pointsJson.length(), 300)) {
                            val pair = pointsJson.optJSONArray(pointIndex) ?: continue
                            add(BrushPoint(pair.optDouble(0, -1.0).toFloat().coerceIn(0f, 1f), pair.optDouble(1, -1.0).toFloat().coerceIn(0f, 1f)))
                        }
                    }
                    if (points.isNotEmpty()) add(BrushStroke(
                        points,
                        item.optDouble("size", 0.045).toFloat().coerceIn(0.005f, 0.14f),
                        item.optDouble("feather", 0.45).toFloat().coerceIn(0f, 1f),
                        item.optBoolean("erase", false)
                    ))
                }
            }
        } ?: emptyList()
    )
}

private fun persistCustomLooks(context: android.content.Context, looks: List<Look>) {
    try {
        val array = JSONArray()
        looks.forEach { look ->
            array.put(JSONObject().apply {
                put("name", look.name)
                put("values", adjustmentsToJson(look.values))
            })
        }
        context.getSharedPreferences(CUSTOM_LOOKS_PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putString(CUSTOM_LOOKS_KEY, array.toString()).apply()
    } catch (_: Exception) {
        // Keep the current in-memory list; a later save can retry persistence.
    }
}

private fun loadCustomLooks(context: android.content.Context): List<Look> {
    return try {
        val raw = context.getSharedPreferences(CUSTOM_LOOKS_PREFS, android.content.Context.MODE_PRIVATE)
            .getString(CUSTOM_LOOKS_KEY, null) ?: return emptyList()
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val name = item.optString("name").takeIf { it.isNotBlank() } ?: "My Look ${index + 1}"
                val values = item.optJSONObject("values") ?: continue
                add(Look(name, jsonToAdjustments(values)))
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun copySafeCameraMetadata(context: android.content.Context, sourceUri: Uri, destinationUri: Uri) {
    try {
        val sourceExif = context.contentResolver.openInputStream(sourceUri)?.use { ExifInterface(it) } ?: return
        val safeTags = listOf(
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_LENS_MODEL,
            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_WHITE_BALANCE,
            ExifInterface.TAG_FLASH
        )
        val descriptor = context.contentResolver.openFileDescriptor(destinationUri, "rw") ?: return
        descriptor.use {
            val destinationExif = ExifInterface(it.fileDescriptor)
            safeTags.forEach { tag ->
                sourceExif.getAttribute(tag)?.takeIf(String::isNotBlank)?.let { value ->
                    destinationExif.setAttribute(tag, value)
                }
            }
            destinationExif.saveAttributes()
        }
    } catch (_: Exception) { }
}

private fun savePhoto(context: android.content.Context, bitmap: Bitmap, format: String, quality: Int, sourceUri: Uri?, preserveCameraMetadata: Boolean, requestedName: String): Boolean {
    val resolver = context.contentResolver
    var insertedUri: Uri? = null
    return try {
        val extension = when (format) {
            "PNG" -> "png"
            "WEBP" -> "webp"
            else -> "jpg"
        }
        val mimeType = when (format) {
            "PNG" -> "image/png"
            "WEBP" -> "image/webp"
            else -> "image/jpeg"
        }
        val compressFormat = when (format) {
            "PNG" -> Bitmap.CompressFormat.PNG
            "WEBP" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            else -> Bitmap.CompressFormat.JPEG
        }
        val values = ContentValues().apply {
            val cleanedName = requestedName.trim()
                .replace(Regex("[^\\p{L}\\p{N} _-]"), "_")
                .replace(Regex("\\s+"), "_")
                .trim('_', '-', ' ')
                .take(40)
            val safeName = cleanedName.ifBlank { "Lumen_${System.currentTimeMillis()}" }
            put(MediaStore.Images.Media.DISPLAY_NAME, "$safeName.$extension")
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Lumen Studio")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        insertedUri = uri
        val compressionQuality = if (format == "WEBP" && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            quality.coerceIn(70, 99)
        } else {
            quality.coerceIn(70, 100)
        }
        val success = resolver.openOutputStream(uri)?.use { bitmap.compress(compressFormat, compressionQuality, it) } ?: false
        if (!success) {
            resolver.delete(uri, null, null)
            insertedUri = null
            return false
        }
        if (format == "JPEG" && preserveCameraMetadata && sourceUri != null) {
            copySafeCameraMetadata(context, sourceUri, uri)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val ready = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            if (resolver.update(uri, ready, null, null) <= 0) {
                resolver.delete(uri, null, null)
                insertedUri = null
                return false
            }
        }
        insertedUri = null
        true
    } catch (error: OutOfMemoryError) {
        insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
        throw error
    } catch (_: Exception) {
        insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
        false
    }
}
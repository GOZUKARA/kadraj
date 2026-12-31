package com.sa.kadraj

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as UiColor

private val Night = UiColor(0xFF1B1619)
private val Brass = UiColor(0xFFC2A15A)
private val Paper = UiColor(0xFFE8DFD3)

class MainActivity : ComponentActivity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var camera: LifecycleCameraController
    private var granted by mutableStateOf(false)
    private var busy by mutableStateOf(false)
    private val ask = registerForActivityResult(ActivityResultContracts.RequestPermission()) { start(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        camera = LifecycleCameraController(this)
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) start(true)
        else ask.launch(Manifest.permission.CAMERA)
        setContent {
            MaterialTheme(darkColorScheme(primary = Brass, background = Night, surface = Night, onSurface = Paper)) {
                Surface(Modifier.fillMaxSize()) { if (granted) Screen() else Permission() }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    private fun start(allowed: Boolean) {
        granted = allowed
        if (allowed) camera.bindToLifecycle(this)
    }

    @Composable
    private fun Permission() = Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(stringResource(R.string.permission))
        Button({ ask.launch(Manifest.permission.CAMERA) }) { Text(stringResource(R.string.allow)) }
    }

    private fun applyExposure(ev: Float) {
        val state = camera.cameraInfo?.exposureState ?: return
        if (!state.isExposureCompensationSupported) return
        val index = (ev / state.exposureCompensationStep.toFloat()).roundToInt()
        val range = state.exposureCompensationRange
        camera.cameraControl?.setExposureCompensationIndex(index.coerceIn(range.lower, range.upper))
    }

    @Composable
    private fun Screen() {
        var selected by remember { mutableStateOf(LOOKS[0]) }
        var look by remember { mutableStateOf(LOOKS[0]) }
        var adjusting by remember { mutableStateOf(false) }
        LaunchedEffect(look.ev) { applyExposure(look.ev) }

        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f), Alignment.Center) {
                Viewfinder(look)
            }
            Text(look.tip, Modifier.padding(8.dp), color = Paper)
            if (adjusting) Column(Modifier.height(180.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
                Control(R.string.exposure, look.ev, -2f..2f) { look = look.copy(ev = it) }
                Control(R.string.saturation, look.sat, 0f..1.6f) { look = look.copy(sat = it) }
                Control(R.string.contrast, look.con, .7f..1.5f) { look = look.copy(con = it) }
                Control(R.string.warmth, look.warm, -.25f..(.25f)) { look = look.copy(warm = it) }
                Control(R.string.grain, look.grain, 0f..(.4f)) { look = look.copy(grain = it) }
                Control(R.string.vignette, look.vignette, 0f..(.8f)) { look = look.copy(vignette = it) }
                TextButton({ look = selected }) { Text(stringResource(R.string.reset)) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                items(LOOKS) { item ->
                    FilterChip(item.name == selected.name, { selected = item; look = item }, { Text(item.name) })
                }
            }
            Row(Modifier.padding(12.dp), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                TextButton({ adjusting = !adjusting }) { Text(stringResource(R.string.adjust)) }
                Button({ shoot(look) }, enabled = !busy) { Text(stringResource(R.string.shoot)) }
            }
        }
    }

    @Composable
    private fun Control(label: Int, value: Float, range: ClosedFloatingPointRange<Float>, change: (Float) -> Unit) {
        Text(stringResource(label))
        Slider(value, change, valueRange = range)
    }

    @Composable
    private fun Viewfinder(look: Look) {
        Box(Modifier.aspectRatio(.75f).drawWithContent {
            drawContent()
            val w = minOf(size.width, size.height * look.ratio)
            val h = w / look.ratio
            val x = (size.width - w) / 2
            val y = (size.height - h) / 2
            drawRect(Brush.radialGradient(.5f to UiColor.Transparent, 1f to UiColor.Black.copy(alpha = look.vignette),
                radius = maxOf(w, h) * .65f), Offset(x, y), Size(w, h))
            drawRect(Night, size = Size(size.width, y))
            drawRect(Night, Offset(0f, y + h), Size(size.width, y))
            drawRect(Night, size = Size(x, size.height))
            drawRect(Night, Offset(x + w, 0f), Size(x, size.height))
        }) {
            AndroidView({ context ->
                FrameLayout(context).apply {
                    addView(PreviewView(context).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FIT_CENTER
                        controller = camera
                    })
                }
            }, Modifier.fillMaxSize(), update = {
                it.setLayerType(View.LAYER_TYPE_HARDWARE, Paint().apply { colorFilter = ColorMatrixColorFilter(look.matrix()) })
            })
        }
    }

    private fun shoot(look: Look) {
        busy = true
        applyExposure(look.ev)
        camera.takePicture(worker, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val result = runCatching {
                    image.use { save(render(it.toBitmap(), it.imageInfo.rotationDegrees, look)) }
                }
                report(result.isSuccess)
            }
            override fun onError(exception: ImageCaptureException) = report(false)
        })
    }

    private fun save(bitmap: Bitmap) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Kadraj_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Kadraj")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = checkNotNull(contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
        try {
            checkNotNull(contentResolver.openOutputStream(uri)).use {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it))
            }
            contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            contentResolver.delete(uri, null, null)
            throw e
        }
    }

    private fun report(ok: Boolean) = runOnUiThread {
        busy = false
        Toast.makeText(this, if (ok) R.string.saved else R.string.failed, Toast.LENGTH_SHORT).show()
    }
}

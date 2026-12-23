package com.capybanana.tripbunch.feature.members.scan.components

import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.io.IOException
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import androidx.camera.core.CameraState as XCameraState

/**
 * SCR-031 live feed: CameraX preview + on-device QR decode of every frame (FR-11, frames never leave the device).
 * Reports torch availability once bound, "camera busy" (E6) and torch failures.
 */
@Composable
internal fun CameraFeed(
    torchOn: Boolean,
    onBound: (hasTorch: Boolean) -> Unit,
    onQr: (String) -> Unit,
    onBusy: () -> Unit,
    onTorchFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    val currentOnQr by rememberUpdatedState(onQr)
    val currentOnBound by rememberUpdatedState(onBound)
    val currentOnBusy by rememberUpdatedState(onBusy)

    DisposableEffect(owner) {
        val analyzer = Executors.newSingleThreadExecutor()
        val main = ContextCompat.getMainExecutor(context)
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var disposed = false
        providerFuture.addListener({
            if (disposed) return@addListener
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            analysis.setAnalyzer(analyzer) { image -> image.use { decodeFrame(it) }?.let { text -> main.execute { currentOnQr(text) } } }
            provider.unbindAll()
            // Tablets / Chromebooks may only have a front camera.
            val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
            val bound = provider.bindToLifecycle(owner, selector, preview, analysis)
            bound.cameraInfo.cameraState.observe(owner) { state ->
                val code = state.error?.code
                if (code == XCameraState.ERROR_CAMERA_IN_USE || code == XCameraState.ERROR_MAX_CAMERAS_IN_USE) currentOnBusy()
            }
            camera = bound
            currentOnBound(bound.cameraInfo.hasFlashUnit())
        }, main)
        onDispose {
            disposed = true
            if (providerFuture.isDone) providerFuture.get().unbindAll()
            analyzer.shutdown()
        }
    }
    LaunchedEffect(camera, torchOn) {
        val control = camera?.cameraControl ?: return@LaunchedEffect
        val result = control.enableTorch(torchOn)
        result.addListener({
            try {
                result.get()
            } catch (e: ExecutionException) {
                if (torchOn && e.cause !is CameraControl.OperationCanceledException) onTorchFailed()
            }
        }, ContextCompat.getMainExecutor(context))
    }
    AndroidView({ previewView }, modifier.fillMaxSize())
}

/** Reads a QR from a picked image, on device only; null when none is found (or the file can't be read). */
internal fun decodeQrFromImage(context: Context, uri: Uri): String? {
    val bitmap = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            // Large photos are downsampled so the pixel copy stays small; a QR stays readable at this size.
            decoder.setTargetSampleSize(maxOf(1, maxOf(info.size.width, info.size.height) / MAX_IMAGE_SIDE))
        }
    } catch (e: IOException) {
        return null
    }
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return decodeQr(RGBLuminanceSource(bitmap.width, bitmap.height, pixels), tryHarder = true)
}

/** Luminance (Y plane) of a camera frame; QR decoding is rotation-independent so the frame is not rotated. */
private fun decodeFrame(image: ImageProxy): String? {
    val plane = image.planes[0]
    val bytes = ByteArray(plane.buffer.remaining()).also { plane.buffer.get(it) }
    return decodeQr(PlanarYUVLuminanceSource(bytes, plane.rowStride, image.height, 0, 0, image.width, image.height, false), tryHarder = false)
}

private fun decodeQr(source: LuminanceSource, tryHarder: Boolean): String? = try {
    val hints = if (tryHarder) mapOf(DecodeHintType.TRY_HARDER to true) else null
    QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), hints).text
} catch (e: ReaderException) {
    null
}

private const val MAX_IMAGE_SIDE = 2048

package com.example.healthmate.screens.heartrate

import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors

/**
 * Bật camera sau + đèn flash và gửi độ sáng trung bình kênh đỏ / xanh lá của
 * từng khung hình cho [onFrame]. Không hiển thị gì: chỉ chạy khi [active] = true.
 */
@Composable
fun PpgCamera(
    active: Boolean,
    onFrame: (timestampMs: Long, redMean: Double, greenMean: Double) -> Unit,
    onNoFlash: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val frameCallback by rememberUpdatedState(onFrame)
    val noFlashCallback by rememberUpdatedState(onNoFlash)

    DisposableEffect(active, lifecycleOwner) {
        if (!active) return@DisposableEffect onDispose { }

        val executor = Executors.newSingleThreadExecutor()
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false

        providerFuture.addListener({
            if (disposed) return@addListener
            val cameraProvider = providerFuture.get()
            provider = cameraProvider

            val analysis = ImageAnalysis.Builder()
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(320, 240),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()
                )
                .build()

            analysis.setAnalyzer(executor) { image ->
                try {
                    val (red, green) = meanRedGreen(image)
                    // timestamp của cảm biến tính bằng nano giây
                    frameCallback(image.imageInfo.timestamp / 1_000_000L, red, green)
                } finally {
                    image.close()
                }
            }

            try {
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, analysis
                )
                if (camera.cameraInfo.hasFlashUnit()) camera.cameraControl.enableTorch(true)
                else noFlashCallback()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            provider?.unbindAll()   // tắt camera và đèn flash
            executor.shutdown()
        }
    }
}

/** Độ sáng trung bình (0..255) kênh đỏ và xanh lá ở vùng giữa ảnh RGBA. */
private fun meanRedGreen(image: ImageProxy): Pair<Double, Double> {
    val plane = image.planes[0]
    val buffer = plane.buffer
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val w = image.width
    val h = image.height

    var sumR = 0L
    var sumG = 0L
    var count = 0
    // Lấy mẫu thưa (mỗi 4 điểm ảnh) ở nửa giữa ảnh — đủ chính xác và nhanh
    var y = h / 4
    while (y < h * 3 / 4) {
        var x = w / 4
        while (x < w * 3 / 4) {
            val i = y * rowStride + x * pixelStride
            sumR += buffer.get(i).toInt() and 0xFF
            sumG += buffer.get(i + 1).toInt() and 0xFF
            count++
            x += 4
        }
        y += 4
    }
    return if (count == 0) 0.0 to 0.0
    else sumR.toDouble() / count to sumG.toDouble() / count
}

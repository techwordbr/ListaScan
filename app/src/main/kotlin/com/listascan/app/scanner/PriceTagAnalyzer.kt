package com.listascan.app.scanner

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.listascan.app.data.OcrLine
import com.listascan.app.data.ParsedPriceTag
import java.util.concurrent.atomic.AtomicBoolean

class PriceTagAnalyzer(
  private val onTagDetected: (ParsedPriceTag?) -> Unit,
  private val onAnalyzerError: (String) -> Unit = {},
) : ImageAnalysis.Analyzer {

  @Volatile
  private var recognizer: TextRecognizer? = null
  private val isProcessing = AtomicBoolean(false)
  private val isClosed = AtomicBoolean(false)
  private val reportedInitError = AtomicBoolean(false)
  private var lastProcessedTimestampMs = 0L

  private fun getOrCreateRecognizer(): TextRecognizer? {
    if (isClosed.get()) return null
    recognizer?.let { return it }
    return synchronized(this) {
      if (isClosed.get()) return null
      recognizer ?: runCatching {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
      }.onFailure { err ->
        if (reportedInitError.compareAndSet(false, true)) {
          onAnalyzerError("Erro ao iniciar o leitor de texto: ${err.localizedMessage ?: "tente novamente"}")
        }
      }.getOrNull()?.also { recognizer = it }
    }
  }

  @OptIn(ExperimentalGetImage::class)
  override fun analyze(imageProxy: ImageProxy) {
    if (isClosed.get()) {
      imageProxy.close()
      return
    }

    val now = System.currentTimeMillis()
    if (now - lastProcessedTimestampMs < MIN_INTERVAL_MS || !isProcessing.compareAndSet(false, true)) {
      imageProxy.close()
      return
    }
    lastProcessedTimestampMs = now

    try {
      val mediaImage = imageProxy.image
      if (mediaImage == null) {
        isProcessing.set(false)
        imageProxy.close()
        return
      }

      val client = getOrCreateRecognizer()
      if (client == null) {
        isProcessing.set(false)
        imageProxy.close()
        return
      }

      val rotation = imageProxy.imageInfo.rotationDegrees
      val inputImage = InputImage.fromMediaImage(mediaImage, rotation)

      val orientedWidth = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
      val orientedHeight = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height

      client.process(inputImage)
        .addOnSuccessListener { visionText ->
          if (!isClosed.get()) {
            val parsed = runCatching {
              extractBestTag(visionText, orientedWidth, orientedHeight)
            }.getOrNull()
            onTagDetected(parsed)
          }
        }
        .addOnFailureListener {
          if (!isClosed.get()) {
            onTagDetected(null)
          }
        }
        .addOnCompleteListener {
          isProcessing.set(false)
          runCatching { imageProxy.close() }
        }
    } catch (_: Throwable) {
      isProcessing.set(false)
      runCatching { imageProxy.close() }
    }
  }

  private fun extractBestTag(
    visionText: Text,
    imageWidth: Int,
    imageHeight: Int,
  ): ParsedPriceTag? {
    val positioned = mutableListOf<PositionedOcrLine>()
    for (block in visionText.textBlocks) {
      for (line in block.lines) {
        val box = line.boundingBox
        positioned.add(
          PositionedOcrLine(
            line = OcrLine(
              text = line.text,
              top = box?.top ?: 0,
              left = box?.left ?: 0,
              height = box?.height() ?: 20,
              width = box?.width() ?: 100,
            ),
            box = box?.let { BoundingBox(it.left, it.top, it.right, it.bottom) },
          )
        )
      }
    }
    return RoiTagExtractor.extractBestTag(positioned, imageWidth, imageHeight)
  }

  fun close() {
    if (isClosed.compareAndSet(false, true)) {
      synchronized(this) {
        runCatching { recognizer?.close() }
        recognizer = null
      }
    }
  }

  companion object {
    private const val MIN_INTERVAL_MS = 260L
  }
}

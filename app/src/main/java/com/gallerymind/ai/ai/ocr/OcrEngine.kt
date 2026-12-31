package com.gallerymind.ai.ai.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class OcrOutput(
    val fullText: String,
    val lines: List<String>,
    val imageLabels: List<String>,
)

interface OcrEngine {
    suspend fun processImage(uriString: String): Result<OcrOutput>
}

@Singleton
class MlKitOcrEngine @Inject constructor(
    @param:ApplicationContext private val context: Context
) : OcrEngine {

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val imageLabeler by lazy {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.55f)
                .build()
        )
    }

    override suspend fun processImage(uriString: String): Result<OcrOutput> = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            val inputImage = InputImage.fromFilePath(context, uri)
            val textResult = textRecognizer.process(inputImage).await()
            val lines = textResult.textBlocks
                .flatMap { it.lines }
                .map { it.text.trim() }
                .filter { it.isNotEmpty() }
            val fullText = if (textResult.text.isNotBlank()) textResult.text.trim() else lines.joinToString("\n")

            val labels = runCatching {
                imageLabeler.process(inputImage).await()
                    .map { it.text }
                    .distinct()
                    .take(6)
            }.getOrDefault(emptyList())

            Result.success(
                OcrOutput(
                    fullText = fullText,
                    lines = lines,
                    imageLabels = labels
                )
            )
        } catch (e: SecurityException) {
            Result.failure(IOException("Permission revoked for this image. Please re-select it from the gallery.", e))
        } catch (e: IOException) {
            Result.failure(IOException("Unable to read image file. It may have been moved or deleted.", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

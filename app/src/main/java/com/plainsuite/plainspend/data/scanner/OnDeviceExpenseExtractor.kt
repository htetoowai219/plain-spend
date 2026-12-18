package com.plainsuite.plainspend.data.scanner

import android.content.Context
import android.net.Uri
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class OnDeviceExpenseExtractor(
    private val context: Context
) : ExpenseExtractor {

    override suspend fun extractFromReceipt(
        imageUri: Uri,
        availableCategories: List<String>
    ): ExtractedExpense {
        val image = withContext(Dispatchers.IO) {
            runCatching {
                InputImage.fromFilePath(context, imageUri)
            }.getOrElse {
                error("Unable to open receipt image.")
            }
        }

        val rawText = recognizeText(image)
        if (rawText.isBlank()) {
            error("No readable text found on receipt.")
        }
        return LocalExpenseParser.parseReceipt(
            rawText = rawText,
            availableCategories = availableCategories
        )
    }

    fun parseVoiceTranscript(
        transcript: String,
        availableCategories: List<String>,
        today: LocalDate = LocalDate.now()
    ): ExtractedExpense = LocalExpenseParser.parseVoice(
        transcript = transcript,
        availableCategories = availableCategories,
        today = today
    )

    private suspend fun recognizeText(image: InputImage): String =
        suspendCancellableCoroutine { continuation ->
            val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            continuation.invokeOnCancellation {
                runCatching { client.close() }
            }

            client.process(image)
                .addOnSuccessListener { visionText ->
                    runCatching { client.close() }
                    if (continuation.isActive) {
                        continuation.resume(visionText.text)
                    }
                }
                .addOnFailureListener { exception ->
                    runCatching { client.close() }
                    if (continuation.isActive) {
                        val mlKitError = exception as? MlKitException
                        val msg = exception.message.orEmpty().lowercase()
                        val readable = when {
                            mlKitError?.errorCode == MlKitException.UNAVAILABLE ||
                                msg.contains("waiting") ||
                                msg.contains("download") ->
                                "Offline OCR model is downloading. Try again shortly."
                            else -> "Could not read text from receipt."
                        }
                        continuation.resumeWithException(IllegalStateException(readable))
                    }
                }
        }
}

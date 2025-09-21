package com.task.resumechecker.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object TextExtractor {
    suspend fun extractTextFromUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver
        val mime = contentResolver.getType(uri) ?: ""

        Log.d("TextExtractor", "Processing file with MIME type: $mime")
        Log.d("TextExtractor", "File URI: $uri")

        // if plain text, just read it
        if (mime.startsWith("text") || uri.path?.endsWith(".txt") == true) {
            try {
                val textContent = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                Log.d("TextExtractor", "Text file content length: ${textContent.length}")
                Log.d("TextExtractor", "Text file preview: ${textContent.take(100)}")
                return@withContext textContent
            } catch (e: Exception) {
                Log.e("TextExtractor", "Error reading text file", e)
                e.printStackTrace()
                ""
            }
        } else {
            // PDF processing
            Log.d("TextExtractor", "Starting PDF processing...")
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                pfd = contentResolver.openFileDescriptor(uri, "r")
                if (pfd == null) {
                    Log.e("TextExtractor", "Failed to open PDF file descriptor")
                    return@withContext ""
                }

                renderer = PdfRenderer(pfd)
                Log.d("TextExtractor", "PDF opened successfully with ${renderer.pageCount} pages")

                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val sb = StringBuilder()
                val scaleFactor = 2f

                for (i in 0 until renderer.pageCount) {
                    Log.d("TextExtractor", "Processing page ${i + 1}/${renderer.pageCount}")

                    val page = renderer.openPage(i)
                    val pageWidth = page.width
                    val pageHeight = page.height

                    Log.d("TextExtractor", "Page $i dimensions: ${pageWidth}x${pageHeight}")

                    // guard: sometimes width/height can be 0 (rare)
                    if (pageWidth <= 0 || pageHeight <= 0) {
                        Log.w("TextExtractor", "Page $i has invalid dimensions, skipping")
                        page.close()
                        continue
                    }

                    // create bigger bitmap for clearer OCR
                    val bitmap = Bitmap.createBitmap(
                        (pageWidth * scaleFactor).toInt(),
                        (pageHeight * scaleFactor).toInt(),
                        Bitmap.Config.ARGB_8888
                    )

                    // render into a temporary small bitmap then scale to preserve clarity
                    val tmp = Bitmap.createBitmap(pageWidth, pageHeight, Bitmap.Config.ARGB_8888)
                    page.render(tmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()

                    // scale tmp onto bitmap using canvas to get higher-resolution image
                    val canvas = Canvas(bitmap)
                    val m = Matrix()
                    m.setScale(scaleFactor, scaleFactor)
                    canvas.drawBitmap(tmp, m, null)
                    tmp.recycle()

                    // run ML Kit on the scaled bitmap
                    val image = InputImage.fromBitmap(bitmap, 0)
                    val pageText = processImage(recognizer, image)

                    // ADD THESE DEBUG LOGS:
                    Log.d("TextExtractor", "Page $i text: '$pageText'")
                    Log.d("TextExtractor", "Page $i text length: ${pageText.length}")

                    if (pageText.isNotBlank()) {
                        sb.append(pageText)
                        sb.append("\n")
                        Log.d("TextExtractor", "Added page $i text to result")
                    } else {
                        Log.w("TextExtractor", "Page $i returned no text")
                    }

                    // recycle
                    bitmap.recycle()
                }

                val finalText = sb.toString()
                Log.d("TextExtractor", "Final extracted text length: ${finalText.length}")
                Log.d("TextExtractor", "Final text preview: ${finalText.take(200)}")

                return@withContext finalText
            } catch (e: Exception) {
                Log.e("TextExtractor", "Error processing PDF", e)
                e.printStackTrace()
                ""
            } finally {
                try { renderer?.close() } catch (_: Exception) {}
                try { pfd?.close() } catch (_: Exception) {}
            }
        }
    }

    private suspend fun processImage(recognizer: com.google.mlkit.vision.text.TextRecognizer, image: InputImage): String =
        suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val extractedText = visionText.text ?: ""
                    Log.d("TextExtractor", "ML Kit success - extracted ${extractedText.length} characters")
                    cont.resume(extractedText)
                }
                .addOnFailureListener { e ->
                    Log.e("TextExtractor", "ML Kit failed", e)
                    cont.resumeWithException(e)
                }
        }
}



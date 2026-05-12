package com.hello.expensetracker.scanner

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

object TextRecognitionHelper {

    suspend fun recognizeText(context: Context, imageFile: File): String =
        recognizeText(context, Uri.fromFile(imageFile))

    suspend fun recognizeText(context: Context, uri: Uri): String = suspendCoroutine { cont ->
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        recognizer.process(image)
            .addOnSuccessListener { result ->
                cont.resume(result.text)
            }
            .addOnFailureListener { e ->
                cont.resumeWithException(e)
            }
    }
}

package ir.vaziri.noobatyar.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import ir.vaziri.noobatyar.data.ShiftEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

object ImageScheduleParser {

    suspend fun parseImage(
        context: Context,
        uri: Uri,
        userName: String = "",
        fallbackYear: Int = JalaliDate.nowTehran().year,
        fallbackMonth: Int = JalaliDate.nowTehran().month,
        onProgress: (ImportProgress) -> Unit = {}
    ): List<ShiftEntity> = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        var bitmap: Bitmap? = null
        try {
            onProgress(ImportProgress(0.1f, message = "در حال بارگذاری تصویر..."))

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            val maxDim = 2048
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: throw IllegalArgumentException("امکان خواندن فایل تصویر وجود ندارد.")

            onProgress(ImportProgress(0.4f, message = "در حال تشخیص هوشمند متن (OCR)..."))
            val image = InputImage.fromBitmap(bitmap, 0)

            val extractedText = suspendCancellableCoroutine<String> { continuation ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        continuation.resume(visionText.text)
                    }
                    .addOnFailureListener {
                        continuation.resume("")
                    }
            }

            if (extractedText.isBlank()) {
                throw IllegalArgumentException("متنی در تصویر شناسایی نشد. برای دقت بالا لطفاً برنامه را به‌صورت فایل اکسل یا CSV بارگذاری نمایید.")
            }

            onProgress(ImportProgress(0.8f, message = "در حال استخراج شیفت‌های کاری..."))
            val parsedShifts = try {
                ScheduleParser.parseCsv(extractedText.byteInputStream(), userName, fallbackYear, fallbackMonth)
            } catch (_: Exception) {
                emptyList()
            }

            onProgress(ImportProgress(1.0f, message = "پایان تحلیل تصویر"))

            if (parsedShifts.isNotEmpty()) {
                parsedShifts
            } else {
                throw IllegalArgumentException("اطلاعات شیفت کاری در عکس تشخیص داده نشد. به علت محدودیت‌های OCR لاتین روی متون فارسی، لطفاً عکس را به فایل اکسل یا CSV تبدیل کرده و بارگذاری نمایید.")
            }
        } finally {
            bitmap?.recycle()
            try { recognizer.close() } catch (_: Exception) {}
        }
    }
}

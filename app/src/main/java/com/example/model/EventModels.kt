package com.example.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Keep
@IgnoreExtraProperties
data class EventFirestoreDto(
  @DocumentId val id: String = "",
  val titulo: String = "",
  val descripcion: String = "",
  @get:PropertyName("fecha_millis") @PropertyName("fecha_millis") val fechaMillis: Long = 0L,
  @get:PropertyName("hora_texto") @PropertyName("hora_texto") val horaTexto: String = "",
  val lugar: String = "",
  @get:PropertyName("imagen_base64") @PropertyName("imagen_base64") val imagenBase64: String = "",
  val authorId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ChurchEventItem(
  val id: String,
  val titulo: String,
  val descripcion: String,
  val fechaMillis: Long,
  val horaTexto: String,
  val lugar: String,
  val imagenBase64: String = "",
  val authorId: String = "",
) {
  val hasImage: Boolean
    get() = imagenBase64.isNotBlank()

  val estimatedImageKb: Int
    get() = ((imagenBase64.length * 3) / 4 / 1024).coerceAtLeast(if (hasImage) 1 else 0)

  val dayKey: String
    get() = formatEventDayKey(fechaMillis)

  val formattedFullDate: String
    get() {
      if (fechaMillis <= 0L) return "Fecha por confirmar"
      val formatter =
        SimpleDateFormat("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))
      return formatter.format(Date(fechaMillis)).replaceFirstChar { it.uppercase() }
    }

  val formattedShortDate: String
    get() {
      if (fechaMillis <= 0L) return "Por confirmar"
      val formatter = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("es-MX"))
      return formatter.format(Date(fechaMillis))
    }

  val formattedDateTimeSummary: String
    get() =
      if (horaTexto.isNotBlank()) "$formattedShortDate • $horaTexto"
      else formattedShortDate
}

fun formatEventDayKey(millis: Long): String {
  val cal = Calendar.getInstance().apply { timeInMillis = millis }
  return formatEventDayKey(
    year = cal.get(Calendar.YEAR),
    monthZeroBased = cal.get(Calendar.MONTH),
    dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
  )
}

fun formatEventDayKey(year: Int, monthZeroBased: Int, dayOfMonth: Int): String =
  String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)

fun formatEventTime12h(hourOfDay: Int, minute: Int): String {
  val cal =
    Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, hourOfDay)
      set(Calendar.MINUTE, minute)
    }
  val formatter = SimpleDateFormat("h:mm a", Locale.forLanguageTag("es-MX"))
  return formatter.format(cal.time)
}

fun combineDateAndTimeMillis(
  year: Int,
  monthZeroBased: Int,
  dayOfMonth: Int,
  hourOfDay: Int,
  minute: Int,
): Long =
  Calendar.getInstance()
    .apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, monthZeroBased)
      set(Calendar.DAY_OF_MONTH, dayOfMonth)
      set(Calendar.HOUR_OF_DAY, hourOfDay)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    .timeInMillis

object EventImageCodec {
  const val MAX_DIMENSION_PX = 350
  const val JPEG_QUALITY = 60
  const val MAX_JPEG_BYTES = 100 * 1024 // < 100 KB binarios
  const val MAX_BASE64_LENGTH = 140_000 // < 100 KB en Base64 (muy por debajo de 450,000 en reglas)

  private val bitmapCache =
    object : LruCache<String, Bitmap>(32) {
      override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

  /**
   * Abre la foto únicamente mediante context.contentResolver.openInputStream(uri),
   * la decodifica con BitmapFactory.decodeStream, la redimensiona a máx. 350px y la
   * comprime en JPEG 60% (< 100 KB) en Base64.NO_WRAP.
   */
  fun compressUriToBase64(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = MAX_DIMENSION_PX,
    quality: Int = JPEG_QUALITY,
  ): Result<String> =
    runCatching {
      val resolver = context.contentResolver

      // 1. Leer el flujo una sola vez mediante contentResolver.openInputStream(uri)
      val rawBytes =
        resolver.openInputStream(uri)?.use { stream ->
          stream.readBytes()
        } ?: error("No se pudo abrir la imagen seleccionada.")

      require(rawBytes.isNotEmpty()) {
        "La imagen seleccionada está vacía."
      }

      // 2. Leer dimensiones sin cargar todo el bitmap en memoria
      val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      java.io.ByteArrayInputStream(rawBytes).use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOptions)
      }

      // 3. Calcular inSampleSize para decodificar ligero con BitmapFactory.decodeStream
      var sampleSize = 1
      val rawMax = max(boundsOptions.outWidth, boundsOptions.outHeight)
      if (rawMax > 0) {
        while (rawMax / (sampleSize * 2) >= maxDimensionPx) {
          sampleSize *= 2
        }
      }

      val decodeOptions =
        BitmapFactory.Options().apply {
          inSampleSize = sampleSize
          inPreferredConfig = Bitmap.Config.ARGB_8888
        }
      val decodedBitmap =
        java.io.ByteArrayInputStream(rawBytes).use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
          ?: java.io.ByteArrayInputStream(rawBytes).use { stream ->
            BitmapFactory.decodeStream(stream)
          }
          ?: error("Formato de imagen no compatible. Selecciona una foto JPG o PNG.")

      // 4. Aplicar orientación EXIF leyendo desde los mismos bytes ya cargados
      val rotationDegrees = readExifRotationDegrees(rawBytes)
      val orientedBitmap =
        if (rotationDegrees != 0) {
          val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
          Bitmap.createBitmap(
            decodedBitmap,
            0,
            0,
            decodedBitmap.width,
            decodedBitmap.height,
            matrix,
            true,
          ).also {
            if (it !== decodedBitmap) decodedBitmap.recycle()
          }
        } else {
          decodedBitmap
        }

      try {
        compressBitmapToBase64(
          bitmap = orientedBitmap,
          maxDimensionPx = maxDimensionPx,
          quality = quality,
        )
      } finally {
        if (!orientedBitmap.isRecycled) {
          orientedBitmap.recycle()
        }
      }
    }

  fun compressBitmapToBase64(
    bitmap: Bitmap,
    maxDimensionPx: Int = MAX_DIMENSION_PX,
    quality: Int = JPEG_QUALITY,
  ): String {
    val currentMaxSide = maxDimensionPx.coerceAtLeast(160)
    var currentBitmap = scaleBitmapToMaxSide(bitmap, currentMaxSide)

    try {
      var currentQuality = quality.coerceIn(30, 85)
      var jpegBytes = compressToJpegBytes(currentBitmap, currentQuality)

      // Garantiza que la imagen pese menos de 100 KB para guardado instantáneo en Firestore
      while (jpegBytes.size >= MAX_JPEG_BYTES && currentQuality > 30) {
        currentQuality -= 10
        jpegBytes = compressToJpegBytes(currentBitmap, currentQuality)
      }

      if (jpegBytes.size >= MAX_JPEG_BYTES) {
        val smaller = scaleBitmapToMaxSide(currentBitmap, 260)
        if (smaller !== currentBitmap && currentBitmap !== bitmap) {
          currentBitmap.recycle()
        }
        currentBitmap = smaller
        jpegBytes = compressToJpegBytes(currentBitmap, 40)
      }

      val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
      require(jpegBytes.size < MAX_JPEG_BYTES && encoded.length <= MAX_BASE64_LENGTH) {
        "La imagen comprimida excede el tamaño máximo permitido (< 100 KB) para Firestore."
      }
      return encoded
    } finally {
      if (currentBitmap !== bitmap && !currentBitmap.isRecycled) {
        currentBitmap.recycle()
      }
    }
  }

  fun ensureUnderMaxSizeBase64(base64: String): String {
    val clean = base64.trim()
    if (clean.isEmpty()) return ""
    val decodedBytes = runCatching { Base64.decode(clean, Base64.DEFAULT) }.getOrNull()
    if (decodedBytes != null && decodedBytes.size < MAX_JPEG_BYTES && clean.length <= MAX_BASE64_LENGTH) {
      return Base64.encodeToString(decodedBytes, Base64.NO_WRAP)
    }
    val bitmap =
      decodedBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        ?: error("La imagen comprimida excede el límite permitido (< 100 KB) para Firestore.")
    return try {
      compressBitmapToBase64(bitmap)
    } finally {
      if (!bitmap.isRecycled) {
        bitmap.recycle()
      }
    }
  }

  private fun scaleBitmapToMaxSide(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    val largestSide = max(width, height)
    return if (largestSide > maxDimensionPx && width > 0 && height > 0) {
      val scale = maxDimensionPx.toFloat() / largestSide.toFloat()
      val targetW = (width * scale).roundToInt().coerceAtLeast(1)
      val targetH = (height * scale).roundToInt().coerceAtLeast(1)
      Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    } else {
      bitmap
    }
  }

  private fun compressToJpegBytes(bitmap: Bitmap, quality: Int): ByteArray {
    val output = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
    return output.toByteArray()
  }

  fun decodeBase64ToBitmap(base64: String): Bitmap? {
    val clean = base64.trim()
    if (clean.isEmpty()) return null
    val cacheKey = "${clean.hashCode()}_${clean.length}"
    bitmapCache.get(cacheKey)?.let { cached ->
      if (!cached.isRecycled) return cached
    }
    val decoded =
      runCatching {
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
      }.getOrNull()
    if (decoded != null) {
      bitmapCache.put(cacheKey, decoded)
    }
    return decoded
  }

  private fun readExifRotationDegrees(rawBytes: ByteArray): Int =
    runCatching {
      java.io.ByteArrayInputStream(rawBytes).use { stream ->
        val exif = ExifInterface(stream)
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
          ExifInterface.ORIENTATION_ROTATE_90 -> 90
          ExifInterface.ORIENTATION_ROTATE_180 -> 180
          ExifInterface.ORIENTATION_ROTATE_270 -> 270
          else -> 0
        }
      }
    }.getOrDefault(0)
}

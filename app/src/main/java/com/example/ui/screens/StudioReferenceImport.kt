package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.graphics.ImageDecoder
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal const val REFERENCE_BACKGROUND = "imported-reference-background"

internal data class ReferenceText(val text: String, val bounds: Rect)

internal object StudioReferenceImport {
  fun decode(context: Context, uri: Uri): Bitmap {
    if (Build.VERSION.SDK_INT >= 28) {
      return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val size = info.size
        val scale = minOf(1f, 1800f / maxOf(size.width, size.height))
        decoder.setTargetSize((size.width * scale).toInt().coerceAtLeast(1), (size.height * scale).toInt().coerceAtLeast(1))
      }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1800) sample *= 2
    return requireNotNull(context.contentResolver.openInputStream(uri)?.use {
      BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    })
  }

  suspend fun recognize(bitmap: Bitmap, splitColumns: Boolean = false): List<ReferenceText> {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    return try {
      suspendCancellableCoroutine { continuation ->
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
          .addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result.textBlocks.flatMap { block ->
              block.lines.flatMap { line ->
                val bounds = line.boundingBox ?: return@flatMap emptyList()
                if (!splitColumns) listOf(ReferenceText(line.text, bounds))
                else splitWords(line.elements.mapNotNull { word -> word.boundingBox?.let { ReferenceText(word.text, it) } },
                  bounds.height()).ifEmpty { listOf(ReferenceText(line.text, bounds)) }
              }
            })
          }.addOnFailureListener { error ->
            if (continuation.isActive) continuation.resumeWithException(error)
          }.addOnCanceledListener { continuation.cancel() }
      }
    } finally {
      recognizer.close()
    }
  }

  private fun splitWords(words: List<ReferenceText>, lineHeight: Int): List<ReferenceText> {
    val groups = mutableListOf<ReferenceText>()
    words.sortedBy { it.bounds.left }.forEach { word ->
      val last = groups.lastOrNull()
      if (last != null && word.bounds.left - last.bounds.right <= lineHeight * .90f) {
        val bounds = Rect(last.bounds).apply { union(word.bounds) }
        groups[groups.lastIndex] = ReferenceText(last.text + " " + word.text, bounds)
      } else groups.add(word)
    }
    return groups
  }

  suspend fun extract(context: Context, bitmap: Bitmap, kind: StudioCanvasKind, side: StudioCanvasSide): StudioCanvasDocument {
    val lines = recognize(bitmap)
    return withContext(Dispatchers.IO) {
      val cleaned = bitmap.copy(Bitmap.Config.ARGB_8888, true) ?: error("Could not read reference")
      try {
        val layers = reconstruct(cleaned, lines)
        val dir = File(context.filesDir, "studio-references").apply { mkdirs() }
        val file = File.createTempFile("layout-", ".png", dir)
        try {
          file.outputStream().use { output -> check(cleaned.compress(Bitmap.CompressFormat.PNG, 100, output)) }
        } catch (error: Exception) {
          file.delete()
          throw error
        }
        val background = StudioElement(REFERENCE_BACKGROUND, StudioElementKind.IMAGE,
          assetUri = Uri.fromFile(file).toString(), x = 0f, y = 0f, width = 1f, height = 1f)
        StudioCanvasDocument(kind, side, bitmap.width, bitmap.height, 0xFFFFFFFFL, listOf(background) + layers)
      } finally {
        cleaned.recycle()
      }
    }
  }

  fun persist(context: Context, doc: StudioCanvasDocument): String {
    val dir = File(context.filesDir, "studio-references").apply { mkdirs() }
    val manifest = File.createTempFile("design-", ".json", dir)
    return try {
      manifest.writeText(doc.toJson())
      manifest.name
    } catch (error: Exception) {
      manifest.delete()
      throw error
    }
  }

  fun load(context: Context, id: String): StudioCanvasDocument {
    if (id.startsWith("{")) return StudioCanvasDocument.fromJson(id)
    require(id.matches(Regex("design-[0-9]+\\.json")))
    return StudioCanvasDocument.fromJson(File(File(context.filesDir, "studio-references"), id).readText())
  }

  // Use the surrounding paper color to remove recognized lettering. Artwork is retained as an image.
  internal fun reconstruct(bitmap: Bitmap, lines: List<ReferenceText>): List<StudioElement> {
    val width = bitmap.width
    val height = bitmap.height
    return lines.take(240).mapIndexedNotNull { index, line ->
      val rect = Rect(line.bounds)
      if (line.text.isBlank() || !rect.intersect(0, 0, width, height) || rect.width() < 3 || rect.height() < 3) return@mapIndexedNotNull null
      fun pixel(x: Int, y: Int) = bitmap.getPixel(x.coerceIn(0, width - 1), y.coerceIn(0, height - 1))
      val pad = (rect.height() * .08).toInt().coerceIn(1, 4)
      val edges = (1..9).flatMap { i ->
        val x = rect.left + rect.width() * i / 10
        listOf(pixel(x, rect.top - pad - 1), pixel(x, rect.bottom + pad))
      }
      val background = median(edges)
      val step = (rect.height() / 10).coerceAtLeast(1)
      val ink = buildList {
        for (y in rect.top until rect.bottom step step) for (x in rect.left until rect.right step step) {
          val sample = pixel(x, y)
          if (distance(sample, background) > 110) add(sample)
        }
      }
      val foreground = if (ink.isEmpty()) {
        if (Color.red(background) + Color.green(background) + Color.blue(background) < 380) Color.WHITE else Color.BLACK
      } else median(ink)
      for (y in (rect.top - pad).coerceAtLeast(0) until (rect.bottom + pad).coerceAtMost(height)) {
        val proportion = ((y - rect.top).toFloat() / rect.height()).coerceIn(0f, 1f)
        for (x in (rect.left - pad).coerceAtLeast(0) until (rect.right + pad).coerceAtMost(width)) {
          val above = pixel(x, rect.top - pad - 1)
          val below = pixel(x, rect.bottom + pad)
          val replacement = if (distance(above, below) > 150) background else mix(above, below, proportion)
          bitmap.setPixel(x, y, replacement)
        }
      }
      val font = (rect.height() * 420f / width * .92f).coerceIn(3f, 96f)
      StudioElement("reference-line-$index", StudioElementKind.TEXT, line.text, x = rect.left.toFloat() / width,
        y = (rect.top - pad).coerceAtLeast(0).toFloat() / height,
        width = (rect.width() * 1.10f + pad * 2) / width,
        height = (rect.height() * 1.52f + pad * 2) / height, fontSize = font,
        color = foreground.toLong(), zIndex = index + 1).normalized()
    }
  }

  private fun distance(a: Int, b: Int) = kotlin.math.abs(Color.red(a)-Color.red(b)) +
    kotlin.math.abs(Color.green(a)-Color.green(b)) + kotlin.math.abs(Color.blue(a)-Color.blue(b))

  private fun median(values: List<Int>): Int =
    values.sortedBy { Color.red(it) + Color.green(it) + Color.blue(it) }[values.size / 2]

  private fun mix(a: Int, b: Int, x: Float): Int = Color.rgb(
    (Color.red(a) + (Color.red(b) - Color.red(a)) * x).toInt(),
    (Color.green(a) + (Color.green(b) - Color.green(a)) * x).toInt(),
    (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * x).toInt()
  )
}

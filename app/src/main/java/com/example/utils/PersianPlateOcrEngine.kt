package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Offline Persian & English Asset Plate OCR Engine powered by Tesseract4Android (LSTM + fas.traineddata).
 *
 * Specifically tuned for Iranian Social Security Organization (سازمان تأمین اجتماعی) asset stickers:
 * - Uses minimum-RGB-channel ink extraction so GREEN ink on white stickers (e.g. ۸۶۷۰/۳۵۳۳),
 *   blue ink, and black ink all produce ultra-high contrast black-on-white bitmaps.
 * - Uses Otsu thresholding + optional right-region crop to bypass the left hexagonal logo.
 * - Fixes common Persian/Arabic-Indic digit confusions and RTL slash-reordering using branchCodeHint.
 */
class PersianPlateOcrEngine(context: Context) {

    private val appContext = context.applicationContext
    private var tessApi: TessBaseAPI? = null
    private var isInitialized = false
    private val lock = Any()

    companion object {
        private const val TAG = "PersianPlateOcr"
        private const val TESS_ASSET_PATH = "tessdata/fas.traineddata"
        private const val TESS_LANG = "fas"

        private val plateCodeRegex = Regex("""(\d{3,5})\s*[/\\\-|]\s*(\d{3,6})""")
        private val pureDigitsRegex = Regex("""\d{7,10}""")

        /**
         * Normalizes raw Tesseract Persian/Arabic/Latin plate output into clean asset code candidates.
         * Also corrects RTL slash reversal (e.g. "3533/8670" -> "8670/3533") when branchCodeHint matches.
         */
        fun extractPersianPlateCandidates(rawText: String, branchCodeHint: String = ""): List<String> {
            if (rawText.isBlank()) return emptyList()
            val cleanBranch = DateUtils.toEnglishDigits(branchCodeHint).filter { it.isDigit() }.take(4)

            val normalized = normalizeRawPersianOcrText(rawText)
            val candidates = LinkedHashSet<String>()

            // 1. Direct XXXX/XXXX pattern matches
            plateCodeRegex.findAll(normalized).forEach { match ->
                val left = match.groupValues[1]
                val right = match.groupValues[2]
                val ordered = reorderWithBranchHint(left, right, cleanBranch)
                candidates.add(ordered)
            }

            // 2. Line-by-line cleanup for cases where slash was misread as '1' or space (e.g. 8670 3533 or 867013533)
            normalized.lines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@forEach

                // Two adjacent numeric groups separated by space or punctuation: "8670 3533"
                val twoGroups = Regex("""(\d{4})\s+(\d{3,6})""").find(trimmed)
                if (twoGroups != null) {
                    candidates.add(reorderWithBranchHint(twoGroups.groupValues[1], twoGroups.groupValues[2], cleanBranch))
                }

                // Pure 8-digit sequence like "86703533" or 9-digit with misread slash "867013533"
                val digitsOnly = trimmed.filter { it.isDigit() }
                if (cleanBranch.length == 4) {
                    if (digitsOnly.startsWith(cleanBranch) && digitsOnly.length in 7..10) {
                        val rest = digitsOnly.drop(4)
                        candidates.add("$cleanBranch/$rest")
                    } else if (digitsOnly.endsWith(cleanBranch) && digitsOnly.length in 7..10) {
                        val rest = digitsOnly.dropLast(4)
                        candidates.add("$cleanBranch/$rest")
                    }
                }
                if (digitsOnly.length == 8 && candidates.isEmpty()) {
                    candidates.add("${digitsOnly.take(4)}/${digitsOnly.drop(4)}")
                }
            }

            // 3. Fallback: any 7-10 digit numeric string found anywhere
            if (candidates.isEmpty()) {
                pureDigitsRegex.findAll(normalized).forEach { m ->
                    val d = m.value
                    if (cleanBranch.length == 4 && d.startsWith(cleanBranch)) {
                        candidates.add("$cleanBranch/${d.drop(4)}")
                    } else if (d.length == 8) {
                        candidates.add("${d.take(4)}/${d.drop(4)}")
                    } else {
                        candidates.add(d)
                    }
                }
            }

            return candidates.take(5).toList()
        }

        private fun reorderWithBranchHint(left: String, right: String, branchHint: String): String {
            return if (branchHint.length == 4 && right == branchHint && left != branchHint) {
                "$right/$left"
            } else {
                "$left/$right"
            }
        }

        /**
         * Converts Persian (۰-۹), Arabic-Indic (٠-٩), and frequent Persian-font OCR confusions
         * into clean ASCII digits and '/' separators.
         */
        fun normalizeRawPersianOcrText(raw: String): String {
            val sb = StringBuilder(raw.length)
            for (ch in raw) {
                when (ch) {
                    '۰', '٠', '۰', 'o', 'O', 'ه', '٥' -> sb.append(if (ch == '٥') '5' else '0')
                    '۱', '١', 'l', 'I', 'ا', 'آ', 'أ', 'إ' -> sb.append('1')
                    '۲', '٢' -> sb.append('2')
                    '۳', '٣' -> sb.append('3')
                    '۴', '٤' -> sb.append('4')
                    '۵' -> sb.append('5')
                    '۶', '٦' -> sb.append('6')
                    '۷', '٧', 'V', 'v' -> sb.append('7')
                    '۸', '٨' -> sb.append('8')
                    '۹', '٩' -> sb.append('9')
                    '/', '\\', '٫', '؍', '،', ',', '|', '–', '—', '-' -> sb.append('/')
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
                .replace(Regex("""/+"""), "/")
        }

        /**
         * Prepares a camera frame for Persian plate OCR:
         * 1. Rotates to upright orientation
         * 2. Crops to the scanning reticle area
         * 3. Extracts ink using min(R, G, B) so green/blue/black ink stands out cleanly against white paper
         * 4. Applies Otsu adaptive binarization + optimal scaling for Tesseract LSTM
         */
        fun preprocessPlateBitmap(
            source: Bitmap,
            rotationDegrees: Int,
            cropRightPortionOnly: Boolean = false,
            wideSmartMode: Boolean = false
        ): Bitmap {
            val upright = if (rotationDegrees != 0) {
                val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
            } else {
                source
            }

            // Crop to center scanning reticle region
            val leftFrac = if (cropRightPortionOnly) 0.24f else 0.06f
            val rightFrac = 0.94f
            val topFrac = if (wideSmartMode) 0.16f else 0.30f
            val bottomFrac = if (wideSmartMode) 0.84f else 0.70f

            val cropX = (upright.width * leftFrac).roundToInt().coerceIn(0, upright.width - 1)
            val cropY = (upright.height * topFrac).roundToInt().coerceIn(0, upright.height - 1)
            val cropW = (upright.width * (rightFrac - leftFrac)).roundToInt().coerceIn(1, upright.width - cropX)
            val cropH = (upright.height * (bottomFrac - topFrac)).roundToInt().coerceIn(1, upright.height - cropY)

            val cropped = Bitmap.createBitmap(upright, cropX, cropY, cropW, cropH)
            if (upright !== source) upright.recycle()

            // Resize to ideal LSTM height (160px for single plate, 340px for multi-line sticker)
            val targetH = if (wideSmartMode) 340 else 170
            val scale = (targetH.toFloat() / cropped.height.coerceAtLeast(1)).coerceIn(0.4f, 2.2f)
            val scaledW = (cropped.width * scale).roundToInt().coerceAtLeast(32)
            val scaledH = (cropped.height * scale).roundToInt().coerceAtLeast(32)
            val scaled = Bitmap.createScaledBitmap(cropped, scaledW, scaledH, true)
            if (scaled !== cropped) cropped.recycle()

            // Ink-aware binarization using min(R,G,B) blended with luminance (handles green Social Security ink!)
            val pixelCount = scaledW * scaledH
            val pixels = IntArray(pixelCount)
            scaled.getPixels(pixels, 0, scaledW, 0, 0, scaledW, scaledH)

            val intensity = IntArray(pixelCount)
            val histogram = IntArray(256)

            for (i in 0 until pixelCount) {
                val p = pixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                // minChannel drops sharply for green (20,165,75 -> 20), blue, red, and black ink,
                // while remaining high (~230-255) for white/light-gray sticker background!
                val minCh = min(r, min(g, b))
                val lum = (r * 30 + g * 59 + b * 11) / 100
                val v = ((minCh * 7 + lum * 3) / 10).coerceIn(0, 255)
                intensity[i] = v
                histogram[v]++
            }

            // Compute Otsu threshold
            val threshold = computeOtsuThreshold(histogram, pixelCount)

            // Check if sticker background is dark (inverted) vs white
            var darkCount = 0
            for (i in 0 until pixelCount) {
                if (intensity[i] < threshold) darkCount++
            }
            val invert = darkCount > (pixelCount * 0.65)

            for (i in 0 until pixelCount) {
                val isInk = if (invert) intensity[i] >= threshold else intensity[i] < threshold
                pixels[i] = if (isInk) Color.BLACK else Color.WHITE
            }

            val result = Bitmap.createBitmap(scaledW, scaledH, Bitmap.Config.ARGB_8888)
            result.setPixels(pixels, 0, scaledW, 0, 0, scaledW, scaledH)
            scaled.recycle()
            return result
        }

        private fun computeOtsuThreshold(histogram: IntArray, total: Int): Int {
            if (total <= 0) return 128
            var sum = 0.0
            for (i in 0..255) sum += i * histogram[i]

            var sumB = 0.0
            var wB = 0
            var maxVariance = 0.0
            var bestThreshold = 128

            for (t in 0..255) {
                wB += histogram[t]
                if (wB == 0) continue
                val wF = total - wB
                if (wF == 0) break

                sumB += t * histogram[t]
                val mB = sumB / wB
                val mF = (sum - sumB) / wF
                val diff = mB - mF
                val variance = wB.toDouble() * wF.toDouble() * diff * diff
                if (variance > maxVariance) {
                    maxVariance = variance
                    bestThreshold = t
                }
            }
            // Slight bias toward ink retention for thin Persian digits
            return (bestThreshold + 6).coerceIn(40, 215)
        }
    }

    private fun ensureInitialized(): Boolean {
        synchronized(lock) {
            if (isInitialized && tessApi != null) return true
            return try {
                val dataDir = File(appContext.filesDir, "tesseract")
                val tessDir = File(dataDir, "tessdata")
                if (!tessDir.exists()) tessDir.mkdirs()

                val trainedFile = File(tessDir, "$TESS_LANG.traineddata")
                if (!trainedFile.exists() || trainedFile.length() < 100_000L) {
                    appContext.assets.open(TESS_ASSET_PATH).use { input ->
                        FileOutputStream(trainedFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }

                val api = TessBaseAPI()
                val ok = api.init(dataDir.absolutePath, TESS_LANG, TessBaseAPI.OEM_LSTM_ONLY)
                if (!ok) {
                    api.recycle()
                    Log.e(TAG, "TessBaseAPI.init failed for $TESS_LANG")
                    return false
                }
                tessApi = api
                isInitialized = true
                true
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to initialize Persian Tesseract OCR", e)
                false
            }
        }
    }

    /**
     * Recognizes Persian asset plate codes from a camera Bitmap.
     * Runs a fast right-cropped pass first (skipping the left hexagonal Tamin logo),
     * then falls back to full reticle crop if needed.
     */
    fun recognizePersianPlate(
        frameBitmap: Bitmap,
        rotationDegrees: Int,
        branchCodeHint: String = "",
        wideSmartMode: Boolean = false
    ): PersianOcrScanResult {
        if (!ensureInitialized()) return PersianOcrScanResult()

        synchronized(lock) {
            val api = tessApi ?: return PersianOcrScanResult()
            return try {
                // Pass 1: Right-74% crop (ideal for Tamin Social Security green plate stickers)
                val rightBitmap = preprocessPlateBitmap(
                    source = frameBitmap,
                    rotationDegrees = rotationDegrees,
                    cropRightPortionOnly = !wideSmartMode,
                    wideSmartMode = wideSmartMode
                )
                api.pageSegMode = if (wideSmartMode) {
                    TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT
                } else {
                    TessBaseAPI.PageSegMode.PSM_SINGLE_LINE
                }
                api.setImage(rightBitmap)
                val rawPass1 = api.utF8Text.orEmpty().trim()
                rightBitmap.recycle()

                val pass1Candidates = extractPersianPlateCandidates(rawPass1, branchCodeHint)
                if (pass1Candidates.isNotEmpty() && pass1Candidates.first().contains("/")) {
                    return PersianOcrScanResult(
                        rawText = rawPass1,
                        plateCandidates = pass1Candidates
                    )
                }

                // Pass 2: Full reticle scan (in case plate fills the whole frame or logo is absent)
                val fullBitmap = preprocessPlateBitmap(
                    source = frameBitmap,
                    rotationDegrees = rotationDegrees,
                    cropRightPortionOnly = false,
                    wideSmartMode = wideSmartMode
                )
                api.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                api.setImage(fullBitmap)
                val rawPass2 = api.utF8Text.orEmpty().trim()
                fullBitmap.recycle()

                val combinedRaw = listOf(rawPass1, rawPass2).filter { it.isNotBlank() }.joinToString("\n")
                val combinedCandidates = (pass1Candidates + extractPersianPlateCandidates(rawPass2, branchCodeHint)).distinct()

                PersianOcrScanResult(
                    rawText = combinedRaw,
                    plateCandidates = combinedCandidates
                )
            } catch (e: Throwable) {
                Log.e(TAG, "Persian OCR scan error", e)
                PersianOcrScanResult()
            }
        }
    }

    fun release() {
        synchronized(lock) {
            try {
                tessApi?.recycle()
            } catch (_: Throwable) {
            }
            tessApi = null
            isInitialized = false
        }
    }
}

data class PersianOcrScanResult(
    val rawText: String = "",
    val plateCandidates: List<String> = emptyList()
)

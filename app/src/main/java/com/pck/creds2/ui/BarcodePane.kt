package com.pck.creds2.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * BarcodePane: draws Code39 (quick key) and Code128 (ID/Password) with no external libs.
 *
 * Usage:
 *   setData(Data(Type.CODE39, "ABC"))
 *   setData(Data(Type.CODE128_ID, "1234567"))
 *   setData(Data(Type.CODE128_PW, "LongPasswordHere"))
 *
 * Notes:
 * - Code39: allowed A–Z 0–9 space - . $ / + %
 * - Code128_ID: exactly 7 digits
 * - Code128_PW: 12+ chars, ASCII 32..126 recommended
 */
class BarcodePane @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Data(val type: Type, val text: String)
    enum class Type { CODE39, CODE128_ID, CODE128_PW }

    private val paintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
    private val paintBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.FILL }

    private var data: Data? = null
    fun setData(d: Data) { data = d; invalidate() }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        // white barcode area (best scan reliability)
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paintBg)

        val payload = data?.text ?: ""
        if (payload.isEmpty() || width <= 0 || height <= 0) return

        when (data!!.type) {
            Type.CODE39      -> drawCode39(c, payload)
            // CHANGED: render ID as Code 39 (digits-only), using the same Code 39 method as your 3-key page
            Type.CODE128_ID  -> drawCode39Id(c, payload)
            Type.CODE128_PW  -> drawCode128Pw(c, payload)
        }
    }

    // ---------------------------
    // CODE 39 (no checksum)
    // ---------------------------

    private fun drawCode39(c: Canvas, sRaw: String) {
        val s = sRaw.uppercase()
        if (!s.matches(Regex("^[A-Z0-9 \\-\\.\\$/\\+%]{1,}$"))) return

        // Build full sequence: start * + data + stop *
        val seq = CharArray(s.length + 2)
        seq[0] = '*'; seq[seq.lastIndex] = '*'
        for (i in s.indices) seq[i + 1] = s[i]

        // Each char maps to 9 elements (bars/spaces), 'n' or 'w' (narrow/wide). Start with BAR.
        val patterns = CODE39_PATTERNS

        // Compute total "modules" with narrow=1, wide=3, plus 1 narrow inter-character space between chars.
        var modules = 0
        for (i in seq.indices) {
            val p = patterns[seq[i]] ?: return
            for (ch in p) modules += if (ch == 'w') 3 else 1
            if (i != seq.lastIndex) modules += 1 // inter-character narrow space
        }

        // Quiet zones: spec recommends >=10 narrow modules on each side.
        val quietModules = 10
        val totalModules = modules + quietModules * 2

        // Fit module width to available width
        val modulePx = max(2f, floor((width - 0f) / totalModules.toFloat()))
        val leftQuiet = quietModules * modulePx
        val rightLimit = width - quietModules * modulePx

        // Height ~80% of view, min 120 px
        val h = max(120f, height * 0.8f)
        val top = (height - h) / 2f

        var x = leftQuiet
        for (i in seq.indices) {
            val p = patterns[seq[i]]!!
            for ((idx, ch) in p.withIndex()) {
                val w = if (ch == 'w') 3 * modulePx else modulePx
                val isBar = (idx % 2 == 0)
                if (isBar) {
                    c.drawRect(x, top, min(x + w, rightLimit), top + h, paintBar)
                }
                x += w
            }
            if (i != seq.lastIndex) x += modulePx // inter-character gap
        }
    }

    // NEW: ID-specific wrapper that reuses the working Code 39 renderer
    private fun drawCode39Id(c: Canvas, id: String) {
        if (!id.matches(Regex("^\\d{7}$"))) return
        // Digits 0–9 are valid in Code 39, so render directly via drawCode39()
        drawCode39(c, id)
    }

    // Canonical Code39 pattern table
    private val CODE39_PATTERNS: Map<Char, String> by lazy {
        mapOf(
            '0' to "nnnwwnwnn", '1' to "wnnwnnnnw", '2' to "nnwwnnnnw", '3' to "wnwwnnnnn",
            '4' to "nnnwwnnnw", '5' to "wnnwwnnnn", '6' to "nnwwwnnnn", '7' to "nnnwnnwnw",
            '8' to "wnnwnnwnn", '9' to "nnwwnnwnn",
            'A' to "wnnnnwnnw", 'B' to "nnwnnwnnw", 'C' to "wnwnnwnnn", 'D' to "nnnnwwnnw",
            'E' to "wnnnwwnnn", 'F' to "nnwnwwnnn", 'G' to "nnnnnwwnw", 'H' to "wnnnnwwnn",
            'I' to "nnwnnwwnn", 'J' to "nnnnwwwnn",
            'K' to "wnnnnnnww", 'L' to "nnwnnnnww", 'M' to "wnwnnnnwn", 'N' to "nnnnwnnww",
            'O' to "wnnnwnnwn", 'P' to "nnwnwnnwn", 'Q' to "nnnnnnwww", 'R' to "wnnnnnwwn",
            'S' to "nnwnnnwwn", 'T' to "nnnnwnwwn",
            'U' to "wwnnnnnnw", 'V' to "nwwnnnnnw", 'W' to "wwwnnnnnn", 'X' to "nwnnwnnnw",
            'Y' to "wwnnwnnnn", 'Z' to "nwwnwnnnn",
            '-' to "nwnnnnwnw", '.' to "wwnnnnwnn", ' ' to "nwwnnnwnn", '$' to "nwnwnwnnn",
            '/' to "nwnwnnnwn", '+' to "nwnnnwnwn", '%' to "nnnwnwnwn",
            '*' to "nwnnwnwnn" // start/stop
        )
    }

    // ---------------------------
    // CODE 128
    // ---------------------------
// --- In com.pck.creds2.ui.BarcodePane.kt ---

    // NOTE: Left in place (unused now for ID), so you can switch back to Code 128 for ID later if desired.
    private fun drawCode128Id(c: Canvas, id: String) {
        // Exactly 7 digits required by your spec
        if (!id.matches(Regex("^\\d{7}$"))) return

        // Pad a leading zero so we can use Code Set C for the whole thing (pairs of digits)
        val evenDigits = "0$id"  // now 8 digits
        val codes = mutableListOf<Int>()
        var sum: Int

        // Start C
        codes += 105   // Start C
        sum = 105
        var pos = 1

        // Encode pairs 00..99 -> 0..99
        for (i in 0 until evenDigits.length step 2) {
            val v = evenDigits.substring(i, i + 2).toInt()
            codes += v
            sum += pos * v
            pos++
        }

        // checksum + stop
        val check = sum % 103
        codes += check
        codes += 106  // Stop

        drawCode128Common(c, codes)
    }

    private fun drawCode128Pw(c: Canvas, sRaw: String) {
        // Limit to 12..18 printable ASCII characters (space 0x20 to tilde 0x7E)
        val s = sRaw
        if (!s.matches(Regex("^[ -~]{12,18}$"))) return

        val codes = mutableListOf<Int>()
        var sum: Int

        codes += 104   // Start B
        sum = 104
        var pos = 1

        for (ch in s) {
            val code = ch.code
            if (code !in 32..126) return  // guard
            val v = code - 32             // Set B value 0..94
            codes += v
            sum += pos * v
            pos++
        }

        val check = sum % 103
        codes += check
        codes += 106  // Stop

        drawCode128Common(c, codes)
    }

    private fun drawCode128Common(c: Canvas, codeSeq: List<Int>) {
        if (codeSeq.isEmpty() || width <= 0 || height <= 0) return

        // Build module widths from code values, tolerate a missing STOP row.
        val patterns = ArrayList<Int>(codeSeq.size * 7)
        for (code in codeSeq) {
            val pat: IntArray? = CODE128_TABLE.getOrNull(code)
            val row = when {
                pat != null -> pat
                code == 106  -> intArrayOf(2,3,3,1,1,1,2)  // STOP fallback (7 modules)
                else         -> return                     // unknown code -> just skip drawing
            }
            for (w in row) patterns += w
        }

        val totalModules = patterns.sum()
        if (totalModules <= 0) return

        val quietModules = 10
        val modulePx = max(2f, (width.toFloat() / (totalModules + quietModules * 2)))
        val quietPx = quietModules * modulePx

        val contentWidth = totalModules * modulePx
        val left = max(quietPx, (width - contentWidth) / 2f)
        val h = max(120f, height * 0.8f)
        val top = (height - h) / 2f

        var x = left
        var drawBar = true
        for (w in patterns) {
            val wpx = w * modulePx
            if (drawBar) c.drawRect(x, top, x + wpx, top + h, paintBar)
            x += wpx
            drawBar = !drawBar
        }
    }

    private val CODE128_TABLE: Array<IntArray> by lazy {
        arrayOf(
            intArrayOf(2,1,2,2,2,2), // 0
            intArrayOf(2,2,2,1,2,2),
            intArrayOf(2,2,2,2,2,1),
            intArrayOf(1,2,1,2,2,3),
            intArrayOf(1,2,1,3,2,2),
            intArrayOf(1,3,1,2,2,2),
            intArrayOf(1,2,2,2,1,3),
            intArrayOf(1,2,2,3,1,2),
            intArrayOf(1,3,2,2,1,2),
            intArrayOf(2,2,1,2,1,3), // 9
            intArrayOf(2,2,1,3,1,2),
            intArrayOf(2,3,1,2,1,2),
            intArrayOf(1,1,2,2,3,2),
            intArrayOf(1,2,2,1,3,2),
            intArrayOf(1,2,2,2,3,1),
            intArrayOf(1,1,3,2,2,2),
            intArrayOf(1,2,3,1,2,2),
            intArrayOf(1,2,3,2,2,1),
            intArrayOf(2,2,3,2,1,1),
            intArrayOf(2,2,1,1,3,2), // 19
            intArrayOf(2,2,1,2,3,1),
            intArrayOf(2,1,3,2,1,2),
            intArrayOf(2,2,3,1,1,2),
            intArrayOf(3,1,2,1,3,1),
            intArrayOf(3,1,1,2,2,2),
            intArrayOf(3,2,1,1,2,2),
            intArrayOf(3,2,1,2,2,1),
            intArrayOf(3,1,2,2,1,2),
            intArrayOf(3,2,2,1,1,2),
            intArrayOf(3,2,2,2,1,1), // 29
            intArrayOf(2,1,2,1,2,3),
            intArrayOf(2,1,2,3,2,1),
            intArrayOf(2,3,2,1,2,1),
            intArrayOf(1,1,1,3,2,3),
            intArrayOf(1,3,1,1,2,3),
            intArrayOf(1,3,1,3,2,1),
            intArrayOf(1,1,2,3,1,3),
            intArrayOf(1,3,2,1,1,3),
            intArrayOf(1,3,2,3,1,1),
            intArrayOf(2,1,1,3,1,3), // 39
            intArrayOf(2,3,1,1,1,3),
            intArrayOf(2,3,1,3,1,1),
            intArrayOf(1,1,2,1,3,3),
            intArrayOf(1,1,2,3,3,1),
            intArrayOf(1,3,2,1,3,1),
            intArrayOf(1,1,3,1,2,3),
            intArrayOf(1,1,3,3,2,1),
            intArrayOf(1,3,3,1,2,1),
            intArrayOf(3,1,3,1,2,1), // 49
            intArrayOf(2,1,1,3,3,1),
            intArrayOf(2,3,1,1,3,1),
            intArrayOf(2,1,3,1,1,3),
            intArrayOf(2,1,3,3,1,1),
            intArrayOf(2,1,3,1,3,1),
            intArrayOf(3,1,1,1,2,3),
            intArrayOf(3,1,1,3,2,1),
            intArrayOf(3,3,1,1,2,1),
            intArrayOf(3,1,2,1,1,3),
            intArrayOf(3,1,2,3,1,1), // 59
            intArrayOf(3,3,2,1,1,1),
            intArrayOf(3,1,4,1,1,1),
            intArrayOf(2,2,1,4,1,1),
            intArrayOf(4,3,1,1,1,1),
            intArrayOf(1,1,1,2,2,4),
            intArrayOf(1,1,1,4,2,2),
            intArrayOf(1,2,1,1,2,4),
            intArrayOf(1,2,1,4,2,1),
            intArrayOf(1,4,1,1,2,2),
            intArrayOf(1,4,1,2,2,1), // 69
            intArrayOf(1,1,2,2,1,4),
            intArrayOf(1,1,2,4,1,2),
            intArrayOf(1,2,2,1,1,4),
            intArrayOf(1,2,2,4,1,1),
            intArrayOf(1,4,2,1,1,2),
            intArrayOf(1,4,2,2,1,1),
            intArrayOf(2,4,1,2,1,1),
            intArrayOf(2,2,1,1,1,4),
            intArrayOf(4,1,3,1,1,1),
            intArrayOf(2,4,1,1,1,2), // 79
            intArrayOf(1,3,4,1,1,1),
            intArrayOf(1,1,1,2,4,2),
            intArrayOf(1,2,1,1,4,2),
            intArrayOf(1,2,1,2,4,1),
            intArrayOf(1,1,4,2,1,2),
            intArrayOf(1,2,4,1,1,2),
            intArrayOf(1,2,4,2,1,1),
            intArrayOf(4,1,1,2,1,2),
            intArrayOf(4,2,1,1,1,2),
            intArrayOf(4,2,1,2,1,1), // 89
            intArrayOf(2,1,2,1,4,1),
            intArrayOf(2,1,4,1,2,1),
            intArrayOf(4,1,2,1,2,1),
            intArrayOf(2,1,2,1,1,4),
            intArrayOf(2,1,1,4,2,1),
            intArrayOf(2,1,1,1,2,4),
            intArrayOf(1,1,2,1,2,4),
            intArrayOf(1,1,2,4,2,1),
            intArrayOf(1,2,2,1,2,3),
            intArrayOf(1,2,2,3,2,1), // 99  (Code C)
            intArrayOf(1,2,3,1,2,2), // 100 (Code B)
            intArrayOf(1,3,2,1,2,2), // 101 (Code A)
            intArrayOf(2,2,2,1,2,1), // 102 (FNC1)
            intArrayOf(2,1,2,2,2,1), // 103 Start A
            intArrayOf(2,2,2,1,2,1), // 104 Start B
            intArrayOf(2,1,2,1,2,2), // 105 Start C
            intArrayOf(2,3,3,1,1,1,2) // 106 STOP (7 modules)
        )
    }
}

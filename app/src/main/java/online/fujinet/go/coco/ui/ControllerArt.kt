package online.fujinet.go.coco.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import online.fujinet.go.coco.core.Machine

/** The joysticks and the two keyboards in the desktop app's colors, which it has
 *  from photographs of the real ones. */
class ControllerArt {
    /** A machine's case and its key caps. */
    private class Skin(
        val caseTop: Int, val caseBottom: Int, val edge: Int,
        val cap: Int, val side: Int, val ink: Int, val shift: Int, val special: Int, val function: Int,
    )
    private val coco3 = Skin(0xB4B5B8, 0x8E8F93, 0x5E5F63, 0x2E2F33, 0x1F2023, 0xECECEC, 0x9FA0A5, 0x3E3F45, 0x55565C)
    private val coco2 = Skin(0xE6E1D3, 0xCFC9B8, 0x9B9484, 0x3B3A38, 0x262523, 0xF2EFE6, 0xA8A59B, 0x4A4844, 0x4A4844)
    private var skin = coco3
    fun machine(machine: Int) { skin = if (machine == Machine.COCO2) coco2 else coco3 }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private fun c(rgb: Int) = 0xFF000000.toInt() or rgb
    private fun solid(rgb: Int): Paint { fill.shader = null; fill.color = c(rgb); return fill }
    private fun stroke(rgb: Int, w: Float): Paint { line.color = c(rgb); line.strokeWidth = w; return line }
    private fun Canvas.round(b: Box, r: Float, p: Paint) = drawRoundRect(b.x, b.y, b.right, b.bottom, r, r, p)

    // A scene's parts are few and stay put: what they are drawn with is made once.
    private val shaders = HashMap<Any, Shader>()
    fun forget() = shaders.clear()
    private fun shaded(b: Box, top: Int, bottom: Int): Paint {
        fill.color = Color.BLACK
        fill.shader = shaders.getOrPut(Triple(b, top, bottom)) { LinearGradient(0f, b.y, 0f, b.bottom, c(top), c(bottom), Shader.TileMode.CLAMP) }
        return fill
    }
    /** Lit from the upper left. The shader is for a ball at 0, 0. */
    private fun ball(r: Float, light: Int, dark: Int): Paint {
        fill.color = Color.BLACK
        fill.shader = shaders.getOrPut(Triple(r, light, dark)) {
            RadialGradient(-r * 0.32f, -r * 0.35f, r * 1.3f, intArrayOf(c(light), c(dark)), null, Shader.TileMode.CLAMP)
        }
        return fill
    }
    private fun Canvas.ball(x: Float, y: Float, r: Float, light: Int, dark: Int) {
        val n = save()
        translate(x, y)
        drawCircle(0f, 0f, r, ball(r, light, dark))
        restoreToCount(n)
    }

    /** As large as [size], or as the box is wide. */
    private fun Canvas.label(str: String, b: Box, size: Float, rgb: Int) {
        if (str.isEmpty()) return
        text.color = c(rgb)
        text.textSize = 100f
        text.textSize = min(size, 100f * b.w / text.measureText(str))
        drawText(str, b.cx, b.cy + text.textSize * 0.36f, text)
    }

    /** The joystick's case, which the parts lie on. */
    fun case(canvas: Canvas, b: Box, dp: Float) {
        canvas.round(b, 9 * dp, shaded(b, 0xDDD9CF, 0xC2BDB1))
        canvas.round(b.inset(dp / 2), 9 * dp, stroke(0x8D887C, dp))
    }

    // ---- the stick ----

    /** The round gate, and the black knob at ([x], [y]) of it. */
    fun stick(canvas: Canvas, b: Box, x: Float, y: Float, touched: Boolean, digital: Boolean, dp: Float) = with(canvas) {
        val r = b.w / 2 * 0.96f
        drawCircle(b.cx, b.cy, r, solid(0x8F8B80))
        drawCircle(b.cx, b.cy, r - 4 * dp, solid(0xA9A598))
        val mark = stroke(0x7A766B, dp)
        drawLine(b.cx - r + 7 * dp, b.cy, b.cx + r - 7 * dp, b.cy, mark)
        drawLine(b.cx, b.cy - r + 7 * dp, b.cx, b.cy + r - 7 * dp, mark)
        for (i in 0 until 8) {                              // the ways it goes
            val a = Math.toRadians(i * 45.0)
            val sx = sin(a).toFloat()
            val sy = -cos(a).toFloat()
            if (digital) drawCircle(b.cx + sx * r * 0.84f, b.cy + sy * r * 0.84f, 3 * dp,
                solid(if (sectorX(i) == x && sectorY(i) == y) HELD else 0x5D5A52))
            else if (i % 2 == 1) drawLine(b.cx + sx * (r - 13 * dp), b.cy + sy * (r - 13 * dp), b.cx + sx * (r - 6 * dp), b.cy + sy * (r - 6 * dp), mark)
        }
        if (touched) drawCircle(b.cx, b.cy, r, stroke(HELD, 2.5f * dp))
        val k = b.w * 0.15f
        val cx = b.cx + x * b.w * 0.23f
        val cy = b.cy + y * b.h * 0.23f
        line.strokeCap = Paint.Cap.ROUND
        drawLine(b.cx, b.cy, cx, cy, stroke(0x1A1A1C, b.w * 0.07f))
        line.strokeCap = Paint.Cap.BUTT
        drawCircle(cx, cy + 3 * dp, k, solid(0x6F6B60))
        if (touched || x != 0f || y != 0f) drawCircle(cx, cy, k + 3 * dp, solid(HELD))
        ball(cx, cy, k, 0x5A5A60, 0x0E0E10)
    }

    // ---- buttons ----

    fun button(canvas: Canvas, b: Box, label: String, lit: Boolean, dp: Float) = with(canvas) {
        val r = min(b.w, b.h) / 2 * 0.94f
        val y = b.cy + if (lit) 2 * dp else 0f
        drawCircle(b.cx, b.cy + 4 * dp, r, solid(if (lit) 0x5E8A2C else 0x7D140E))
        if (lit) ball(b.cx, y, r, 0xC9E6A0, HELD) else ball(b.cx, y, r, 0xE5594C, 0xC8281E)
        drawCircle(b.cx, y, r, stroke(if (lit) 0xFFFFFF else 0x7D140E, (if (lit) 2f else 1f) * dp))
        label(label, Box(b.x, y - r, b.w, 2 * r), r * 0.7f, if (lit) INK else 0xFFE9E4)
    }

    fun buttons(canvas: Canvas, b: Box, first: Boolean, second: Boolean, dp: Float) {
        val (one, two) = buttonBoxes(b)
        button(canvas, one, "1", first, dp)
        button(canvas, two, "2", second, dp)
    }

    /** A switch of the app's own, or a command to type. */
    fun chip(canvas: Canvas, p: Part, lit: Boolean, dp: Float) = with(canvas) {
        val b = p.box.copy(y = p.box.y + if (lit) dp else 0f, h = min(p.box.h, 34 * dp))
            .let { it.copy(y = it.y + (p.box.h - it.h) / 2) }
        val dark = p.kind == Kind.MACRO
        round(b, 5 * dp, solid(if (lit) HELD else if (dark) 0x2A3320 else 0xE9E6DD))
        round(b, 5 * dp, stroke(if (dark) 0x5E8A2C else 0x8D887C, dp))
        label(p.label, b.inset(4 * dp), 12 * dp, if (lit) INK else if (dark) 0xD5E8BC else 0x3A3A3C)
    }

    // ---- a keyboard ----

    /** A cap's box on the screen. */
    fun place(keys: KeyCaps, area: Box, cap: Box): Box {
        val kx = area.w / keys.width
        val ky = area.h / keys.height
        return Box(area.x + cap.x * kx, area.y + cap.y * ky, cap.w * kx, cap.h * ky)
    }

    /** [held] has a cap each: bit 0 down, bit 1 latched. [chosen] is where a remote is. */
    fun keyboard(canvas: Canvas, keys: KeyCaps, outer: Box, held: IntArray, dp: Float, chosen: Int = -1) = with(canvas) {
        drawRect(outer.x, outer.y, outer.right, outer.bottom, shaded(outer, skin.caseTop, skin.caseBottom))
        drawLine(outer.x, outer.y, outer.right, outer.y, stroke(skin.edge, dp))
        val area = keyArea(outer, dp)
        for (cap in keys.caps) {
            val on = held.getOrElse(cap.index) { 0 }
            val b = place(keys, area, cap.box)
            val lit = on != 0
            val red = cap.name == "break"
            val r = min(b.w, b.h) * 0.13f
            val deep = min(3 * dp, b.h * 0.09f)
            val top = b.copy(y = b.y + if (on and 1 != 0) deep * 0.6f else 0f, h = b.h - deep)
            val face = when {
                lit -> HELD
                red -> BREAK
                cap.kind == Cap.SPECIAL || cap.kind == Cap.MODIFIER -> skin.special
                cap.kind == Cap.FUNCTION -> skin.function
                else -> skin.cap
            }
            round(b.below(deep), r, solid(if (lit) 0x5E8A2C else if (red) BREAK_SIDE else skin.side))
            round(top, r, solid(face))
            legend(cap, top, if (lit) INK else if (red) 0xFFFFFF else skin.ink, if (lit) INK else skin.shift, dp)
            if (cap.index == chosen) round(b.inset(-1.5f * dp), r + dp, stroke(0xF4F7F0, 3 * dp))
        }
    }

    private fun Canvas.legend(cap: Cap, b: Box, ink: Int, shift: Int, dp: Float) {
        val inner = b.inset(min(4 * dp, b.w * 0.08f))
        val unit = min(b.h, 52 * dp)
        when {
            cap.kind == Cap.SPACE -> Unit
            cap.shifted.isNotEmpty() -> {
                label(cap.shifted, inner.top(inner.h / 2), unit * 0.34f, shift)
                label(cap.label, inner.below(inner.h / 2), unit * 0.36f, ink)
            }
            cap.label.length == 1 -> label(cap.label, inner, unit * 0.46f, ink)
            else -> label(cap.label, inner, unit * 0.3f, ink)
        }
    }

    /** The key or button a control has, over it. */
    fun tag(canvas: Canvas, x: Float, y: Float, str: String, dp: Float, widest: Float) {
        text.textSize = 10 * dp
        val w = min(text.measureText(str) + 8 * dp, widest)
        fill.shader = null
        fill.color = 0xD0000000.toInt()
        val b = Box(x - w / 2, y - 7.5f * dp, w, 15 * dp)
        canvas.round(b, 5 * dp, fill)
        canvas.label(str, Box(b.x + 3 * dp, b.y, b.w - 6 * dp, b.h), 10 * dp, 0xFFFFFF)
    }

    companion object {
        private const val HELD = 0x8BC34A
        private const val BREAK = 0xC62828
        private const val BREAK_SIDE = 0x7F1717
        private const val INK = 0x14210A
        /** The keys' part of a keyboard's panel. */
        fun keyArea(outer: Box, dp: Float) = outer.inset(4 * dp)
    }
}

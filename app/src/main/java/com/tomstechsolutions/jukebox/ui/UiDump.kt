package com.tomstechsolutions.jukebox.ui

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult

/**
 * 0.9.16 – emulator test only (intent extra "ui_dump"): writes every text on screen with its box and whether it is cut off,
 * so tools/overlap_check.py can stop the build when texts sit on top of each other or a label is cut with "…" (Tom's rule).
 * Writes files/ui_<name>.xml in the app's own folder; nothing is sent anywhere.
 */
object UiDump {
    private fun esc(s: String) = s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", " ")

    fun run(act: Activity, name: String) {
        val sb = StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<hierarchy w=\"")
        val dv = act.window.decorView
        sb.append(dv.width).append("\" h=\"").append(dv.height).append("\">\n")
        fun views(v: View, out: MutableList<View>) { if (v is ViewRootForTest) out += v; if (v is ViewGroup) for (i in 0 until v.childCount) views(v.getChildAt(i), out) }
        val roots = ArrayList<View>(); views(dv, roots)
        for (v in roots) {
            val loc = IntArray(2); v.getLocationOnScreen(loc)
            val owner = (v as ViewRootForTest).semanticsOwner
            fun walk(n: SemanticsNode, depth: Int) {
                val c = n.config
                val text = c.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
                val b = n.boundsInWindow
                var over = false
                if (text.isNotBlank()) try {
                    val l = ArrayList<TextLayoutResult>()
                    if (c.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(l) == true) over = l.any { r -> r.didOverflowWidth || (r.lineCount > 0 && r.isLineEllipsized(r.lineCount - 1)) }
                } catch (_: Exception) { }
                val pad = " ".repeat(depth)
                sb.append(pad).append("<node text=\"").append(esc(text)).append("\" bounds=\"[")
                    .append((b.left + loc[0]).toInt()).append(',').append((b.top + loc[1]).toInt()).append("][")
                    .append((b.right + loc[0]).toInt()).append(',').append((b.bottom + loc[1]).toInt()).append("]\" overflow=\"").append(over)
                    .append("\" visible-to-user=\"").append(b.width > 0 && b.height > 0).append("\">\n")
                n.children.forEach { walk(it, depth + 1) }
                sb.append(pad).append("</node>\n")
            }
            try { walk(owner.unmergedRootSemanticsNode, 1) } catch (_: Exception) { }
        }
        sb.append("</hierarchy>\n")
        try { java.io.File(act.getExternalFilesDir(null), "ui_$name.xml").writeText(sb.toString()) } catch (_: Exception) { }
    }
}

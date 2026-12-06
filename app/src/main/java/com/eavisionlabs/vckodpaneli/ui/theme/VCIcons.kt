package com.eavisionlabs.vckodpaneli.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Uygulamaya özgü, elle çizilmiş çizgi ikonlar (24x24). */
object VCIcons {
    private fun line(name: String, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach { p ->
            b.addPath(
                pathData = addPathNodes(p),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    private fun solid(name: String, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach { p -> b.addPath(pathData = addPathNodes(p), fill = SolidColor(Color.White)) }
        return b.build()
    }

    val Search = line("search", "M10.5,4 a6.5,6.5 0 1,0 0.01,0 Z", "M15.5,15.5 L20.5,20.5")
    val Close = line("close", "M6,6 L18,18", "M18,6 L6,18")
    val Bolt = solid("bolt", "M13.5,2 L5,13.5 L10.5,13.5 L8.5,22 L19,9.5 L13.3,9.5 Z")
    val StarOutline = line("star_o", "M12,3.5 L14.6,9 L20.5,9.6 L16,13.6 L17.3,19.5 L12,16.5 L6.7,19.5 L8,13.6 L3.5,9.6 L9.4,9 Z")
    val StarFilled = solid("star_f", "M12,3.5 L14.6,9 L20.5,9.6 L16,13.6 L17.3,19.5 L12,16.5 L6.7,19.5 L8,13.6 L3.5,9.6 L9.4,9 Z")
    val Copy = line("copy", "M9,9 h10 v11 h-10 Z", "M5,15 V4 h10")
    val Keyboard = line(
        "keyboard",
        "M3,7 h18 v11 h-18 Z",
        "M6.5,10.5 h0.5", "M10,10.5 h0.5", "M13.5,10.5 h0.5", "M17,10.5 h0.5",
        "M8,14.5 h8",
    )
    val Wrench = line("setup", "M14.5,4 a4.5,4.5 0 0,0 -4,6.3 L4,16.8 L7.2,20 L13.7,13.5 a4.5,4.5 0 0,0 6.3,-4 L17.3,12 L14,10 L12,6.7 Z")
    val Clock = line("clock", "M12,3.5 a8.5,8.5 0 1,0 0.01,0 Z", "M12,7.5 V12 L15,14")
    val Check = line("check", "M5,12.5 L10,17.5 L19,7")
    val Backspace = line("bksp", "M8,5 h12 v14 h-12 L2.5,12 Z", "M11,9 L16,15", "M16,9 L11,15")
    val Swap = line("swap", "M4,8 h14 L14.5,4.5", "M20,16 H6 L9.5,19.5")
    val Info = line("info", "M12,3.5 a8.5,8.5 0 1,0 0.01,0 Z", "M12,11 V16.5", "M12,7.6 V7.7")
    val Chevron = line("chev", "M9,5 L16,12 L9,19")
    val Gamepad = line(
        "gamepad",
        "M7,8 h10 a4,4 0 0,1 4,4 v1.5 a3.5,3.5 0 0,1 -6.2,2.2 L14,14.5 h-4 L9.2,15.7 A3.5,3.5 0 0,1 3,13.5 V12 a4,4 0 0,1 4,-4 Z",
        "M7.5,10.5 V13.5", "M6,12 H9", "M16,11 h0.3", "M17.5,13 h0.3",
    )
    val Cable = line("cable", "M8,3 V8", "M16,3 V8", "M6,8 h12 v4 a6,6 0 0,1 -12,0 Z", "M12,18 V21")
}

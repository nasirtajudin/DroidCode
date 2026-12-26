package com.droidc.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Stroke icon set. Every path is copied verbatim from the approved prototype
 * so the icon language stays identical (1.65 stroke, round caps/joins, 24 viewBox).
 */
object DcIcons {

    private fun icon(name: String, d: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = addPathNodes(d),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()

    val Forge = icon("forge", "M4 19 10 5h10l-3 5h-5l-2 4h5l-2 5z")
    val Chat = icon("chat", "M20 15a3 3 0 0 1-3 3H9l-5 3V7a3 3 0 0 1 3-3h10a3 3 0 0 1 3 3z M8 9h8m-8 4h5")
    val Folder = icon("folder", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    val Code = icon("code", "m9 6-6 6 6 6m6-12 6 6-6 6")
    val Eye = icon("eye", "M2 12s4-6 10-6 10 6 10 6-4 6-10 6-10-6-10-6z M15 12a3 3 0 1 0-6 0 3 3 0 0 0 6 0z")
    val Settings = icon("settings", "M4 6h16M4 12h16M4 18h16M8 3v6m8 0v6m-5 0v6")
    val Terminal = icon("terminal", "M4 5h16a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z m3 4 3 3-3 3m6 0h4")
    val Back = icon("back", "m12 5-7 7 7 7M5 12h15")
    val Right = icon("right", "m12 5 7 7-7 7M4 12h15")
    val Up = icon("up", "m6 11 6-6 6 6m-6-6v14")
    val Down = icon("down", "m6 9 6 6 6-6")
    val Close = icon("close", "m6 6 12 12M18 6 6 18")
    val Plus = icon("plus", "M12 5v14M5 12h14")
    val Check = icon("check", "m5 12 4 4L19 6")
    val Alert = icon("alert", "M12 8v5m0 3h.01M12 3 2 20h20z")
    val Stop = icon("stop", "M7 7h10v10H7z")
    val More = icon("more", "M5 12h.01m7 0h.01m7 0h.01")
    val Branch = icon("branch", "M7 9v8m10-10v2a4 4 0 0 1-4 4H7 M9 6a2 2 0 1 0-4 0 2 2 0 0 0 4 0zm10-1a2 2 0 1 0-4 0 2 2 0 0 0 4 0zM9 19a2 2 0 1 0-4 0 2 2 0 0 0 4 0z")
    val File = icon("file", "M6 3h7l5 5v13H6z M13 3v6h5M9 13h6m-6 4h6")
    val Clock = icon("clock", "M21 12a9 9 0 1 0-18 0 9 9 0 0 0 18 0z M12 7v5l3 2")
    val Bolt = icon("bolt", "m13 2-9 12h7l-1 8 10-12h-7z")
    val Search = icon("search", "M16 10a6 6 0 1 0-12 0 6 6 0 0 0 12 0zm-1 5 5 5")
    val Copy = icon("copy", "M8 8h12v12H8z M16 4H4v12")
    val Play = icon("play", "m8 4 13 8-13 8z")
    val Save = icon("save", "M4 4h13l3 3v13H4z M8 4v6h8V4m-8 16v-6h8v6")
    val Undo = icon("undo", "M9 5 4 10l5 5m-5-5h10a5 5 0 0 1 5 5v3")
    val Redo = icon("redo", "m15 5 5 5-5 5m5-5H10a5 5 0 0 0-5 5v3")
    val Spark = icon("spark", "M12 3c0 6-3 9-9 9 6 0 9 3 9 9 0-6 3-9 9-9-6 0-9-3-9-9z")
    val Shield = icon("shield", "m12 3 8 4v5c0 5-8 9-8 9s-8-4-8-9V7z")
    val Cloud = icon("cloud", "M6 18h12a4 4 0 0 0 0-8 6 6 0 0 0-11-1 4.5 4.5 0 0 0-1 9z")
    val Link = icon("link", "m10 14 4-4m-6 6-2 2a3 3 0 0 1-4-4l5-5a3 3 0 0 1 4 0m2 6a3 3 0 0 0 4 0l5-5a3 3 0 0 0-4-4l-2 2")
    val Refresh = icon("refresh", "M20 4v6h-6M4 20v-6h6m-5 0a7 7 0 0 1 12-7l3 3M4 14l3 3a7 7 0 0 0 12-7")
    val Bell = icon("bell", "M5 17h14l-2-4V9a5 5 0 0 0-10 0v4z m5 3h4")
    val Grid = icon("grid", "M4 4h6v6H4zm10 0h6v6h-6zM4 14h6v6H4zm10 0h6v6h-6z")
    val Phone = icon("phone", "M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zm3 15h4")
    val Signal = icon("signal", "M4 19v-3m5 3v-6m5 6V9m5 10V5")
    val Battery = icon("battery", "M3 7h16v10H3z m19 3v4M6 10h9v4H6z")
    val Lock = icon("lock", "M5 10h14v10H5z m3 0V7a4 4 0 0 1 8 0v3")
    val Download = icon("download", "M12 3v12m-5-5 5 5 5-5M5 17v4h14v-4")
    val List = icon("list", "M8 6h12M8 12h12M8 18h12M4 6h.01m0 6h.01m0 6h.01")
}

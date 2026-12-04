/**
 * Thin-stroke monochrome icons drawn on a 24x24 grid in the spirit of the Nothing icon pack,
 * so the app does not depend on material-icons-extended.
 */
package com.rix.nothingtoolkit.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

object NIcons {
    val Play = filled("Play", "M8 5.5v13a1 1 0 0 0 1.5 0.85l10.2-6.5a1 1 0 0 0 0-1.7L9.5 4.65A1 1 0 0 0 8 5.5z")
    val Pause = filled("Pause", "M7 5h3.2v14H7z M13.8 5H17v14h-3.2z")
    val Next = filled("Next", "M5.5 6.2v11.6a0.8 0.8 0 0 0 1.25 0.66L15 12.66a0.8 0.8 0 0 0 0-1.32L6.75 5.54A0.8 0.8 0 0 0 5.5 6.2z M16.5 5.5h2.2v13h-2.2z")
    val Previous = filled("Previous", "M18.5 6.2v11.6a0.8 0.8 0 0 1-1.25 0.66L9 12.66a0.8 0.8 0 0 1 0-1.32l8.25-5.8A0.8 0.8 0 0 1 18.5 6.2z M5.3 5.5h2.2v13H5.3z")
    val Send = filled("Send", "M3.5 20.5l17.5-8.5L3.5 3.5v6.6l11 1.9-11 1.9z")

    val Bell = stroked("Bell", "M6 16.5V11a6 6 0 0 1 12 0v5.5l1.5 1.5h-15z M10 21h4")
    val Download = stroked("Download", "M12 4v11 M7 10.5l5 5 5-5 M5 20h14")
    val Close = stroked("Close", "M6 6l12 12 M18 6L6 18")
    val Open = stroked("Open", "M7.5 16.5l9-9 M9 7.5h7.5V15")
    val Reply = stroked("Reply", "M10 7L5 12l5 5 M5 12h9a5 5 0 0 1 5 5v1")
    val Check = stroked("Check", "M5 12.5l4.5 4.5L19 7.5")
    val Layers = stroked("Layers", "M12 4l8 4-8 4-8-4z M4 12l8 4 8-4 M4 16l8 4 8-4")
    val Music = stroked("Music", "M9 18V6l10-2v12 M9 18a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z M19 16a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z")
    val Reset = stroked("Reset", "M5 12a7 7 0 1 0 2.05-4.95 M5 4.5v3.5h3.5")
    val Phone = filled("Phone", "M6.6 10.8a15.1 15.1 0 0 0 6.6 6.6l2.2-2.2a1 1 0 0 1 1-0.25 11.4 11.4 0 0 0 3.6 0.58 1 1 0 0 1 1 1V20a1 1 0 0 1-1 1A17 17 0 0 1 3 4a1 1 0 0 1 1-1h3.5a1 1 0 0 1 1 1c0 1.25 0.2 2.45 0.57 3.57a1 1 0 0 1-0.25 1z")
    val PhoneDown = filled("PhoneDown", "M12 9c-1.6 0-3.15 0.25-4.6 0.72v3.1a1 1 0 0 1-0.56 0.9 11.5 11.5 0 0 0-2.66 1.85 1 1 0 0 1-1.4-0.02L0.3 13.07a1 1 0 0 1 0-1.41C3.35 8.78 7.46 7 12 7s8.65 1.78 11.7 4.66a1 1 0 0 1 0 1.41l-2.48 2.48a1 1 0 0 1-1.4 0.02 11.3 11.3 0 0 0-2.67-1.85 1 1 0 0 1-0.56-0.9v-3.1A14.7 14.7 0 0 0 12 9z")
    val Timer = stroked("Timer", "M12 21a8 8 0 1 0 0-16 8 8 0 0 0 0 16z M12 9v4l2.5 2 M10 2.5h4")
    val Bolt = filled("Bolt", "M13 2L4.5 13.5H11L10 22l8.5-11.5H12z")
    val Headphones = stroked("Headphones", "M4 15v-3a8 8 0 0 1 16 0v3 M4 15h3v5H5a1 1 0 0 1-1-1z M20 15h-3v5h2a1 1 0 0 0 1-1z")
    val Vibrate = stroked("Vibrate", "M8 4h8v16H8z M4 8v8 M20 8v8 M1.5 10v4 M22.5 10v4")
    val Back = stroked("Back", "M15 5l-7 7 7 7")
    val Chevron = stroked("Chevron", "M9 5l7 7-7 7")
    val Capsule = stroked("Capsule", "M7.5 8.5h9a3.5 3.5 0 0 1 0 7h-9a3.5 3.5 0 0 1 0-7z M12 12h0.01")
    val EssentialKey = stroked("EssentialKey", "M7 3h8.5a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z M19.5 7v5")
    val Palette = stroked("Palette", "M12 3a9 9 0 1 0 0 18c1 0 1.5-0.8 1.2-1.7-0.4-1 0.3-2 1.3-2H17a4 4 0 0 0 4-4c0-5-4-10.3-9-10.3z M7.5 11h0.01 M10 7.5h0.01 M14 7.5h0.01")
    val Flashlight = stroked("Flashlight", "M8 3h8v4l-2 3v11h-4V10L8 7z M12 13v2")
    val Lock = stroked("Lock", "M6.5 11h11v9.5h-11z M9 11V8a3 3 0 0 1 6 0v3")
    val Screenshot = stroked("Screenshot", "M4 8V4h4 M16 4h4v4 M20 16v4h-4 M8 20H4v-4")
    val Home = stroked("Home", "M4 11l8-7 8 7 M6 9.5V20h12V9.5")
    val Recents = stroked("Recents", "M6 6h12v12H6z M9 3h9a3 3 0 0 1 3 3v9")
    val Grid = stroked("Grid", "M4 4h7v7H4z M13 4h7v7h-7z M4 13h7v7H4z M13 13h7v7h-7z")
    val VolumeUp = stroked("VolumeUp", "M4 9.5h3l5-4v13l-5-4H4z M15.5 9a4 4 0 0 1 0 6 M18 6.5a7.5 7.5 0 0 1 0 11")
    val VolumeDown = stroked("VolumeDown", "M4 9.5h3l5-4v13l-5-4H4z M15.5 9a4 4 0 0 1 0 6")
    val Apps = stroked("Apps", "M7 4.5a2.5 2.5 0 1 0 0.01 0z M17 4.5a2.5 2.5 0 1 0 0.01 0z M7 14.5a2.5 2.5 0 1 0 0.01 0z M17 14.5a2.5 2.5 0 1 0 0.01 0z")
    val Block = stroked("Block", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z M5.6 5.6l12.8 12.8")
    val Search = stroked("Search", "M10.5 4a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13z M15.5 15.5L20 20")
    val Terminal = stroked("Terminal", "M4 5h16v14H4z M7.5 9.5l3 2.5-3 2.5 M12.5 15h4")
    val BellOff = stroked("BellOff", "M6 16.5V11a6 6 0 0 1 9.3-5 M18 10.5v6l1.5 1.5h-15 M10 21h4 M3 3l18 18")

    private fun filled(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
            .build()

    private fun stroked(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
}

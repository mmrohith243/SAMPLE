package com.gallerymind.ai.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Exact 19 custom stroke icons from GalleryMind-Interactive.zip (code.js `paths`),
 * viewport 24x24, stroke width 1.8, round cap & join.
 */
object GmIcons {
    private fun strokeIcon(name: String, pathData: String, strokeWidth: Float = 1.8f): ImageVector {
        val nodes = PathParser().parsePathString(pathData).toNodes()
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = nodes,
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ).build()
    }

    val Home: ImageVector by lazy {
        strokeIcon("GmHome", "M3 10L12 3L21 10V21H15V14H9V21H3Z")
    }
    val Gallery: ImageVector by lazy {
        strokeIcon("GmGallery", "M3 3H21V21H3ZM3 17L9 11L13 15L16 12L21 17M15 7h1v1h-1Z")
    }
    val Scan: ImageVector by lazy {
        strokeIcon("GmScan", "M12 3Q13 11 21 12Q13 13 12 21Q11 13 3 12Q11 11 12 3ZM19 2v5M16.5 4.5h5")
    }
    val Tasks: ImageVector by lazy {
        strokeIcon("GmTasks", "M4 3H20V21H4ZM8 12L11 15L17 9")
    }
    val Profile: ImageVector by lazy {
        strokeIcon("GmProfile", "M8 7a4 4 0 1 0 8 0a4 4 0 1 0-8 0M4 21a8 8 0 0 1 16 0")
    }
    val Back: ImageVector by lazy {
        strokeIcon("GmBack", "M20 12H4M11 5L4 12L11 19")
    }
    val Next: ImageVector by lazy {
        strokeIcon("GmNext", "M9 6L15 12L9 18")
    }
    val Search: ImageVector by lazy {
        strokeIcon("GmSearch", "M3 10a7 7 0 1 0 14 0a7 7 0 1 0-14 0M15 15l6 6")
    }
    val Bell: ImageVector by lazy {
        strokeIcon("GmBell", "M4 17H20L18 14V9A6 6 0 0 0 6 9V14ZM10 20Q12 23 14 20")
    }
    val Add: ImageVector by lazy {
        strokeIcon("GmAdd", "M4 12H20M12 4V20")
    }
    val Heart: ImageVector by lazy {
        strokeIcon("GmHeart", "M12 21L3 12C-3 4 8 0 12 7C16 0 27 4 21 12Z")
    }
    val HeartFilled: ImageVector by lazy {
        val nodes = PathParser()
            .parsePathString("M12 21L3 12C-3 4 8 0 12 7C16 0 27 4 21 12Z")
            .toNodes()
        ImageVector.Builder(
            name = "GmHeartFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = nodes,
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.4f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ).build()
    }
    val Date: ImageVector by lazy {
        strokeIcon("GmDate", "M3 5H21V21H3ZM3 10H21M8 3V7M16 3V7M8 15h2")
    }
    val Shield: ImageVector by lazy {
        strokeIcon("GmShield", "M12 2L21 6Q21 19 12 22Q3 19 3 6ZM9 12L11 14L16 9")
    }
    val Time: ImageVector by lazy {
        strokeIcon("GmTime", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0M12 6V12L16 14")
    }
    val Menu: ImageVector by lazy {
        strokeIcon("GmMenu", "M3 6H21M3 12H15M3 18H18")
    }
    val Camera: ImageVector by lazy {
        strokeIcon("GmCamera", "M2 7H7L9 4H15L17 7H22V20H2ZM8 13a4 4 0 1 0 8 0a4 4 0 1 0-8 0")
    }
    val Check: ImageVector by lazy {
        strokeIcon("GmCheck", "M4 12L9 17L20 6")
    }
    val Text: ImageVector by lazy {
        strokeIcon("GmText", "M4 8V4H20V8M12 4V20M8 20H16")
    }
    val Logo: ImageVector by lazy {
        strokeIcon(
            "GmLogo",
            "M3 5H12M3 5V20H20V13M3 17L9 11L15 17L20 13M18 2Q18 7 23 7Q18 7 18 12Q18 7 13 7Q18 7 18 2M8 11a1 1 0 1 0 2 0a1 1 0 1 0-2 0",
            strokeWidth = 1.9f
        )
    }
}

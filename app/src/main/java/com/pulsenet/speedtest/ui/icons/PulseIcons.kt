package com.pulsenet.speedtest.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight custom vector icons (~10 KB total vs ~12 MB material-icons-extended).
 */
object PulseIcons {

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private val stroke = SolidColor(Color.Black)

    val Speed: ImageVector by lazy {
        icon("Speed") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 16.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 19.5f, 16.5f)
            }
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 13.5f)
                lineTo(16.2f, 9.2f)
            }
            path(fill = stroke) {
                moveTo(12f, 12f)
                arcTo(1.6f, 1.6f, 0f, true, true, 12f, 15.2f)
                arcTo(1.6f, 1.6f, 0f, true, true, 12f, 12f)
                close()
            }
        }
    }

    val Quality: ImageVector by lazy {
        icon("Quality") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 12f)
                lineTo(7f, 12f)
                lineTo(9.5f, 5.5f)
                lineTo(13.5f, 18.5f)
                lineTo(16.5f, 12f)
                lineTo(21f, 12f)
            }
        }
    }

    val AppsShield: ImageVector by lazy {
        icon("AppsShield") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 15.9f, 19.7f, 12f, 21f)
                curveTo(8.1f, 19.7f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.2f, 12.2f)
                lineTo(11.1f, 14.1f)
                lineTo(15.2f, 9.8f)
            }
        }
    }

    val Report: ImageVector by lazy {
        icon("Report") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 3.5f)
                horizontalLineTo(14.5f)
                lineTo(18.5f, 7.5f)
                verticalLineTo(19.5f)
                curveTo(18.5f, 20.1f, 18f, 20.5f, 17.5f, 20.5f)
                horizontalLineTo(6.5f)
                curveTo(6f, 20.5f, 5.5f, 20.1f, 5.5f, 19.5f)
                verticalLineTo(4.5f)
                curveTo(5.5f, 3.9f, 6f, 3.5f, 6f, 3.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(8.5f, 12f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 15.8f)
                horizontalLineTo(13.5f)
                moveTo(8.5f, 8.2f)
                horizontalLineTo(11.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(4f, 12f)
                horizontalLineTo(20f)
                moveTo(4f, 17f)
                horizontalLineTo(20f)
            }
            path(fill = stroke) {
                moveTo(9f, 5.2f)
                arcTo(1.8f, 1.8f, 0f, true, true, 9f, 8.8f)
                arcTo(1.8f, 1.8f, 0f, true, true, 9f, 5.2f)
                close()
                moveTo(15f, 10.2f)
                arcTo(1.8f, 1.8f, 0f, true, true, 15f, 13.8f)
                arcTo(1.8f, 1.8f, 0f, true, true, 15f, 10.2f)
                close()
                moveTo(10f, 15.2f)
                arcTo(1.8f, 1.8f, 0f, true, true, 10f, 18.8f)
                arcTo(1.8f, 1.8f, 0f, true, true, 10f, 15.2f)
                close()
            }
        }
    }

    val Wifi: ImageVector by lazy {
        icon("Wifi") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(3.5f, 9.5f)
                arcTo(12.2f, 12.2f, 0f, false, true, 20.5f, 9.5f)
                moveTo(6.8f, 13f)
                arcTo(7.5f, 7.5f, 0f, false, true, 17.2f, 13f)
                moveTo(10f, 16.3f)
                arcTo(3.1f, 3.1f, 0f, false, true, 14f, 16.3f)
            }
            path(fill = stroke) {
                moveTo(12f, 18.2f)
                arcTo(1.3f, 1.3f, 0f, true, true, 12f, 20.8f)
                arcTo(1.3f, 1.3f, 0f, true, true, 12f, 18.2f)
                close()
            }
        }
    }

    val Globe: ImageVector by lazy {
        icon("Globe") {
            path(stroke = stroke, strokeLineWidth = 1.8f) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.5f) {
                moveTo(3.8f, 12f)
                horizontalLineTo(20.2f)
                moveTo(12f, 3.5f)
                curveTo(14.8f, 6.2f, 14.8f, 17.8f, 12f, 20.5f)
                moveTo(12f, 3.5f)
                curveTo(9.2f, 6.2f, 9.2f, 17.8f, 12f, 20.5f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, true, true, 17.3f, 6.7f)
                lineTo(19.5f, 8.8f)
            }
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19.5f, 4.5f)
                verticalLineTo(8.8f)
                horizontalLineTo(15.2f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 9.5f)
                lineTo(12f, 15f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.5f, 6.5f)
                lineTo(15f, 12f)
                lineTo(9.5f, 17.5f)
            }
        }
    }

    val Share: ImageVector by lazy {
        icon("Share") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15f)
                verticalLineTo(4f)
                moveTo(8f, 7.8f)
                lineTo(12f, 3.8f)
                lineTo(16f, 7.8f)
                moveTo(5.5f, 12.5f)
                verticalLineTo(18.5f)
                curveTo(5.5f, 19.3f, 6.2f, 20f, 7f, 20f)
                horizontalLineTo(17f)
                curveTo(17.8f, 20f, 18.5f, 19.3f, 18.5f, 18.5f)
                verticalLineTo(12.5f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 7f)
                horizontalLineTo(19.5f)
                moveTo(9.5f, 7f)
                verticalLineTo(4.8f)
                horizontalLineTo(14.5f)
                verticalLineTo(7f)
                moveTo(6.8f, 7f)
                lineTo(7.6f, 19.2f)
                curveTo(7.7f, 19.7f, 8.1f, 20f, 8.6f, 20f)
                horizontalLineTo(15.4f)
                curveTo(15.9f, 20f, 16.3f, 19.7f, 16.4f, 19.2f)
                lineTo(17.2f, 7f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.5f, 12.5f)
                lineTo(10f, 17f)
                lineTo(18.8f, 7.5f)
            }
        }
    }

    val Play: ImageVector by lazy {
        icon("Play") {
            path(fill = stroke, pathFillType = PathFillType.NonZero) {
                moveTo(7.5f, 5.5f)
                lineTo(19f, 12f)
                lineTo(7.5f, 18.5f)
                close()
            }
        }
    }

    val Stop: ImageVector by lazy {
        icon("Stop") {
            path(fill = stroke) {
                moveTo(7f, 7f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                horizontalLineTo(7f)
                close()
            }
        }
    }

    val Info: ImageVector by lazy {
        icon("Info") {
            path(stroke = stroke, strokeLineWidth = 1.9f) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 11f)
                verticalLineTo(16.2f)
            }
            path(fill = stroke) {
                moveTo(12f, 7.2f)
                arcTo(1.1f, 1.1f, 0f, true, true, 12f, 9.4f)
                arcTo(1.1f, 1.1f, 0f, true, true, 12f, 7.2f)
                close()
            }
        }
    }

    val Book: ImageVector by lazy {
        icon("Book") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 6f)
                curveTo(10.2f, 4.7f, 7.8f, 4.2f, 4.5f, 4.5f)
                verticalLineTo(18.5f)
                curveTo(7.8f, 18.2f, 10.2f, 18.7f, 12f, 20f)
                curveTo(13.8f, 18.7f, 16.2f, 18.2f, 19.5f, 18.5f)
                verticalLineTo(4.5f)
                curveTo(16.2f, 4.2f, 13.8f, 4.7f, 12f, 6f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 6f)
                verticalLineTo(20f)
            }
        }
    }

    val Cellular: ImageVector by lazy {
        icon("Cellular") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(5f, 19f)
                verticalLineTo(16.5f)
                moveTo(9.7f, 19f)
                verticalLineTo(13f)
                moveTo(14.3f, 19f)
                verticalLineTo(9.2f)
                moveTo(19f, 19f)
                verticalLineTo(5f)
            }
        }
    }

    val ArrowDownCircle: ImageVector by lazy {
        icon("ArrowDownCircle") {
            path(stroke = stroke, strokeLineWidth = 1.8f) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 8.2f)
                verticalLineTo(15.6f)
                moveTo(8.8f, 12.6f)
                lineTo(12f, 15.8f)
                lineTo(15.2f, 12.6f)
            }
        }
    }

    val ArrowUpCircle: ImageVector by lazy {
        icon("ArrowUpCircle") {
            path(stroke = stroke, strokeLineWidth = 1.8f) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15.8f)
                verticalLineTo(8.4f)
                moveTo(8.8f, 11.4f)
                lineTo(12f, 8.2f)
                lineTo(15.2f, 11.4f)
            }
        }
    }

    val Server: ImageVector by lazy {
        icon("Server") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 5.5f)
                horizontalLineTo(19f)
                verticalLineTo(10.5f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 13.5f)
                horizontalLineTo(19f)
                verticalLineTo(18.5f)
                horizontalLineTo(5f)
                close()
            }
            path(fill = stroke) {
                moveTo(8f, 7.2f)
                arcTo(0.9f, 0.9f, 0f, true, true, 8f, 9f)
                arcTo(0.9f, 0.9f, 0f, true, true, 8f, 7.2f)
                close()
                moveTo(8f, 15.2f)
                arcTo(0.9f, 0.9f, 0f, true, true, 8f, 17f)
                arcTo(0.9f, 0.9f, 0f, true, true, 8f, 15.2f)
                close()
            }
        }
    }

    val Bolt: ImageVector by lazy {
        icon("Bolt") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(13.2f, 3.2f)
                lineTo(6.2f, 13.2f)
                horizontalLineTo(12f)
                lineTo(10.8f, 20.8f)
                lineTo(17.8f, 10.8f)
                horizontalLineTo(12f)
                close()
            }
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(10.8f, 4.2f)
                arcTo(6.6f, 6.6f, 0f, true, true, 10.79f, 4.2f)
                close()
                moveTo(15.8f, 15.8f)
                lineTo(20f, 20f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }
    }

    val Gamepad: ImageVector by lazy {
        icon("Gamepad") {
            path(stroke = stroke, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 8.5f)
                horizontalLineTo(17.5f)
                curveTo(19.5f, 8.5f, 20.8f, 10.2f, 20.4f, 12.2f)
                lineTo(19.6f, 16.2f)
                curveTo(19.3f, 17.6f, 17.7f, 18.2f, 16.6f, 17.3f)
                lineTo(14.5f, 15.5f)
                horizontalLineTo(9.5f)
                lineTo(7.4f, 17.3f)
                curveTo(6.3f, 18.2f, 4.7f, 17.6f, 4.4f, 16.2f)
                lineTo(3.6f, 12.2f)
                curveTo(3.2f, 10.2f, 4.5f, 8.5f, 6.5f, 8.5f)
                close()
                moveTo(8.5f, 11.2f)
                verticalLineTo(13.8f)
                moveTo(7.2f, 12.5f)
                horizontalLineTo(9.8f)
            }
            path(fill = stroke) {
                moveTo(15.5f, 11f)
                arcTo(0.8f, 0.8f, 0f, true, true, 15.5f, 12.6f)
                arcTo(0.8f, 0.8f, 0f, true, true, 15.5f, 11f)
                close()
                moveTo(17.3f, 12.6f)
                arcTo(0.8f, 0.8f, 0f, true, true, 17.3f, 14.2f)
                arcTo(0.8f, 0.8f, 0f, true, true, 17.3f, 12.6f)
                close()
            }
        }
    }

    val Video: ImageVector by lazy {
        icon("Video") {
            path(stroke = stroke, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6.5f)
                horizontalLineTo(20f)
                verticalLineTo(17.5f)
                horizontalLineTo(4f)
                close()
            }
            path(fill = stroke) {
                moveTo(10.2f, 9.4f)
                lineTo(15.2f, 12f)
                lineTo(10.2f, 14.6f)
                close()
            }
        }
    }

    val PhoneCall: ImageVector by lazy {
        icon("PhoneCall") {
            path(stroke = stroke, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.5f, 7.5f)
                horizontalLineTo(14.5f)
                verticalLineTo(16.5f)
                horizontalLineTo(5.5f)
                close()
                moveTo(14.5f, 10.5f)
                lineTo(19.5f, 8f)
                verticalLineTo(16f)
                lineTo(14.5f, 13.5f)
            }
        }
    }
}

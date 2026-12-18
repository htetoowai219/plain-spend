package com.plainsuite.plainspend.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object PlainIcons {

    private fun icon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private val stroke = SolidColor(Color.Black)

    val Spend: ImageVector by lazy {
        icon("Spend") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 5f)
                horizontalLineTo(7f)
                arcTo(2f, 2f, 0f, false, false, 5f, 7f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 7f, 21f)
                horizontalLineTo(17f)
                arcTo(2f, 2f, 0f, false, false, 19f, 19f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, false, false, 17f, 5f)
                horizontalLineTo(15f)

                moveTo(10f, 3f)
                horizontalLineTo(14f)
                arcTo(1f, 1f, 0f, false, true, 15f, 4f)
                verticalLineTo(6f)
                arcTo(1f, 1f, 0f, false, true, 14f, 7f)
                horizontalLineTo(10f)
                arcTo(1f, 1f, 0f, false, true, 9f, 6f)
                verticalLineTo(4f)
                arcTo(1f, 1f, 0f, false, true, 10f, 3f)
                close()

                moveTo(9f, 12f)
                horizontalLineTo(15f)
                moveTo(9f, 16f)
                horizontalLineTo(13f)
            }
        }
    }

    val Savings: ImageVector by lazy {
        icon("Savings") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(21f, 7.5f)
                lineTo(12f, 12f)
                lineTo(3f, 7.5f)
                close()

                moveTo(3f, 12f)
                lineTo(12f, 16.5f)
                lineTo(21f, 12f)

                moveTo(3f, 16.5f)
                lineTo(12f, 21f)
                lineTo(21f, 16.5f)
            }
        }
    }

    val Overview: ImageVector by lazy {
        icon("Overview") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                horizontalLineTo(14f)
                moveTo(4f, 12f)
                horizontalLineTo(20f)
                moveTo(4f, 18f)
                horizontalLineTo(10f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 9f)
                arcTo(3f, 3f, 0f, true, false, 12f, 15f)
                arcTo(3f, 3f, 0f, true, false, 12f, 9f)
                close()
                moveTo(19.4f, 15f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.73f, 16.82f)
                lineTo(19.79f, 16.88f)
                arcTo(2f, 2f, 0f, false, true, 16.96f, 19.71f)
                lineTo(16.9f, 19.65f)
                arcTo(1.65f, 1.65f, 0f, false, false, 15.08f, 19.32f)
                arcTo(1.65f, 1.65f, 0f, false, false, 14.08f, 20.83f)
                verticalLineTo(21f)
                arcTo(2f, 2f, 0f, false, true, 10.08f, 21f)
                verticalLineTo(20.91f)
                arcTo(1.65f, 1.65f, 0f, false, false, 9f, 19.4f)
                arcTo(1.65f, 1.65f, 0f, false, false, 7.18f, 19.73f)
                lineTo(7.12f, 19.79f)
                arcTo(2f, 2f, 0f, false, true, 4.29f, 16.96f)
                lineTo(4.35f, 16.9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.68f, 15.08f)
                arcTo(1.65f, 1.65f, 0f, false, false, 3.17f, 14.08f)
                horizontalLineTo(3f)
                arcTo(2f, 2f, 0f, false, true, 3f, 10.08f)
                horizontalLineTo(3.09f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.6f, 9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.27f, 7.18f)
                lineTo(4.21f, 7.12f)
                arcTo(2f, 2f, 0f, false, true, 7.04f, 4.29f)
                lineTo(7.1f, 4.35f)
                arcTo(1.65f, 1.65f, 0f, false, false, 8.92f, 4.68f)
                horizontalLineTo(9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 10f, 3.17f)
                verticalLineTo(3f)
                arcTo(2f, 2f, 0f, false, true, 14f, 3f)
                verticalLineTo(3.09f)
                arcTo(1.65f, 1.65f, 0f, false, false, 15f, 4.6f)
                arcTo(1.65f, 1.65f, 0f, false, false, 16.82f, 4.27f)
                lineTo(16.88f, 4.21f)
                arcTo(2f, 2f, 0f, false, true, 19.71f, 7.04f)
                lineTo(19.65f, 7.1f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.32f, 8.92f)
                verticalLineTo(9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 20.83f, 10f)
                horizontalLineTo(21f)
                arcTo(2f, 2f, 0f, false, true, 21f, 14f)
                horizontalLineTo(20.91f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.4f, 15f)
                close()
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        icon("Minus") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Back: ImageVector by lazy {
        icon("Back") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(12f, 19f)
                lineTo(5f, 12f)
                lineTo(12f, 5f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val Backspace: ImageVector by lazy {
        icon("Backspace") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 4f)
                horizontalLineTo(8f)
                lineTo(1f, 12f)
                lineTo(8f, 20f)
                horizontalLineTo(21f)
                arcTo(2f, 2f, 0f, false, false, 23f, 18f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, false, 21f, 4f)
                close()
                moveTo(18f, 9f)
                lineTo(12f, 15f)
                moveTo(12f, 9f)
                lineTo(18f, 15f)
            }
        }
    }

    val Export: ImageVector by lazy {
        icon("Export") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 15f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(15f)
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
                moveTo(12f, 15f)
                verticalLineTo(3f)
            }
        }
    }

    val Import: ImageVector by lazy {
        icon("Import") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 15f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(15f)
                moveTo(17f, 8f)
                lineTo(12f, 3f)
                lineTo(7f, 8f)
                moveTo(12f, 3f)
                verticalLineTo(15f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                moveTo(19f, 6f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 17f, 22f)
                horizontalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 5f, 20f)
                verticalLineTo(6f)
                moveTo(8f, 6f)
                verticalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 10f, 2f)
                horizontalLineTo(14f)
                arcTo(2f, 2f, 0f, false, true, 16f, 4f)
                verticalLineTo(6f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20f)
                horizontalLineTo(21f)
                moveTo(16.5f, 3.5f)
                arcTo(2.121f, 2.121f, 0f, false, true, 19.5f, 6.5f)
                lineTo(7f, 19f)
                lineTo(3f, 20f)
                lineTo(4f, 16f)
                close()
            }
        }
    }

    val Coffee: ImageVector by lazy {
        icon("Coffee") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 8f)
                horizontalLineTo(18f)
                arcTo(4f, 4f, 0f, true, true, 18f, 16f)
                horizontalLineTo(17f)

                moveTo(3f, 8f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                arcTo(4f, 4f, 0f, false, true, 13f, 21f)
                horizontalLineTo(7f)
                arcTo(4f, 4f, 0f, false, true, 3f, 17f)
                close()

                moveTo(6f, 2f)
                verticalLineTo(5f)
                moveTo(10f, 2f)
                verticalLineTo(5f)
                moveTo(14f, 2f)
                verticalLineTo(5f)
            }
        }
    }

    val Food: ImageVector by lazy {
        icon("Food") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 2f)
                verticalLineTo(9f)
                arcTo(2f, 2f, 0f, false, false, 5f, 11f)
                horizontalLineTo(9f)
                arcTo(2f, 2f, 0f, false, false, 11f, 9f)
                verticalLineTo(2f)

                moveTo(7f, 2f)
                verticalLineTo(22f)

                moveTo(21f, 15f)
                verticalLineTo(2f)
                arcTo(5f, 5f, 0f, false, false, 16f, 7f)
                verticalLineTo(13f)
                arcTo(2f, 2f, 0f, false, false, 18f, 15f)
                horizontalLineTo(21f)
                verticalLineTo(22f)
            }
        }
    }

    val Transport: ImageVector by lazy {
        icon("Transport") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 3f)
                horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, true, 20f, 5f)
                verticalLineTo(15f)
                arcTo(2f, 2f, 0f, false, true, 18f, 17f)
                horizontalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 4f, 15f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 6f, 3f)
                close()

                moveTo(4f, 11f)
                horizontalLineTo(20f)
                moveTo(8f, 17f)
                lineTo(6f, 21f)
                moveTo(16f, 17f)
                lineTo(18f, 21f)
                moveTo(8f, 14f)
                horizontalLineTo(8.1f)
                moveTo(16f, 14f)
                horizontalLineTo(16.1f)
            }
        }
    }

    val Groceries: ImageVector by lazy {
        icon("Groceries") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 2f)
                lineTo(3f, 6f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, false, 5f, 22f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 21f, 20f)
                verticalLineTo(6f)
                lineTo(18f, 2f)
                close()

                moveTo(3f, 6f)
                horizontalLineTo(21f)

                moveTo(16f, 10f)
                arcTo(4f, 4f, 0f, false, true, 8f, 10f)
            }
        }
    }

    val Bills: ImageVector by lazy {
        icon("Bills") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 2f)
                lineTo(3f, 14f)
                horizontalLineTo(12f)
                lineTo(11f, 22f)
                lineTo(21f, 10f)
                horizontalLineTo(12f)
                close()
            }
        }
    }

    val Misc: ImageVector by lazy {
        icon("Misc") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.59f, 13.41f)
                lineTo(13.42f, 20.58f)
                arcTo(2f, 2f, 0f, false, true, 10.59f, 20.58f)
                lineTo(2f, 12f)
                verticalLineTo(2f)
                horizontalLineTo(12f)
                lineTo(20.59f, 10.59f)
                arcTo(2f, 2f, 0f, false, true, 20.59f, 13.41f)
                close()
                moveTo(7f, 7f)
                horizontalLineTo(7.1f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        icon("Calendar") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 6f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 19f, 22f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 20f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 5f, 4f)
                close()

                moveTo(16f, 2f)
                verticalLineTo(6f)
                moveTo(8f, 2f)
                verticalLineTo(6f)
                moveTo(3f, 10f)
                horizontalLineTo(21f)
            }
        }
    }

    val ScanReceipt: ImageVector by lazy {
        icon("ScanReceipt") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Viewfinder corners
                moveTo(3f, 7f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                horizontalLineTo(7f)

                moveTo(17f, 3f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 5f)
                verticalLineTo(7f)

                moveTo(21f, 17f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(17f)

                moveTo(7f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(17f)

                // Receipt lines / scan line
                moveTo(7f, 12f)
                horizontalLineTo(17f)
                moveTo(8f, 8f)
                horizontalLineTo(14f)
                moveTo(8f, 16f)
                horizontalLineTo(13f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        icon("Eye") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                curveTo(4.5f, 7.5f, 8f, 5.5f, 12f, 5.5f)
                curveTo(16f, 5.5f, 19.5f, 7.5f, 22f, 12f)
                curveTo(19.5f, 16.5f, 16f, 18.5f, 12f, 18.5f)
                curveTo(8f, 18.5f, 4.5f, 16.5f, 2f, 12f)
                close()
                moveTo(12f, 9f)
                arcTo(3f, 3f, 0f, true, false, 12f, 15f)
                arcTo(3f, 3f, 0f, true, false, 12f, 9f)
                close()
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        icon("EyeOff") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(10.58f, 10.58f)
                arcTo(2f, 2f, 0f, false, false, 13.42f, 13.42f)
                moveTo(9.88f, 5.09f)
                curveTo(10.57f, 4.9f, 11.28f, 4.8f, 12f, 4.8f)
                curveTo(16f, 4.8f, 19.5f, 7f, 22f, 12f)
                curveTo(21.15f, 13.7f, 20.1f, 15.1f, 18.85f, 16.15f)
                moveTo(6.61f, 6.61f)
                curveTo(4.78f, 7.85f, 3.22f, 9.68f, 2f, 12f)
                curveTo(4.5f, 17f, 8f, 19.2f, 12f, 19.2f)
                curveTo(13.5f, 19.2f, 14.92f, 18.88f, 16.2f, 18.28f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        icon("Mic") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                arcTo(3f, 3f, 0f, false, true, 15f, 5f)
                verticalLineTo(11f)
                arcTo(3f, 3f, 0f, false, true, 9f, 11f)
                verticalLineTo(5f)
                arcTo(3f, 3f, 0f, false, true, 12f, 2f)
                close()

                moveTo(19f, 10f)
                verticalLineTo(11f)
                arcTo(7f, 7f, 0f, false, true, 5f, 11f)
                verticalLineTo(10f)

                moveTo(12f, 18f)
                verticalLineTo(22f)
                moveTo(8f, 22f)
                horizontalLineTo(16f)
            }
        }
    }

    val Stop: ImageVector by lazy {
        icon("Stop") {
            path(
                stroke = stroke,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 5f)
                horizontalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 19f, 7f)
                verticalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 17f, 19f)
                horizontalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 5f, 17f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 7f, 5f)
                close()
            }
        }
    }
}

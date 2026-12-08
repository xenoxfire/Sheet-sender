package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {
    private fun buildIcon(name: String, block: PathBuilder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                block()
            }
        }.build()
    }

    val DashboardFilled: ImageVector by lazy {
        buildIcon("DashboardFilled") {
            moveTo(3f, 13f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineTo(3f); verticalLineToRelative(10f); close()
            moveTo(3f, 21f); horizontalLineToRelative(8f); verticalLineToRelative(-6f); horizontalLineTo(3f); verticalLineToRelative(6f); close()
            moveTo(13f, 21f); horizontalLineToRelative(8f); verticalLineTo(11f); horizontalLineToRelative(-8f); verticalLineToRelative(10f); close()
            moveTo(13f, 3f); verticalLineToRelative(6f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineToRelative(-8f); close()
        }
    }

    val DashboardOutlined: ImageVector by lazy {
        buildIcon("DashboardOutlined") {
            moveTo(19f, 5f); verticalLineToRelative(2f); horizontalLineToRelative(-4f); verticalLineTo(5f); horizontalLineToRelative(4f)
            moveTo(9f, 5f); verticalLineToRelative(6f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineToRelative(4f)
            moveTo(19f, 13f); verticalLineToRelative(6f); horizontalLineToRelative(-4f); verticalLineToRelative(-6f); horizontalLineToRelative(4f)
            moveTo(9f, 17f); verticalLineToRelative(2f); horizontalLineTo(5f); verticalLineToRelative(-2f); horizontalLineToRelative(4f)
            moveTo(21f, 3f); horizontalLineToRelative(-8f); verticalLineToRelative(6f); horizontalLineToRelative(8f); verticalLineTo(3f); close()
            moveTo(11f, 3f); horizontalLineTo(3f); verticalLineToRelative(10f); horizontalLineToRelative(8f); verticalLineTo(3f); close()
            moveTo(21f, 11f); horizontalLineToRelative(-8f); verticalLineToRelative(10f); horizontalLineToRelative(8f); verticalLineTo(11f); close()
            moveTo(11f, 15f); horizontalLineTo(3f); verticalLineToRelative(6f); horizontalLineToRelative(8f); verticalLineToRelative(-6f); close()
        }
    }

    val TableChartFilled: ImageVector by lazy {
        buildIcon("TableChartFilled") {
            moveTo(10f, 10.02f); horizontalLineToRelative(5f); verticalLineTo(21f); horizontalLineToRelative(-5f); close()
            moveTo(17f, 21f); horizontalLineToRelative(3f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineToRelative(-9f); horizontalLineToRelative(-5f); verticalLineToRelative(11f); close()
            moveTo(20f, 3f); horizontalLineTo(5f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(3f); horizontalLineToRelative(19f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(3f, 19f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(3f); verticalLineTo(10f); horizontalLineTo(3f); verticalLineToRelative(9f); close()
        }
    }

    val TableChartOutlined: ImageVector by lazy {
        buildIcon("TableChartOutlined") {
            moveTo(20f, 3f); horizontalLineTo(5f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(15f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(20f, 5f); verticalLineToRelative(3f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineToRelative(15f); close()
            moveTo(15f, 19f); horizontalLineToRelative(-5f); verticalLineToRelative(-9f); horizontalLineToRelative(5f); verticalLineToRelative(9f); close()
            moveTo(5f, 10f); horizontalLineToRelative(3f); verticalLineToRelative(9f); horizontalLineTo(5f); verticalLineToRelative(-9f); close()
            moveTo(17f, 19f); verticalLineToRelative(-9f); horizontalLineToRelative(3f); verticalLineToRelative(9f); horizontalLineToRelative(-3f); close()
        }
    }

    val Terminal: ImageVector by lazy {
        buildIcon("Terminal") {
            moveTo(20f, 4f); horizontalLineTo(4f); curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f); curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(16f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(6f); curveToRelative(0f, -1.1f, -0.89f, -2f, -2f, -2f); close()
            moveTo(20f, 18f); horizontalLineTo(4f); verticalLineTo(8f); horizontalLineToRelative(16f); verticalLineToRelative(10f); close()
            moveTo(18f, 17f); horizontalLineToRelative(-6f); verticalLineToRelative(-2f); horizontalLineToRelative(6f); verticalLineToRelative(2f); close()
            moveTo(7.5f, 17f); lineToRelative(-1.41f, -1.41f); lineTo(8.67f, 13f); lineToRelative(-2.59f, -2.59f); lineTo(7.5f, 9f); lineToRelative(4f, 4f); lineToRelative(-4f, 4f); close()
        }
    }

    val Pause: ImageVector by lazy {
        buildIcon("Pause") {
            moveTo(6f, 19f); horizontalLineToRelative(4f); verticalLineTo(5f); horizontalLineTo(6f); verticalLineToRelative(14f); close()
            moveTo(14f, 5f); verticalLineToRelative(14f); horizontalLineToRelative(4f); verticalLineTo(5f); horizontalLineToRelative(-4f); close()
        }
    }

    val Stop: ImageVector by lazy {
        buildIcon("Stop") {
            moveTo(6f, 6f); horizontalLineToRelative(12f); verticalLineToRelative(12f); horizontalLineTo(6f); close()
        }
    }

    val Science: ImageVector by lazy {
        buildIcon("Science") {
            moveTo(19.8f, 18.4f); lineTo(14f, 10.67f); verticalLineTo(6.5f); lineToRelative(1.35f, -1.69f); curveTo(15.61f, 4.48f, 15.38f, 4f, 14.96f, 4f); horizontalLineTo(9.04f); curveTo(8.62f, 4f, 8.39f, 4.48f, 8.65f, 4.81f); lineTo(10f, 6.5f); verticalLineToRelative(4.17f); lineTo(4.2f, 18.4f); curveTo(3.71f, 19.06f, 4.18f, 20f, 5f, 20f); horizontalLineToRelative(14f); curveTo(19.82f, 20f, 20.29f, 19.06f, 19.8f, 18.4f); close()
        }
    }

    val BatteryAlert: ImageVector by lazy {
        buildIcon("BatteryAlert") {
            moveTo(15.67f, 4f); horizontalLineTo(14f); verticalLineTo(2f); horizontalLineToRelative(-4f); verticalLineToRelative(2f); horizontalLineTo(8.33f); curveTo(7.6f, 4f, 7f, 4.6f, 7f, 5.33f); verticalLineToRelative(15.33f); curveTo(7f, 21.4f, 7.6f, 22f, 8.33f, 22f); horizontalLineToRelative(7.33f); curveToRelative(0.74f, 0f, 1.34f, -0.6f, 1.34f, -1.33f); verticalLineTo(5.33f); curveTo(17f, 4.6f, 16.4f, 4f, 15.67f, 4f); close()
            moveTo(13f, 18f); horizontalLineToRelative(-2f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
            moveTo(13f, 14f); horizontalLineToRelative(-2f); verticalLineTo(9f); horizontalLineToRelative(2f); verticalLineToRelative(5f); close()
        }
    }

    val BatteryChargingFull: ImageVector by lazy {
        buildIcon("BatteryChargingFull") {
            moveTo(15.67f, 4f); horizontalLineTo(14f); verticalLineTo(2f); horizontalLineToRelative(-4f); verticalLineToRelative(2f); horizontalLineTo(8.33f); curveTo(7.6f, 4f, 7f, 4.6f, 7f, 5.33f); verticalLineToRelative(15.33f); curveTo(7f, 21.4f, 7.6f, 22f, 8.33f, 22f); horizontalLineToRelative(7.33f); curveToRelative(0.74f, 0f, 1.34f, -0.6f, 1.34f, -1.33f); verticalLineTo(5.33f); curveTo(17f, 4.6f, 16.4f, 4f, 15.67f, 4f); close()
            moveTo(11f, 20f); verticalLineToRelative(-5.5f); horizontalLineTo(9f); lineTo(13f, 7f); verticalLineToRelative(5.5f); horizontalLineToRelative(2f); lineTo(11f, 20f); close()
        }
    }

    val CloudOff: ImageVector by lazy {
        buildIcon("CloudOff") {
            moveTo(19.35f, 10.04f); curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f); curveToRelative(-1.48f, 0f, -2.85f, 0.43f, -4.01f, 1.17f); lineToRelative(1.46f, 1.46f); curveTo(10.21f, 6.23f, 11.08f, 6f, 12f, 6f); curveToRelative(3.04f, 0f, 5.5f, 2.46f, 5.5f, 5.5f); verticalLineToRelative(0.5f); horizontalLineTo(19f); curveToRelative(1.66f, 0f, 3f, 1.34f, 3f, 3f); curveToRelative(0f, 1.13f, -0.64f, 2.11f, -1.56f, 2.62f); lineToRelative(1.45f, 1.45f); curveTo(23.16f, 18.16f, 24f, 16.68f, 24f, 15f); curveToRelative(0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f); close()
            moveTo(3f, 5.27f); lineToRelative(2.75f, 2.74f); curveTo(2.56f, 8.15f, 0f, 10.77f, 0f, 14f); curveToRelative(0f, 3.31f, 2.69f, 6f, 6f, 6f); horizontalLineToRelative(11.73f); lineToRelative(2f, 2f); lineTo(21f, 20.73f); lineTo(4.27f, 4f); lineTo(3f, 5.27f); close()
        }
    }

    val ErrorOutline: ImageVector by lazy {
        buildIcon("ErrorOutline") {
            moveTo(11f, 15f); horizontalLineToRelative(2f); verticalLineToRelative(2f); horizontalLineToRelative(-2f); close()
            moveTo(11f, 7f); horizontalLineToRelative(2f); verticalLineToRelative(6f); horizontalLineToRelative(-2f); close()
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f); curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); reflectiveCurveTo(17.52f, 2f, 11.99f, 2f); close()
            moveTo(12f, 20f); curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f); reflectiveCurveToRelative(3.58f, -8f, 8f, -8f); reflectiveCurveToRelative(8f, 3.58f, 8f, 8f); reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f); close()
        }
    }

    val NotificationsActive: ImageVector by lazy {
        buildIcon("NotificationsActive") {
            moveTo(7.58f, 4.08f); lineTo(6.15f, 2.65f); curveTo(3.75f, 4.48f, 2.17f, 7.3f, 2.03f, 10.5f); horizontalLineToRelative(2f); curveToRelative(0.15f, -2.65f, 1.51f, -4.97f, 3.55f, -6.42f); close()
            moveTo(19.97f, 10.5f); horizontalLineToRelative(2f); curveToRelative(-0.15f, -3.2f, -1.73f, -6.02f, -4.12f, -7.85f); lineToRelative(-1.42f, 1.43f); curveToRelative(2.02f, 1.45f, 3.39f, 3.77f, 3.54f, 6.42f); close()
            moveTo(18f, 11f); curveToRelative(0f, -3.07f, -1.64f, -5.64f, -4.5f, -6.32f); verticalLineTo(4f); curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f); reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f); verticalLineToRelative(0.68f); curveTo(7.63f, 5.36f, 6f, 7.92f, 6f, 11f); verticalLineToRelative(5f); lineToRelative(-2f, 2f); verticalLineToRelative(1f); horizontalLineToRelative(16f); verticalLineToRelative(-1f); lineToRelative(-2f, -2f); verticalLineToRelative(-5f); close()
            moveTo(12f, 22f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); horizontalLineToRelative(-4f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); close()
        }
    }

    val WarningAmber: ImageVector by lazy {
        buildIcon("WarningAmber") {
            moveTo(12f, 5.99f); lineTo(19.53f, 19f); horizontalLineTo(4.47f); lineTo(12f, 5.99f)
            moveTo(12f, 2f); lineTo(1f, 21f); horizontalLineToRelative(22f); lineTo(12f, 2f); close()
            moveTo(13f, 16f); horizontalLineToRelative(-2f); verticalLineToRelative(2f); horizontalLineToRelative(2f); verticalLineToRelative(-2f); close()
            moveTo(13f, 10f); horizontalLineToRelative(-2f); verticalLineToRelative(4f); horizontalLineToRelative(2f); verticalLineToRelative(-4f); close()
        }
    }

    val FactCheck: ImageVector by lazy {
        buildIcon("FactCheck") {
            moveTo(20f, 3f); horizontalLineTo(4f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(16f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(10f, 17f); horizontalLineTo(5f); verticalLineToRelative(-2f); horizontalLineToRelative(5f); verticalLineToRelative(2f); close()
            moveTo(10f, 13f); horizontalLineTo(5f); verticalLineToRelative(-2f); horizontalLineToRelative(5f); verticalLineToRelative(2f); close()
            moveTo(10f, 9f); horizontalLineTo(5f); verticalLineTo(7f); horizontalLineToRelative(5f); verticalLineToRelative(2f); close()
            moveTo(14.82f, 15f); lineTo(12f, 12.16f); lineToRelative(1.41f, -1.41f); lineToRelative(1.41f, 1.42f); lineTo(17.99f, 9f); lineToRelative(1.42f, 1.42f); lineTo(14.82f, 15f); close()
        }
    }

    val Schedule: ImageVector by lazy {
        buildIcon("Schedule") {
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f); curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); reflectiveCurveTo(17.52f, 2f, 11.99f, 2f); close()
            moveTo(12f, 20f); curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f); reflectiveCurveToRelative(3.58f, -8f, 8f, -8f); reflectiveCurveToRelative(8f, 3.58f, 8f, 8f); reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f); close()
            moveTo(12.5f, 7f); horizontalLineTo(11f); verticalLineToRelative(6f); lineToRelative(5.25f, 3.15f); lineToRelative(0.75f, -1.23f); lineToRelative(-4.5f, -2.67f); close()
        }
    }

    val DeleteSweep: ImageVector by lazy {
        buildIcon("DeleteSweep") {
            moveTo(15f, 16f); horizontalLineToRelative(4f); verticalLineToRelative(2f); horizontalLineToRelative(-4f); close()
            moveTo(15f, 8f); horizontalLineToRelative(7f); verticalLineToRelative(2f); horizontalLineToRelative(-7f); close()
            moveTo(15f, 12f); horizontalLineToRelative(6f); verticalLineToRelative(2f); horizontalLineToRelative(-6f); close()
            moveTo(3f, 18f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(6f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(8f); horizontalLineTo(3f); verticalLineToRelative(10f); close()
            moveTo(14f, 5f); horizontalLineToRelative(-3f); lineToRelative(-1f, -1f); horizontalLineTo(6f); lineTo(5f, 5f); horizontalLineTo(2f); verticalLineToRelative(2f); horizontalLineToRelative(12f); close()
        }
    }

    val History: ImageVector by lazy {
        buildIcon("History") {
            moveTo(13f, 3f); curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f); horizontalLineTo(1f); lineToRelative(3.89f, 3.89f); lineToRelative(0.07f, 0.14f); lineTo(9f, 12f); horizontalLineTo(6f); curveToRelative(0f, -3.87f, 3.13f, -7f, 7f, -7f); reflectiveCurveToRelative(7f, 3.13f, 7f, 7f); reflectiveCurveToRelative(-3.13f, 7f, -7f, 7f); curveToRelative(-1.93f, 0f, -3.68f, -0.79f, -4.94f, -2.06f); lineToRelative(-1.42f, 1.42f); curveTo(8.27f, 19.99f, 10.51f, 21f, 13f, 21f); curveToRelative(4.97f, 0f, 9f, -4.03f, 9f, -9f); reflectiveCurveToRelative(-4.03f, -9f, -9f, -9f); close()
            moveTo(12f, 8f); verticalLineToRelative(5f); lineToRelative(4.28f, 2.54f); lineToRelative(0.72f, -1.21f); lineToRelative(-3.5f, -2.08f); verticalLineTo(8f); horizontalLineTo(12f); close()
        }
    }

    val Logout: ImageVector by lazy {
        buildIcon("Logout") {
            moveTo(17f, 7f); lineToRelative(-1.41f, 1.41f); lineTo(18.17f, 11f); horizontalLineTo(8f); verticalLineToRelative(2f); horizontalLineToRelative(10.17f); lineToRelative(-2.58f, 2.58f); lineTo(17f, 17f); lineToRelative(5f, -5f); close()
            moveTo(4f, 5f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineTo(4f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(8f); verticalLineToRelative(-2f); horizontalLineTo(4f); verticalLineTo(5f); close()
        }
    }

    val Save: ImageVector by lazy {
        buildIcon("Save") {
            moveTo(17f, 3f); horizontalLineTo(5f); curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(7f); lineToRelative(-4f, -4f); close()
            moveTo(12f, 19f); curveToRelative(-1.66f, 0f, -3f, -1.34f, -3f, -3f); reflectiveCurveToRelative(1.34f, -3f, 3f, -3f); reflectiveCurveToRelative(3f, 1.34f, 3f, 3f); reflectiveCurveToRelative(-1.34f, 3f, -3f, 3f); close()
            moveTo(15f, 9f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineToRelative(10f); verticalLineToRelative(4f); close()
        }
    }

    val SmartToy: ImageVector by lazy {
        buildIcon("SmartToy") {
            moveTo(20f, 9f); verticalLineTo(7f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); horizontalLineToRelative(-3f); curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f); reflectiveCurveTo(9f, 3.34f, 9f, 5f); horizontalLineTo(6f); curveTo(4.9f, 5f, 4f, 5.9f, 4f, 7f); verticalLineToRelative(2f); curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f); reflectiveCurveToRelative(1.34f, 3f, 3f, 3f); verticalLineToRelative(4f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineToRelative(-4f); curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f); reflectiveCurveToRelative(-1.34f, -3f, -3f, -3f); close()
            moveTo(7.5f, 11.5f); curveTo(7.5f, 10.67f, 8.17f, 10f, 9f, 10f); reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f); reflectiveCurveTo(9.83f, 13f, 9f, 13f); reflectiveCurveToRelative(-1.5f, -0.67f, -1.5f, -1.5f); close()
            moveTo(16f, 17f); horizontalLineTo(8f); verticalLineToRelative(-2f); horizontalLineToRelative(8f); verticalLineToRelative(2f); close()
            moveTo(15f, 13f); curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f); reflectiveCurveTo(14.17f, 10f, 15f, 10f); reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f); reflectiveCurveTo(15.83f, 13f, 15f, 13f); close()
        }
    }

    val Timer: ImageVector by lazy {
        buildIcon("Timer") {
            moveTo(9f, 1f); horizontalLineToRelative(6f); verticalLineToRelative(2f); horizontalLineTo(9f); close()
            moveTo(19.03f, 7.39f); lineToRelative(1.42f, -1.42f); curveToRelative(-0.43f, -0.51f, -0.9f, -0.99f, -1.41f, -1.41f); lineToRelative(-1.42f, 1.42f); curveTo(16.07f, 4.74f, 14.12f, 4f, 12f, 4f); curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f); reflectiveCurveToRelative(4.02f, 9f, 9f, 9f); reflectiveCurveToRelative(9f, -4.03f, 9f, -9f); curveToRelative(0f, -2.12f, -0.74f, -4.07f, -1.97f, -5.61f); close()
            moveTo(13f, 14f); horizontalLineToRelative(-2f); verticalLineTo(8f); horizontalLineToRelative(2f); verticalLineToRelative(6f); close()
        }
    }

    val Visibility: ImageVector by lazy {
        buildIcon("Visibility") {
            moveTo(12f, 4.5f); curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f); curveToRelative(1.73f, 4.39f, 6f, 7.5f, 11f, 7.5f); reflectiveCurveToRelative(9.27f, -3.11f, 11f, -7.5f); curveToRelative(-1.73f, -4.39f, -6f, -7.5f, -11f, -7.5f); close()
            moveTo(12f, 17f); curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f); reflectiveCurveToRelative(2.24f, -5f, 5f, -5f); reflectiveCurveToRelative(5f, 2.24f, 5f, 5f); reflectiveCurveToRelative(-2.24f, 5f, -5f, 5f); close()
            moveTo(12f, 9f); curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f); reflectiveCurveToRelative(1.34f, 3f, 3f, 3f); reflectiveCurveToRelative(3f, -1.34f, 3f, -3f); reflectiveCurveToRelative(-1.34f, -3f, -3f, -3f); close()
        }
    }

    val VisibilityOff: ImageVector by lazy {
        buildIcon("VisibilityOff") {
            moveTo(12f, 7f); curveToRelative(2.76f, 0f, 5f, 2.24f, 5f, 5f); curveToRelative(0f, 0.65f, -0.13f, 1.26f, -0.36f, 1.83f); lineToRelative(2.92f, 2.92f); curveToRelative(1.51f, -1.26f, 2.7f, -2.89f, 3.43f, -4.75f); curveToRelative(-1.73f, -4.39f, -6f, -7.5f, -11f, -7.5f); curveToRelative(-1.4f, 0f, -2.74f, 0.25f, -3.98f, 0.7f); lineToRelative(2.16f, 2.16f); curveTo(10.74f, 7.13f, 11.35f, 7f, 12f, 7f); close()
            moveTo(2f, 4.27f); lineToRelative(2.28f, 2.28f); lineToRelative(0.46f, 0.46f); curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1f, 12f); curveToRelative(1.73f, 4.39f, 6f, 7.5f, 11f, 7.5f); curveToRelative(1.55f, 0f, 3.03f, -0.3f, 4.38f, -0.84f); lineToRelative(0.42f, 0.42f); lineTo(19.73f, 22f); lineTo(21f, 20.73f); lineTo(3.27f, 3f); lineTo(2f, 4.27f); close()
            moveTo(7.53f, 9.8f); lineToRelative(1.55f, 1.55f); curveToRelative(-0.05f, 0.21f, -0.08f, 0.43f, -0.08f, 0.65f); curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f); curveToRelative(0.22f, 0f, 0.44f, -0.03f, 0.65f, -0.08f); lineToRelative(1.55f, 1.55f); curveToRelative(-0.67f, 0.33f, -1.41f, 0.53f, -2.2f, 0.53f); curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f); curveToRelative(0f, -0.79f, 0.2f, -1.53f, 0.53f, -2.2f); close()
        }
    }

    val VerifiedUser: ImageVector by lazy {
        buildIcon("VerifiedUser") {
            moveTo(12f, 1f); lineTo(3f, 5f); verticalLineToRelative(6f); curveToRelative(0f, 5.55f, 3.84f, 10.74f, 9f, 12f); curveToRelative(5.16f, -1.26f, 9f, -6.45f, 9f, -12f); verticalLineTo(5f); lineToRelative(-9f, -4f); close()
            moveTo(10f, 17f); lineToRelative(-4f, -4f); lineToRelative(1.41f, -1.41f); lineTo(10f, 14.17f); lineToRelative(6.59f, -6.59f); lineTo(18f, 9f); lineToRelative(-8f, 8f); close()
        }
    }
}

package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Stylized normalized (0..1) silhouette polygon of India for consistent rendering across
 * Mode Selection, Lobby preview, Minimap, and the playable 40-player India Battle Royale arena.
 */
object IndiaMapGeometry {
    val outlineNorm: List<Pair<Float, Float>> = listOf(
        0.31f to 0.05f, // Ladakh / North tip
        0.39f to 0.07f,
        0.44f to 0.14f,
        0.42f to 0.21f, // Himachal / Uttarakhand
        0.50f to 0.28f,
        0.62f to 0.34f, // Bihar / Sikkim border
        0.66f to 0.28f, // Sikkim
        0.70f to 0.33f,
        0.77f to 0.29f, // Assam corridor
        0.88f to 0.23f, // Arunachal East
        0.92f to 0.31f,
        0.87f to 0.42f, // Nagaland / Manipur
        0.84f to 0.54f, // Mizoram
        0.78f to 0.54f, // Tripura
        0.73f to 0.44f, // Meghalaya
        0.67f to 0.44f, // West Bengal
        0.66f to 0.52f, // Sundarbans
        0.60f to 0.59f, // Odisha coast
        0.53f to 0.68f, // Andhra coast
        0.47f to 0.77f,
        0.44f to 0.87f, // Tamil Nadu coast
        0.38f to 0.94f, // Kanyakumari
        0.32f to 0.89f, // Kerala coast
        0.27f to 0.78f, // Karnataka coast
        0.23f to 0.69f, // Goa
        0.20f to 0.58f, // Maharashtra coast
        0.16f to 0.55f, // Gujarat south
        0.10f to 0.50f, // Saurashtra
        0.11f to 0.43f, // Kutch
        0.18f to 0.42f,
        0.19f to 0.35f, // Rajasthan West
        0.24f to 0.26f, // Punjab
        0.26f to 0.16f, // J&K West
        0.28f to 0.09f
    )

    fun buildIndiaPath(originX: Float, originY: Float, mapWidth: Float, mapHeight: Float): Path {
        return Path().apply {
            outlineNorm.forEachIndexed { idx, (nx, ny) ->
                val px = originX + nx * mapWidth
                val py = originY + ny * mapHeight
                if (idx == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
    }

    fun DrawScope.drawIndiaLandmass(
        originX: Float,
        originY: Float,
        mapWidth: Float,
        mapHeight: Float,
        oceanColor: Color = Color(0xFF0A2438),
        landColor: Color = Color(0xFF2B4D35),
        borderColor: Color = Color(0xFF86EFAC)
    ) {
        drawRect(
            color = oceanColor,
            topLeft = Offset(originX, originY),
            size = androidx.compose.ui.geometry.Size(mapWidth, mapHeight)
        )
        val path = buildIndiaPath(originX, originY, mapWidth, mapHeight)
        drawPath(path = path, color = landColor)
        drawPath(
            path = path,
            color = borderColor.copy(alpha = 0.72f),
            style = Stroke(width = (mapWidth * 0.0045f).coerceIn(1.5f, 5f))
        )
    }
}

package dev.portfolio.tensorpass.presentation.agents

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.portfolio.tensorpass.R

internal val agentBackground = Color(0xFF0F1015)
internal val agentCard = Color(0xFF191A21)
internal val agentMuted = Color(0xFFA8A9B5)
internal val agentAccent = Color(0xFF29C7F5)

@Composable
internal fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(27.dp)) {
            val unit = size.width / 11
            for (row in 0..2) for (col in 0..2) {
                if (row + col == 2) continue
                drawRoundRect(Color.White, Offset(col * 4 * unit, row * 4 * unit),
                    Size(3 * unit, 3 * unit), CornerRadius(0.85f * unit))
            }
            drawLine(agentAccent, Offset(unit * 1.5f, unit * 9.5f), Offset(unit * 9.5f, unit * 1.5f),
                1.8f * unit, StrokeCap.Round)
            for (i in 0..2) drawRoundRect(agentAccent, Offset(i * 4 * unit, (2 - i) * 4 * unit),
                Size(3 * unit, 3 * unit), CornerRadius(0.85f * unit))
        }
        Text(stringResource(R.string.agents_brand), fontSize = 20.sp, letterSpacing = (-0.7).sp,
            fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

// Small original pixel illustrations. Keep the same motif from template to list to chat.
internal enum class AgentArt(val background: Color, val rows: List<String>) {
    Mushroom(Color(0xFFFADDE2), listOf(
        "......####......",
        "....##RRRR##....",
        "...#RRRWWRRR#...",
        "..#WWRRWWRRRR#..",
        ".#WWWRRRRRRWWR#.",
        ".#WWRRRRRRRWWR#.",
        "#RRRRRWWRRRRRRR#",
        "#DRRRWWWWRRRRRD#",
        ".#DDRRRRRRRRDD#.",
        "..###WWWWWW###..",
        "...#W#WWWW#W#...",
        "..#WWWW##WWWW#..",
        "...#YWWWWWWY#...",
        "....#YYYYYY#....",
        "....#Y####Y#....",
        ".....#....#....."
    )),
    Contract(Color(0xFFE2DCFF), listOf(
        "...########.....",
        "..#WWWWWWW##....",
        "..#WWWWWWW#P#...",
        "..#WWWWWWW####..",
        "..#WPPPPWWWWW#..",
        "..#WWWWWWWWWW#..",
        "..#WPPPPPPPPW#..",
        "..#WWWWWWWWWW#..",
        "..#WPPPPWWW##W#.",
        "..#WWWWWW##GG##.",
        "..#WPPPW#GYYYG#.",
        "..#WWWWW#GYWYG#.",
        "..#YYYYYW#GGG#..",
        "...#######RRR#..",
        ".........#R#R#..",
        ".........##.##.."
    )),
    Language(Color(0xFFC1EAF8), listOf(
        "................",
        "..###########...",
        ".#WWWWWWWWWWW#..",
        "#WWWWWWWWWWWWW#.",
        "#WWPPWWWWPPWWW#.",
        "#WWPPPWWWPPWWW#.",
        "#WWWPPPWPPPWWW#.",
        "#WWWWPPPPWWWWW#.",
        "#WWWPPWPPPWWWW#.",
        "#WWPPPWWPPPWWW#.",
        "#WWPPWWWWPPWWW#.",
        "#WWWWWWWWWWWWW#.",
        ".#BBBBBBBBBBB#..",
        "..###BB######...",
        "....#B#.........",
        "....##.........."
    ))
}

internal enum class AgentTemplate(val text: Int, val art: AgentArt) {
    Dinners(R.string.agents_dinners, AgentArt.Mushroom),
    Contracts(R.string.agents_contracts, AgentArt.Contract),
    Hebrew(R.string.agents_hebrew, AgentArt.Language)
}

@Composable
internal fun artFor(description: String): AgentArt {
    for (template in AgentTemplate.entries) {
        if (description == stringResource(template.text)) return template.art
    }
    return AgentArt.Mushroom
}

@Composable
internal fun AgentAvatar(art: AgentArt, diameter: Dp) {
    Canvas(Modifier.size(diameter).background(art.background, RoundedCornerShape(24)).padding(diameter * 0.14f)) {
        val step = size.width / 16
        art.rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, pixel ->
                val color = when (pixel) {
                    '#' -> Color(0xFF242631)
                    'W' -> Color(0xFFFFFAE8)
                    'Y' -> Color(0xFFFFDF9C)
                    'R' -> Color(0xFFFD6666)
                    'D' -> Color(0xFFBD3D4B)
                    'P' -> Color(0xFF7462C4)
                    'G' -> Color(0xFFE49A2D)
                    'B' -> Color(0xFF77BDDB)
                    else -> Color.Transparent
                }
                if (color != Color.Transparent) {
                    drawRect(color, Offset(x * step, y * step), Size(step + 0.5f, step + 0.5f))
                }
            }
        }
    }
}

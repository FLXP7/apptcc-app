package com.example.apptcc.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.LudikoGreenDeep
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoGreenSurface
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoLilacDeep
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.LudikoLilacSoft
import com.example.apptcc.ui.theme.LudikoLilacSurface
import com.example.apptcc.ui.theme.LudikoOrange
import com.example.apptcc.ui.theme.LudikoOrangeDeep
import com.example.apptcc.ui.theme.LudikoOrangeSoft
import com.example.apptcc.ui.theme.LudikoOrangeSurface
import com.example.apptcc.ui.theme.LudikoPeach
import com.example.apptcc.ui.theme.LudikoSage
import com.example.apptcc.ui.theme.LudikoTeal
import com.example.apptcc.ui.theme.LudikoTealDeep
import com.example.apptcc.ui.theme.LudikoTealSoft
import com.example.apptcc.ui.theme.LudikoTealSurface
import kotlin.math.cos
import kotlin.math.sin

internal data class GameWorldPalette(val tint: Color, val surface: Color, val depth: Color, val ink: Color)

internal fun gameWorldPalette(title: String): GameWorldPalette = when {
    title.contains("portug", true) || title.contains("letra", true) ->
        GameWorldPalette(LudikoLilacSoft, LudikoLilacSurface, LudikoLilac, LudikoLilacDeep)
    title.contains("matem", true) || title.contains("número", true) ->
        GameWorldPalette(LudikoTealSoft, LudikoTealSurface, LudikoTeal, LudikoTealDeep)
    title.contains("conto", true) || title.contains("história", true) ->
        GameWorldPalette(LudikoOrangeSoft, LudikoOrangeSurface, LudikoPeach, LudikoOrangeDeep)
    title.contains("gerais", true) || title.contains("mundo", true) ->
        GameWorldPalette(LudikoGreenSoft, LudikoGreenSurface, LudikoSage, LudikoGreenDeep)
    else -> GameWorldPalette(LudikoLilacSoft, LudikoLilacSurface, LudikoLilac, LudikoLilacDeep)
}

@Composable
internal fun GamesWelcomeDecoration(modifier: Modifier) {
    Canvas(modifier) {
        drawCircle(Color.White.copy(alpha = .25f), size.width * .34f, Offset(size.width * .94f, size.height * .68f))
        sparkle(Offset(size.width * .8f, size.height * .12f), 7.dp.toPx(), LudikoLilacPrimary)
        sparkle(Offset(size.width * .92f, size.height * .35f), 5.dp.toPx(), LudikoOrange)
        drawCircle(Color.White.copy(alpha = .6f), 3.dp.toPx(), Offset(size.width * .69f, size.height * .63f))
    }
}

@Composable
internal fun GameWorldIsland(palette: GameWorldPalette, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val island = Path().apply {
            moveTo(0f, h * .27f)
            cubicTo(w * .25f, h * .06f, w * .76f, h * .06f, w, h * .27f)
            lineTo(w, h * .97f)
            quadraticTo(w * .5f, h * 1.05f, 0f, h * .97f)
            close()
        }
        drawPath(island, palette.tint.copy(alpha = .63f))
        val trail = Path().apply {
            moveTo(-20f, h * .73f)
            cubicTo(w * .24f, h * .64f, w * .74f, h * .98f, w + 20f, h * .69f)
        }
        drawPath(trail, Color.White.copy(alpha = .55f), style = Stroke(3.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 8.dp.toPx()))))
        sparkle(Offset(w * .04f, h * .49f), 6.dp.toPx(), palette.depth)
        sparkle(Offset(w * .95f, h * .76f), 7.dp.toPx(), palette.depth)
    }
}

private enum class GameArt { Train, Fish, Fruit, Animals, Recycle, Balloons, Garden, Shapes, Letters, Numbers, Explore }

private fun gameArt(title: String) = when {
    title.contains("trem", true) -> GameArt.Train
    title.contains("pesc", true) -> GameArt.Fish
    title.contains("fruta", true) || title.contains("mercad", true) -> GameArt.Fruit
    title.contains("animais", true) -> GameArt.Animals
    title.contains("recic", true) -> GameArt.Recycle
    title.contains("balão", true) -> GameArt.Balloons
    title.contains("forma", true) || title.contains("geometr", true) -> GameArt.Shapes
    title.contains("jardim", true) -> GameArt.Garden
    title.contains("palavra", true) || title.contains("sinôn", true) || title.contains("sinal", true) -> GameArt.Letters
    title.contains("sequência", true) -> GameArt.Numbers
    else -> GameArt.Explore
}

internal fun gameAdventureCaption(title: String) = when (gameArt(title)) {
    GameArt.Train -> "Uma viagem pelas sílabas"
    GameArt.Fish -> "Pesque letras e descobertas"
    GameArt.Fruit -> "Aprenda com pequenas escolhas"
    GameArt.Animals -> "Explore o mundo dos animais"
    GameArt.Recycle -> "Cuide do nosso planeta"
    GameArt.Balloons -> "Números que viram diversão"
    GameArt.Garden -> "Cultive novas descobertas"
    GameArt.Shapes -> "Descubra formas e caminhos"
    GameArt.Letters -> "Brinque com letras e palavras"
    GameArt.Numbers -> "Descubra o próximo número"
    GameArt.Explore -> "Uma descoberta por vez"
}

@Composable
internal fun GameAdventureArtwork(card: ActivityCardUi, palette: GameWorldPalette, modifier: Modifier) {
    val kind = gameArt(card.title)
    val artSize = LocalDensity.current.fontScale
    Box(modifier.background(palette.surface).clearAndSetSemantics {}) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            drawCircle(Color(0xFFFFE7A0), h * .13f, Offset(w * .86f, h * .24f))
            cloud(Offset(w * .64f, h * .2f), h * .1f)
            cloud(Offset(w * .22f, h * .4f), h * .065f)
            val hills = Path().apply {
                moveTo(0f, h * .76f)
                cubicTo(w * .24f, h * .49f, w * .64f, h * .93f, w, h * .58f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(hills, palette.tint)
            if (kind == GameArt.Fish) {
                val sea = Path().apply {
                    moveTo(0f, h * .6f)
                    cubicTo(w * .3f, h * .46f, w * .7f, h * .69f, w, h * .56f)
                    lineTo(w, h); lineTo(0f, h); close()
                }
                drawPath(sea, Color(0xFF85C9DC))
                listOf(.12f, .78f, .9f).forEach { n ->
                    drawCircle(Color.White.copy(alpha = .5f), 4.dp.toPx(), Offset(w * n, h * .84f), style = Stroke(1.dp.toPx()))
                }
            } else if (kind in listOf(GameArt.Train, GameArt.Animals, GameArt.Fruit)) {
                tree(Offset(w * .1f, h * .89f), h * .34f, palette.depth)
                tree(Offset(w * .92f, h * .88f), h * .26f, palette.depth)
            }
            if (kind == GameArt.Garden) {
                flower(Offset(w * .2f, h * .82f), h * .28f)
                flower(Offset(w * .78f, h * .83f), h * .36f)
                flower(Offset(w * .6f, h * .92f), h * .2f)
            }
            if (kind == GameArt.Balloons) {
                balloon(Offset(w * .28f, h * .51f), h * .17f, Color(0xFFF0A2B5), -.07f)
                balloon(Offset(w * .55f, h * .43f), h * .2f, Color(0xFFA9D8E6), .04f)
                balloon(Offset(w * .78f, h * .58f), h * .15f, Color(0xFFEAC876), .08f)
            }
            if (kind == GameArt.Shapes) {
                drawRoundRect(Color(0xFFF1BD66), Offset(w * .18f, h * .48f), Size(h * .31f, h * .31f), CornerRadius(9.dp.toPx()))
                drawCircle(Color(0xFF8EBFE0), h * .17f, Offset(w * .53f, h * .61f))
                val triangle = Path().apply {
                    moveTo(w * .77f, h * .39f); lineTo(w * .65f, h * .8f); lineTo(w * .9f, h * .8f); close()
                }
                drawPath(triangle, Color(0xFFADCC88))
            }
            sparkle(Offset(w * .88f, h * .48f), 5.dp.toPx(), palette.depth)
        }
        when (kind) {
            GameArt.Train -> ArtAsset("port1/img/trem.png",
                Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).width(205.dp).height(103.dp))
            GameArt.Fish -> {
                ArtAsset("port2/img/peixeAzul.png", Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).width(128.dp).height(78.dp))
                SymbolTile("A", palette.ink, Modifier.align(Alignment.CenterEnd).padding(end = 45.dp, top = 5.dp))
            }
            GameArt.Fruit -> ArtAsset("mat1/img/cestaFrutas.png",
                Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).width(138.dp).height(110.dp))
            GameArt.Animals -> {
                ArtAsset("g3/img/leao.png", Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = 8.dp).width(103.dp).height(104.dp))
                ArtAsset("g3/img/elefante.png", Modifier.align(Alignment.BottomEnd).padding(end = 30.dp, bottom = 10.dp).width(121.dp).height(96.dp))
            }
            GameArt.Recycle -> {
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    listOf(Color(0xFF7EB4DA), Color(0xFFC28BB3), Color(0xFFE5C25F)).forEach { color ->
                        Surface(shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 16.dp, bottomEnd = 16.dp), color = color) {
                            Icon(Icons.Rounded.Recycling, null, Modifier.padding(horizontal = 12.dp, vertical = 15.dp).size(29.dp), tint = Color.White)
                        }
                    }
                }
            }
            GameArt.Numbers, GameArt.Letters -> Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                (if (kind == GameArt.Numbers) listOf("1", "2", "?") else listOf("A", "B", "C")).forEachIndexed { index, text ->
                    SymbolTile(text, listOf(Color(0xFFAA687F), Color(0xFF47829B), Color(0xFF8B7541))[index],
                        Modifier.offset(y = if (index == 1) (-8).dp else 0.dp))
                }
            }
            GameArt.Garden -> SymbolTile("3", palette.ink, Modifier.align(Alignment.Center).padding(top = 30.dp))
            GameArt.Explore -> Text(gameArtEmoji(card), Modifier.align(Alignment.Center).padding(top = 24.dp),
                fontSize = (63 / artSize).sp)
            else -> Unit
        }
    }
}

@Composable
private fun ArtAsset(path: String, modifier: Modifier) {
    AsyncImage(model = "file:///android_asset/jogos/1ano/$path", contentDescription = null,
        modifier = modifier, contentScale = ContentScale.Fit)
}

@Composable
private fun SymbolTile(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = .96f), shadowElevation = 2.dp) {
        Box(Modifier.size(49.dp), contentAlignment = Alignment.Center) {
            Text(text, color = color, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold,
                fontSize = (33 / LocalDensity.current.fontScale).sp)
        }
    }
}

private fun gameArtEmoji(card: ActivityCardUi) = when {
    card.emoji != "🎮" -> card.emoji
    card.title.contains("clima", true) -> "🌦️"
    card.title.contains("profiss", true) -> "🛠️"
    card.title.contains("tempo", true) || card.title.contains("cápsula", true) -> "⏳"
    card.title.contains("tesouro", true) -> "🗺️"
    card.title.contains("fraç", true) || card.title.contains("moeda", true) -> "🪙"
    card.title.contains("divisor", true) || card.title.contains("laborat", true) -> "🔬"
    card.title.contains("equaç", true) || card.title.contains("sintát", true) -> "⚙️"
    card.title.contains("pitág", true) || card.title.contains("radar", true) -> "📡"
    card.title.contains("decimal", true) -> "🚀"
    card.title.contains("memória", true) -> "🧠"
    card.title.contains("pares", true) -> "🔗"
    card.title.contains("quiz", true) -> "🌍"
    card.title.contains("operaç", true) -> "➕"
    card.title.contains("ordem", true) -> "🔢"
    card.title.contains("partes", true) -> "⭐"
    card.title.contains("caça-palavras", true) -> "🔎"
    card.title.contains("frase", true) -> "📝"
    card.title.contains("balões", true) -> "🎈"
    card.title.contains("letras", true) -> "🔤"
    card.title.contains("diálogo", true) -> "💬"
    card.title.contains("cercas", true) || card.title.contains("malha", true) -> "📐"
    card.title.contains("migraç", true) -> "🏛️"
    card.title.contains("bússola", true) -> "🧭"
    card.title.contains("rasgo", true) -> "✨"
    card.title.contains("fita", true) -> "📼"
    card.title.contains("bioquím", true) -> "🧬"
    card.title.contains("encruzilhada", true) -> "📜"
    card.title.contains("terraform", true) -> "🌎"
    else -> "🧭"
}

private fun DrawScope.sparkle(center: Offset, radius: Float, color: Color) {
    val shape = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + radius * .3f, center.y - radius * .3f, center.x + radius, center.y)
        quadraticTo(center.x + radius * .3f, center.y + radius * .3f, center.x, center.y + radius)
        quadraticTo(center.x - radius * .3f, center.y + radius * .3f, center.x - radius, center.y)
        quadraticTo(center.x - radius * .3f, center.y - radius * .3f, center.x, center.y - radius)
        close()
    }
    drawPath(shape, color)
}

private fun DrawScope.cloud(center: Offset, radius: Float) {
    val white = Color.White.copy(alpha = .85f)
    drawCircle(white, radius * .7f, center + Offset(-radius * .7f, 0f))
    drawCircle(white, radius, center + Offset(0f, -radius * .25f))
    drawCircle(white, radius * .7f, center + Offset(radius * .8f, 0f))
}

private fun DrawScope.tree(base: Offset, height: Float, foliage: Color) {
    drawRoundRect(Color(0xFFAB8974), base + Offset(-height * .045f, -height * .65f),
        Size(height * .09f, height * .65f), CornerRadius(height * .045f))
    drawCircle(foliage, height * .34f, base + Offset(0f, -height * .72f))
    drawCircle(foliage.copy(alpha = .65f), height * .28f, base + Offset(-height * .1f, -height * .8f))
}

private fun DrawScope.flower(base: Offset, height: Float) {
    val center = base + Offset(0f, -height * .76f)
    drawLine(Color(0xFF81A56C), base, center, height * .075f)
    drawOval(Color(0xFF9CBD80), base + Offset(0f, -height * .42f), Size(height * .25f, height * .12f))
    repeat(7) { index ->
        val angle = index * Math.PI * 2 / 7
        drawCircle(Color(0xFFFFD878), height * .13f,
            center + Offset(cos(angle).toFloat() * height * .16f, sin(angle).toFloat() * height * .16f))
    }
    drawCircle(Color(0xFFC59B59), height * .12f, center)
}

private fun DrawScope.balloon(center: Offset, radius: Float, color: Color, bend: Float) {
    drawOval(color, center - Offset(radius * .78f, radius), Size(radius * 1.56f, radius * 2))
    drawOval(Color.White.copy(alpha = .4f), center - Offset(radius * .42f, radius * .64f), Size(radius * .25f, radius * .65f))
    val thread = Path().apply {
        moveTo(center.x, center.y + radius)
        quadraticTo(center.x + size.width * bend, center.y + radius * 1.6f, center.x, size.height * .96f)
    }
    drawPath(thread, Color(0xFF9B8797), style = Stroke(1.dp.toPx()))
}

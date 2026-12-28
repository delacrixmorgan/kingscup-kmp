package com.delacrixmorgan.kingscup.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delacrixmorgan.kingscup.ui.motion.isMotionReduced
import io.github.alexzhirkevich.compottie.Compottie
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kingscup.composeapp.generated.resources.Res

/** The emoji that people choose from for a card, in this order. All of them have an animation. */
val animatedEmoji: List<String> get() = lottieFiles.keys.filterNot { it in notForCards }

private val lottieFiles = mapOf(
    "\uD83C\uDF1F" to "glowing_star", // 🌟
    "\uD83C\uDF7B" to "clinking_beer_mugs", // 🍻
    "\uD83C\uDF0A" to "ocean", // 🌊
    "\uD83E\uDD21" to "clown", // 🤡
    "\uD83E\uDD14" to "thinking_face", // 🤔
    "\uD83D\uDE31" to "screaming", // 😱
    "\uD83E\uDD23" to "rofl", // 🤣
    "\uD83E\uDD2C" to "cursing", // 🤬
    "\uD83E\uDD74" to "woozy", // 🥴
    "\uD83D\uDE08" to "imp_smile", // 😈
    "\uD83E\uDD13" to "nerd_face", // 🤓
    "\uD83D\uDE44" to "rolling_eyes", // 🙄
    "\uD83E\uDD20" to "cowboy", // 🤠
    "\uD83D\uDC83" to "dancer_woman", // 💃
    "\uD83E\uDEF6" to "heart_hands", // 🫶
    "\uD83E\uDD1D" to "handshake", // 🤝
    "\uD83D\uDC4A" to "fist", // 👊
    "\uD83D\uDC4D" to "thumbs_up", // 👍
    "\u261D\uD83C\uDFFB" to "point_up", // ☝🏻
    "\u270B\uD83C\uDFFB" to "raised_hand", // ✋🏻
    "\uD83E\uDEF3" to "palm_down", // 🫳
    "\uD83E\uDEF5" to "pointing", // 🫵
    "\uD83E\uDD33" to "selfie", // 🤳
    "\uD83D\uDCF7" to "camera", // 📷
    "\u23F0" to "clock", // ⏰
    "\uD83D\uDD2E" to "crystal_ball", // 🔮
    "\u2753" to "question", // ❓
    "\uD83D\uDC0D" to "snake", // 🐍
    "\uD83E\uDD96" to "t_rex", // 🦖
    "\u2623\uFE0F" to "biohazard", // ☣️
    "\uD83E\uDEE3" to "peeking_eye", // 🫣, ends a frame earlier than the original, which has nothing in its last one
)

/** Only for messages of the app itself. */
private val notForCards = setOf("\uD83E\uDEE3") // 🫣

/** To rest on a complete picture. The others are complete a little past the middle, where some of them have only just appeared. */
private val completeAtTheStart = setOf("ocean", "palm_down", "biohazard")

internal val String.hasAnimation: Boolean get() = this in lottieFiles

/** A complete picture from the animation. Only for an emoji that [hasAnimation]. */
@Composable
internal fun rememberStillPainter(emoji: String): Painter {
    val lottieFile = lottieFiles.getValue(emoji)
    val composition by rememberComposition(lottieFile)
    return rememberLottiePainter(composition, progress = { if (lottieFile in completeAtTheStart) 0F else 0.6F })
}

@Composable
private fun rememberComposition(lottieFile: String) = rememberLottieComposition {
    LottieCompositionSpec.JsonString(Res.readBytes("files/$lottieFile.json").decodeToString())
}

@Composable
fun AnimatedEmoji(emoji: String, size: Dp = 128.dp, iterations: Int = Compottie.IterateForever) {
    val lottieFile = lottieFiles[emoji]
    if (!lottieFile.isNullOrBlank()) {
        val painter = if (isMotionReduced()) {
            rememberStillPainter(emoji)
        } else {
            val composition by rememberComposition(lottieFile)
            rememberLottiePainter(composition, iterations = iterations)
        }
        Image(
            modifier = Modifier.size(size),
            painter = painter,
            contentDescription = null, // Decoration. The name of the rule is always beside it
        )
    } else {
        Text(
            modifier = Modifier.size(size).wrapContentHeight(align = Alignment.CenterVertically),
            text = emoji,
            fontSize = 76.sp * (size / 128.dp),
            textAlign = TextAlign.Center
        )
    }
}

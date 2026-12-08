package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.analytics.KavyaAnalytics
import com.example.data.model.Shayari
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class BaitBaziTurn(
    val isPlayer: Boolean,
    val poet: String,
    val lines: String,
    val language: String,
    val startLetter: Char,
    val endLetter: Char,
    val pointsAwarded: Int = 0
)

object BaitBaziManager {
    private const val PREFS_NAME = "kavya_bait_bazi_prefs"
    private const val KEY_HIGH_SCORE = "bait_bazi_high_score"
    private const val KEY_BEST_STREAK = "bait_bazi_best_streak"
    private const val KEY_DAILY_SEED_INDEX = "bait_bazi_daily_seed_index"

    private val curatedOpeners = listOf(
        Triple("दिल-ए-नादाँ तुझे हुआ क्या है,\nआख़िर इस दर्द की दवा क्या है।", "Mirza Ghalib", "hindi"),
        Triple("सितारों से आगे जहाँ और भी हैं,\nअभी इश्क़ के इम्तिहाँ और भी हैं।", "Allama Iqbal", "hindi"),
        Triple("हम को मालूम है जन्नत की हक़ीक़त लेकिन,\nदिल के ख़ुश रखने को ग़ालिब ये ख़याल अच्छा है।", "Mirza Ghalib", "hindi"),
        Triple("वक़्त करता है परवरिश बरसों,\nहादसा एक दम नहीं होता।", "Sahir Ludhianvi", "hindi")
    )

    fun getHighScore(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_HIGH_SCORE, 0)
    }

    fun getBestStreak(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_BEST_STREAK, 1)
    }

    fun recordScore(context: Context, score: Int, streak: Int): Pair<Int, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val bestScore = maxOf(prefs.getInt(KEY_HIGH_SCORE, 0), score)
        val bestStreak = maxOf(prefs.getInt(KEY_BEST_STREAK, 1), streak)
        prefs.edit()
            .putInt(KEY_HIGH_SCORE, bestScore)
            .putInt(KEY_BEST_STREAK, bestStreak)
            .apply()
        return bestScore to bestStreak
    }

    fun rotateDailyOpener(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hourSeed = ((System.currentTimeMillis() / 3_600_000L) % curatedOpeners.size).toInt()
        prefs.edit().putInt(KEY_DAILY_SEED_INDEX, hourSeed).apply()
    }

    fun getCurrentOpener(context: Context): Triple<String, String, String> {
        val idx = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_DAILY_SEED_INDEX, 0)
        return curatedOpeners[idx.coerceIn(0, curatedOpeners.lastIndex)]
    }

    fun extractFirstLetter(text: String): Char {
        return text.trim().firstOrNull { it.isLetter() } ?: 'क'
    }

    fun extractFinalBaseLetter(text: String): Char {
        val matrasAndSigns = setOf(
            'ा', 'ि', 'ी', 'ु', 'ू', 'े', 'ै', 'ो', 'ौ', '्', 'ं', 'ँ', 'ः', '़', 'ृ', 'ॉ', 'ॉ',
            'ା', 'ି', 'ୀ', 'ୁ', 'ୂ', 'େ', 'ୈ', 'ୋ', 'ୌ', '୍', 'ଂ', 'ଁ', 'ଃ'
        )
        val cleaned = text.trim()
        for (i in cleaned.length - 1 downTo 0) {
            val ch = cleaned[i]
            if (ch.isLetter() && ch !in matrasAndSigns) {
                return ch
            }
        }
        return 'र'
    }
}

@Composable
fun BaitBaziDialog(
    allShayaris: List<Shayari>,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(BaitBaziManager.getHighScore(context)) }
    var bestStreak by remember { mutableIntStateOf(BaitBaziManager.getBestStreak(context)) }
    var timeLeftSec by remember { mutableIntStateOf(45) }
    var isAiThinking by remember { mutableStateOf(false) }
    var isFetchingHint by remember { mutableStateOf(false) }
    var userInput by remember { mutableStateOf("") }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val opener = remember { BaitBaziManager.getCurrentOpener(context) }
    val initialEndChar = remember(opener) { BaitBaziManager.extractFinalBaseLetter(opener.first) }
    var requiredLetter by remember { mutableStateOf(initialEndChar) }

    val turns = remember {
        mutableStateListOf(
            BaitBaziTurn(
                isPlayer = false,
                poet = opener.second,
                lines = opener.first,
                language = opener.third,
                startLetter = BaitBaziManager.extractFirstLetter(opener.first),
                endLetter = initialEndChar
            )
        )
    }

    LaunchedEffect(Unit) {
        KavyaAnalytics.trackCommunityEngagement("bait_bazi", "match_started")
    }

    // Countdown timer per player turn
    LaunchedEffect(turns.size, isAiThinking) {
        if (!isAiThinking) {
            timeLeftSec = 45
            while (timeLeftSec > 0) {
                delay(1000L)
                timeLeftSec -= 1
            }
            if (timeLeftSec == 0) {
                streak = 0
                feedbackBanner = "Time's up! Streak reset to 1x — tap Ustaad Hint or recite next couplet."
            }
        }
    }

    val multiplier = when {
        streak >= 5 -> 3
        streak >= 3 -> 2
        else -> 1
    }

    fun resetMatch() {
        val nextOpener = BaitBaziManager.getCurrentOpener(context)
        val endC = BaitBaziManager.extractFinalBaseLetter(nextOpener.first)
        turns.clear()
        turns.add(
            BaitBaziTurn(
                isPlayer = false,
                poet = nextOpener.second,
                lines = nextOpener.first,
                language = nextOpener.third,
                startLetter = BaitBaziManager.extractFirstLetter(nextOpener.first),
                endLetter = endC
            )
        )
        requiredLetter = endC
        score = 0
        streak = 0
        timeLeftSec = 45
        userInput = ""
        feedbackBanner = null
    }

    fun requestAiOpponentTurn(targetChar: Char) {
        scope.launch {
            isAiThinking = true
            val usedLines = turns.map { it.lines.take(40) }
            val aiResult = GeminiClient.generateBaitBaziResponse(targetChar, "hindi", usedLines)
            val turn = aiResult.getOrNull()?.let { res ->
                val endC = BaitBaziManager.extractFinalBaseLetter(res.lines)
                BaitBaziTurn(
                    isPlayer = false,
                    poet = res.poet,
                    lines = res.lines,
                    language = res.language,
                    startLetter = BaitBaziManager.extractFirstLetter(res.lines),
                    endLetter = endC
                )
            } ?: run {
                val localMatch = allShayaris.firstOrNull { s ->
                    BaitBaziManager.extractFirstLetter(s.lines).equals(targetChar, ignoreCase = true)
                } ?: allShayaris.shuffled().firstOrNull()
                val text = localMatch?.lines ?: "रोशनी कम ही सही राह दिखाई देगी,\nतुम ज़रा देर मिरे साथ गुज़ारो तो सही।"
                val poet = localMatch?.author ?: "Ustaad AI"
                val lang = localMatch?.language ?: "hindi"
                BaitBaziTurn(
                    isPlayer = false,
                    poet = poet,
                    lines = text,
                    language = lang,
                    startLetter = BaitBaziManager.extractFirstLetter(text),
                    endLetter = BaitBaziManager.extractFinalBaseLetter(text)
                )
            }
            turns.add(0, turn)
            requiredLetter = turn.endLetter
            audioReciter.speak(turn.lines, turn.language)
            isAiThinking = false
        }
    }

    fun submitPlayerTurn() {
        val text = userInput.trim()
        if (text.isBlank() || isAiThinking) return

        val firstChar = BaitBaziManager.extractFirstLetter(text)
        val matchedLetter = firstChar.equals(requiredLetter, ignoreCase = true)
        val newStreak = if (matchedLetter) streak + 1 else 1
        val earned = (if (matchedLetter) 25 else 10) * when {
            newStreak >= 5 -> 3
            newStreak >= 3 -> 2
            else -> 1
        }
        val nextEndChar = BaitBaziManager.extractFinalBaseLetter(text)

        streak = newStreak
        score += earned
        val (newBestScore, newBestStreak) = BaitBaziManager.recordScore(context, score, streak)
        highScore = newBestScore
        bestStreak = newBestStreak

        turns.add(
            0,
            BaitBaziTurn(
                isPlayer = true,
                poet = "You",
                lines = text,
                language = "hindi",
                startLetter = firstChar,
                endLetter = nextEndChar,
                pointsAwarded = earned
            )
        )
        feedbackBanner = if (matchedLetter) {
            "Wah! +$earned pts (${newStreak}x Streak). AI responding on '$nextEndChar'..."
        } else {
            "Freestyle verse accepted (+$earned pts). Chain continues on '$nextEndChar'..."
        }
        userInput = ""
        requiredLetter = nextEndChar
        requestAiOpponentTurn(nextEndChar)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("bait_bazi_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = DeepMidnight,
            border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🏆", fontSize = 24.sp)
                        Column {
                            Text(
                                text = "Bait-Bazi Arena • बैत-बाज़ी",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                            Text(
                                text = "Timed Gemini AI Couplet Chain • High Score: $highScore (Best ${bestStreak}x)",
                                fontSize = 11.sp,
                                color = Color.LightGray
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = { resetMatch() }, modifier = Modifier.testTag("bait_bazi_reset")) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Match", tint = AntiqueGold)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("bait_bazi_close")) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scoreboard, Multiplier & Countdown Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A122B)),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(18.dp))
                                Text("$score pts", fontWeight = FontWeight.ExtraBold, color = AntiqueGold, fontSize = 15.sp)
                                Surface(shape = RoundedCornerShape(6.dp), color = VelvetRose.copy(alpha = 0.25f)) {
                                    Text(
                                        text = "${multiplier}x Multiplier • Streak $streak",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VelvetRose,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = AntiqueGold) {
                                Text(
                                    text = "Target: '$requiredLetter'",
                                    fontWeight = FontWeight.Bold,
                                    color = DeepMidnight,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Timer, contentDescription = "Turn Timer", tint = if (timeLeftSec <= 10) VelvetRose else AntiqueGold, modifier = Modifier.size(15.dp))
                            LinearProgressIndicator(
                                progress = { (timeLeftSec / 45f).coerceIn(0f, 1f) },
                                color = if (timeLeftSec <= 10) VelvetRose else AntiqueGold,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Text(
                                text = "${timeLeftSec}s",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (timeLeftSec <= 10) VelvetRose else Color.White
                            )
                        }
                    }
                }

                if (feedbackBanner != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = feedbackBanner!!,
                        fontSize = 11.sp,
                        color = AntiqueGold,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Chain turns
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isAiThinking) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AntiqueGold)
                                Text("Ustaad Gemini AI composing couplet for '$requiredLetter'...", fontSize = 12.sp, color = AntiqueGold)
                            }
                        }
                    }
                    items(turns) { turn ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (turn.isPlayer) VelvetRose.copy(alpha = 0.18f) else Color(0xFF171225)
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (turn.isPlayer) VelvetRose.copy(alpha = 0.6f) else AntiqueGold.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (turn.isPlayer) "You (+${turn.pointsAwarded} pts)" else "${turn.poet} • AI",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (turn.isPlayer) VelvetRose else AntiqueGold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "'${turn.startLetter}' ➔ '${turn.endLetter}'",
                                            fontSize = 10.sp,
                                            color = Color.LightGray
                                        )
                                        IconButton(
                                            onClick = { audioReciter.speak(turn.lines, turn.language) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Recite Turn", tint = AntiqueGold, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = turn.lines,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Ustaad Hint & Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isFetchingHint = true
                                val hintFromAi = GeminiClient.generateBaitBaziResponse(requiredLetter, "hindi").getOrNull()?.lines
                                val fallbackLocal = allShayaris.firstOrNull {
                                    BaitBaziManager.extractFirstLetter(it.lines).equals(requiredLetter, ignoreCase = true)
                                }?.lines
                                userInput = hintFromAi ?: fallbackLocal ?: "नाम गुम जाएगा चेहरा ये बदल जाएगा,\nमेरी आवाज़ ही पहचान है गर याद रहे।"
                                isFetchingHint = false
                            }
                        },
                        enabled = !isFetchingHint && !isAiThinking,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("bait_bazi_hint_button")
                    ) {
                        if (isFetchingHint) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = AntiqueGold)
                        } else {
                            Icon(Icons.Default.Lightbulb, contentDescription = "Ustaad Hint", tint = AntiqueGold, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ustaad Hint", fontSize = 11.sp, color = AntiqueGold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = userInput,
                        onValueChange = { userInput = it },
                        placeholder = { Text("Enter couplet starting with '$requiredLetter'...", fontSize = 12.sp) },
                        maxLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AntiqueGold,
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bait_bazi_input")
                    )
                    Button(
                        onClick = { submitPlayerTurn() },
                        enabled = userInput.isNotBlank() && !isAiThinking,
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = DeepMidnight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("bait_bazi_submit")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Submit Couplet")
                    }
                }
            }
        }
    }
}

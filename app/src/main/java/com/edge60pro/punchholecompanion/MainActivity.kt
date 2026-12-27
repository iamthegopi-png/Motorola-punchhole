package com.edge60pro.punchholecompanion

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val ObsidianBg = Color(0xFF07090F)
private val GlassCardBg = Color(0xFF121625)
private val GlassCardBorder = Color(0xFF232B42)
private val SubtleText = Color(0xFF94A3B8)
private val EmeraldOk = Color(0xFF00E676)
private val AmberWarn = Color(0xFFFFB703)

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        if (Settings.canDrawOverlays(this)) {
            startCompanionService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CompanionRepository.init(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (Settings.canDrawOverlays(this)) {
            startCompanionService()
        }

        setContent {
            val studioScheme = darkColorScheme(
                primary = Color(0xFF00E5FF),
                secondary = Color(0xFFFF5C8D),
                tertiary = Color(0xFFFFD166),
                background = ObsidianBg,
                surface = GlassCardBg,
                onPrimary = Color(0xFF050810),
                onBackground = Color.White,
                onSurface = Color.White
            )
            MaterialTheme(colorScheme = studioScheme) {
                StudioCompanionApp(onStartService = { startCompanionService() })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this)) {
            startCompanionService()
        }
    }

    private fun startCompanionService() {
        PunchHoleCompanionService.scheduleWatchdog(this)
        val intent = Intent(this, PunchHoleCompanionService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }
}

@Composable
fun StudioCompanionApp(onStartService: () -> Unit) {
    val context = LocalContext.current
    val config by CompanionRepository.config.collectAsState()
    val isServiceAlive by CompanionRepository.isServiceAlive.collectAsState()
    val isBankingStealth by CompanionRepository.isPausedForBanking.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    val skinAura = Color(config.skin.auraColor)

    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            StudioBottomNavBar(
                selectedTab = selectedTab,
                accentColor = skinAura,
                onSelect = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(skinAura.copy(alpha = 0.16f), ObsidianBg),
                        center = Offset(540f, 180f),
                        radius = 950f
                    )
                )
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> StudioHomeTab(
                    config = config,
                    isServiceAlive = isServiceAlive,
                    isBankingStealth = isBankingStealth,
                    onStartService = onStartService
                )
                1 -> WorldAndCastTab(
                    config = config,
                    onStartService = onStartService
                )
                2 -> VoiceStudioTab(
                    config = config,
                    onStartService = onStartService
                )
                3 -> TuningControlsTab(
                    config = config
                )
            }
        }
    }
}

@Composable
fun StudioBottomNavBar(
    selectedTab: Int,
    accentColor: Color,
    onSelect: (Int) -> Unit
) {
    val items = listOf(
        Pair("✨", "Studio"),
        Pair("🌸", "World"),
        Pair("🎙️", "Voice"),
        Pair("🎛️", "Tune")
    )
    Surface(
        color = Color(0xFF0D111D),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = GlassCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEachIndexed { index, (icon, label) ->
                val active = selectedTab == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) accentColor.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = icon, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) accentColor else SubtleText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassBentoCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassCardBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = GlassCardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun StudioDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(GlassCardBorder)
    )
}

@Composable
fun StudioHomeTab(
    config: CompanionConfig,
    isServiceAlive: Boolean,
    isBankingStealth: Boolean,
    onStartService: () -> Unit
) {
    val context = LocalContext.current
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var isUnrestricted by remember {
        mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName))
    }

    val aura = Color(config.skin.auraColor)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Brand Header + Live Status Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_app_logo),
                    contentDescription = "Studio Logo",
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column {
                    Text(
                        text = "Punch Studio",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Moto Edge 60 Pro • UPI Safe",
                        fontSize = 12.sp,
                        color = SubtleText
                    )
                }
            }

            // Live Service Status Pill
            val pillColor = when {
                isBankingStealth -> AmberWarn
                isServiceAlive -> EmeraldOk
                else -> Color(0xFFFF5252)
            }
            val pillLabel = when {
                isBankingStealth -> "UPI Stealth"
                isServiceAlive -> "Active • 0% Idle"
                else -> "Tap Start"
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillColor.copy(alpha = 0.16f))
                    .border(1.dp, pillColor.copy(alpha = 0.45f), CircleShape)
                    .clickable {
                        hasOverlay = Settings.canDrawOverlays(context)
                        if (hasOverlay) onStartService()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "● $pillLabel",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = pillColor
                )
            }
        }

        // Interactive Live Preview Stage Card
        LiveCharacterPreviewStage(
            config = config,
            onPet = {
                CompanionRepository.awardBondXp(context, xpGain = 5)
                Toast.makeText(
                    context,
                    "${config.skin.displayName} loved that! +5 Bond XP 💕",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )

        // Bond Level & Stats Bar
        GlassBentoCard(borderColor = aura.copy(alpha = 0.35f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Lv. ${config.bondLevel} • ${config.bondRankTitle}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                    Text(
                        text = "${config.bondXp % 100}/100 XP to next level • ${config.tricksCount} tricks done",
                        fontSize = 12.sp,
                        color = SubtleText
                    )
                }
                Text(
                    text = if (config.hasGoldenCrown) "👑" else "🐾",
                    fontSize = 24.sp
                )
            }

            // Custom Smooth Gradient XP Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1F263B))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(config.bondLevelProgress.coerceIn(0.04f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(aura, Color(0xFFFFD166))))
                )
            }
        }

        // 2x2 Flagship Quick Action Bento Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioActionTile(
                emoji = "🚀",
                title = "Summon / Hide",
                subtitle = "Drop from cutout",
                accent = aura,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (!Settings.canDrawOverlays(context)) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    } else {
                        onStartService()
                        CompanionRepository.manualCommand.value = "TOGGLE"
                    }
                }
            )
            StudioActionTile(
                emoji = "🎪",
                title = "Studio Trick",
                subtitle = "Chain combos",
                accent = Color(0xFFFF5C8D),
                modifier = Modifier.weight(1f),
                onClick = {
                    onStartService()
                    CompanionRepository.manualCommand.value = "TRICK"
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioActionTile(
                emoji = "🐟",
                title = "Feed Treat",
                subtitle = "+15 Bond XP",
                accent = Color(0xFFFFD166),
                modifier = Modifier.weight(1f),
                onClick = {
                    onStartService()
                    CompanionRepository.manualCommand.value = "FEED_TREAT"
                }
            )
            StudioActionTile(
                emoji = if (isBankingStealth) "▶️" else "🛡️",
                title = if (isBankingStealth) "Resume Pet" else "UPI Stealth",
                subtitle = if (isBankingStealth) "Bring back overlay" else "Hide 5m for bank",
                accent = EmeraldOk,
                modifier = Modifier.weight(1f),
                onClick = {
                    onStartService()
                    CompanionRepository.manualCommand.value =
                        if (isBankingStealth) "RESUME_BANKING" else "PAUSE_BANKING"
                }
            )
        }

        // Moto Anti-Close Protection Shield Card
        GlassBentoCard(borderColor = if (isUnrestricted && hasOverlay) EmeraldOk.copy(alpha = 0.35f) else AmberWarn.copy(alpha = 0.5f)) {
            Text(
                text = "🛡️ Anti-Close & Motorola Keep-Alive Shield",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = "For permanent zero-stop reliability on Moto Edge 60 Pro, allow Unrestricted Battery and add the 'Punch Companion' Quick Settings Tile.",
                fontSize = 12.sp,
                color = SubtleText
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }
                        isUnrestricted = powerManager.isIgnoringBatteryOptimizations(context.packageName)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isUnrestricted) EmeraldOk.copy(alpha = 0.22f) else AmberWarn,
                        contentColor = if (isUnrestricted) EmeraldOk else Color.Black
                    )
                ) {
                    Text(
                        text = if (isUnrestricted) "✓ Battery Unrestricted" else "Fix Auto-Close",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Moto App Info", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun LiveCharacterPreviewStage(
    config: CompanionConfig,
    onPet: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "stage_sway")
    val swayAngle by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "float"
    )

    val skin = config.skin
    val aura = Color(skin.auraColor)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(175.dp)
            .clickable { onPet() },
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF0B0F1A),
        border = BorderStroke(1.dp, aura.copy(alpha = 0.42f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val topAnchorY = 24.dp.toPx()
                val ropeLen = 78.dp.toPx()

                // Ambient glow behind character
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(aura.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(cx, topAnchorY + ropeLen),
                        radius = 85.dp.toPx()
                    ),
                    radius = 85.dp.toPx(),
                    center = Offset(cx, topAnchorY + ropeLen)
                )

                // Ambient preview particles (Sakura / Fireflies / Snow)
                if (config.environment != AmbientEnvironment.MINIMAL) {
                    val pColor = when (config.environment) {
                        AmbientEnvironment.SAKURA -> Color(0xFFFFB3C6)
                        AmbientEnvironment.SNOW -> Color.White
                        else -> Color(0xFFFFE066)
                    }
                    for (i in 0..7) {
                        val px = cx + cos(floatPhase + i * 0.9f) * (55f + i * 11f).dp.toPx()
                        val py = topAnchorY + 30.dp.toPx() + sin(floatPhase * 0.8f + i * 1.4f) * 48.dp.toPx()
                        drawCircle(color = pColor.copy(alpha = 0.6f), radius = 3.dp.toPx(), center = Offset(px, py))
                    }
                }

                // Glossy Moto Punch-Hole Cutout Ring
                drawCircle(color = aura.copy(alpha = 0.45f), radius = 11.dp.toPx(), center = Offset(cx, topAnchorY))
                drawCircle(color = Color.Black, radius = 8.dp.toPx(), center = Offset(cx, topAnchorY))

                // Swinging Rope + Character Preview
                val rad = Math.toRadians(swayAngle.toDouble())
                val tipX = cx + (sin(rad) * ropeLen).toFloat()
                val tipY = topAnchorY + (cos(rad) * ropeLen).toFloat()

                drawLine(
                    color = Color(skin.ropeColor),
                    start = Offset(cx, topAnchorY + 4.dp.toPx()),
                    end = Offset(tipX, tipY),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Character Silhouette
                rotate(degrees = -swayAngle * 0.8f, pivot = Offset(tipX, tipY)) {
                    val r = 22.dp.toPx()
                    drawRoundRect(
                        color = Color(skin.bodyColor),
                        topLeft = Offset(tipX - r, tipY - r * 0.6f),
                        size = Size(r * 2f, r * 1.7f),
                        cornerRadius = CornerRadius(r * 0.8f, r * 0.8f)
                    )
                    drawRoundRect(
                        color = Color(0xFF14161F),
                        topLeft = Offset(tipX - r, tipY - r * 0.6f),
                        size = Size(r * 2f, r * 1.7f),
                        cornerRadius = CornerRadius(r * 0.8f, r * 0.8f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Expressive Eyes
                    drawCircle(color = Color(skin.eyeColor), radius = 4.dp.toPx(), center = Offset(tipX - 8.dp.toPx(), tipY + 2.dp.toPx()))
                    drawCircle(color = Color(skin.eyeColor), radius = 4.dp.toPx(), center = Offset(tipX + 8.dp.toPx(), tipY + 2.dp.toPx()))
                    drawCircle(color = Color.White, radius = 1.6.dp.toPx(), center = Offset(tipX - 9.dp.toPx(), tipY + 0.5.dp.toPx()))
                    drawCircle(color = Color.White, radius = 1.6.dp.toPx(), center = Offset(tipX + 7.dp.toPx(), tipY + 0.5.dp.toPx()))

                    // Accent Clasp
                    drawCircle(color = Color(skin.accentColor), radius = 4.5.dp.toPx(), center = Offset(tipX, tipY - r * 0.6f))
                }
            }

            // Stage Info Badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${skin.emoji} ${skin.displayName} • ${skin.tagline}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = "Tap stage to pet 💕",
                    fontSize = 11.sp,
                    color = aura
                )
            }
        }
    }
}

@Composable
fun StudioActionTile(
    emoji: String,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = GlassCardBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = emoji, fontSize = 22.sp)
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
            Text(text = subtitle, fontSize = 11.sp, color = SubtleText)
        }
    }
}

@Composable
fun WorldAndCastTab(
    config: CompanionConfig,
    onStartService: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Cast & Atmosphere", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)

        // Character Roster Card
        GlassBentoCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Swap Cast Every Visit", fontWeight = FontWeight.Bold)
                    Text(
                        "Rotates Cat, Ninja, Astro-Bot, Kitsune & Dragon",
                        fontSize = 12.sp,
                        color = SubtleText
                    )
                }
                Switch(
                    checked = config.autoSwapCharacters,
                    onCheckedChange = { enabled ->
                        CompanionRepository.update(context) { it.copy(autoSwapCharacters = enabled) }
                    }
                )
            }

            StudioDivider()

            CharacterSkin.values().toList().forEach { skin ->
                val selected = config.skin == skin
                val aura = Color(skin.auraColor)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            CompanionRepository.update(context) {
                                it.copy(skin = skin, autoSwapCharacters = false)
                            }
                            onStartService()
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) aura.copy(alpha = 0.16f) else Color(0xFF0C101B),
                    border = BorderStroke(1.dp, if (selected) aura else GlassCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = skin.emoji, fontSize = 26.sp)
                            Column {
                                Text(skin.displayName, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(skin.tagline, fontSize = 12.sp, color = SubtleText)
                            }
                        }
                        if (selected) {
                            Text("ACTIVE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aura)
                        }
                    }
                }
            }
        }

        // Dynamic Environment Selector Card
        GlassBentoCard {
            Text("Ambient Environment", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                "Adds studio atmosphere around the character while visible (0% idle battery).",
                fontSize = 12.sp,
                color = SubtleText
            )

            AmbientEnvironment.values().toList().forEach { env ->
                val selected = config.environment == env
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            CompanionRepository.update(context) { it.copy(environment = env) }
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) Color(0xFF00E5FF).copy(alpha = 0.14f) else Color(0xFF0C101B),
                    border = BorderStroke(1.dp, if (selected) Color(0xFF00E5FF) else GlassCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(env.emoji, fontSize = 20.sp)
                            Column {
                                Text(env.displayName, fontWeight = FontWeight.SemiBold)
                                Text(env.subtitle, fontSize = 11.sp, color = SubtleText)
                            }
                        }
                        if (selected) {
                            Text("✓", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceStudioTab(
    config: CompanionConfig,
    onStartService: () -> Unit
) {
    val context = LocalContext.current
    var selectedStudioSkin by remember { mutableStateOf(config.skin) }
    var customGreetText by remember(selectedStudioSkin, config.customAssetRevision) {
        mutableStateOf(
            CustomAudioAndDialogueEngine.getCustomDialogue(context, selectedStudioSkin, isCharging = false)
        )
    }
    var customChargeText by remember(selectedStudioSkin, config.customAssetRevision) {
        mutableStateOf(
            CustomAudioAndDialogueEngine.getCustomDialogue(context, selectedStudioSkin, isCharging = true)
        )
    }
    var hasGreetMp3 by remember(selectedStudioSkin, config.customAssetRevision) {
        mutableStateOf(
            CustomAudioAndDialogueEngine.hasSavedMp3(context, selectedStudioSkin, isCharging = false)
        )
    }
    var hasChargeMp3 by remember(selectedStudioSkin, config.customAssetRevision) {
        mutableStateOf(
            CustomAudioAndDialogueEngine.hasSavedMp3(context, selectedStudioSkin, isCharging = true)
        )
    }

    val greetMp3Picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = CustomAudioAndDialogueEngine.saveMp3FromUri(
                context, selectedStudioSkin, isCharging = false, sourceUri = uri
            )
            hasGreetMp3 = saved
            CompanionRepository.update(context) { it.copy(customAssetRevision = it.customAssetRevision + 1) }
            Toast.makeText(
                context,
                if (saved) "Screen-On MP3 saved inside app!" else "Could not save MP3",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val chargeMp3Picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = CustomAudioAndDialogueEngine.saveMp3FromUri(
                context, selectedStudioSkin, isCharging = true, sourceUri = uri
            )
            hasChargeMp3 = saved
            CompanionRepository.update(context) { it.copy(customAssetRevision = it.customAssetRevision + 1) }
            Toast.makeText(
                context,
                if (saved) "Charging MP3 saved inside app!" else "Could not save MP3",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("MP3 Voice & Hinglish", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)

        // Master Audio Controls Card
        GlassBentoCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Character Voice Sound (On / Off)", fontWeight = FontWeight.Bold)
                    Text(
                        "Plays MP3 only on Screen-On & Charger plug-in",
                        fontSize = 12.sp,
                        color = SubtleText
                    )
                }
                Switch(
                    checked = config.voiceEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) CustomAudioAndDialogueEngine.stopAndReleaseNow()
                        CompanionRepository.update(context) { it.copy(voiceEnabled = enabled) }
                    }
                )
            }

            Text("Voice Volume: ${(config.voiceVolume * 100).roundToInt()}%", fontSize = 13.sp)
            Slider(
                value = config.voiceVolume,
                onValueChange = { vol ->
                    CompanionRepository.update(context) { it.copy(voiceVolume = vol) }
                },
                valueRange = 0f..1f,
                enabled = config.voiceEnabled
            )

            OutlinedTextField(
                value = config.userName,
                onValueChange = { newName ->
                    CompanionRepository.update(context) { it.copy(userName = newName.take(16)) }
                },
                label = { Text("Your Name for Greeting") },
                placeholder = { Text("e.g., Gopi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Per-Character MP3 & Short Hinglish Card
        GlassBentoCard {
            Text("Per-Character MP3 & Short Hinglish", fontWeight = FontWeight.Bold)

            CharacterSkin.values().toList().chunked(2).forEach { rowSkins ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSkins.forEach { skinOption ->
                        FilterChip(
                            selected = selectedStudioSkin == skinOption,
                            onClick = { selectedStudioSkin = skinOption },
                            label = { Text("${skinOption.emoji} ${skinOption.displayName}", maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            StudioDivider()

            OutlinedTextField(
                value = customGreetText,
                onValueChange = { text ->
                    customGreetText = text.take(36)
                    CustomAudioAndDialogueEngine.setCustomDialogue(
                        context, selectedStudioSkin, isCharging = false, dialogueText = customGreetText
                    )
                },
                label = { Text("${selectedStudioSkin.displayName}: Screen-On Hinglish") },
                placeholder = { Text("Kon-kon? {name} hain kya?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { greetMp3Picker.launch("audio/*") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (hasGreetMp3) "✓ Screen-On MP3 Saved" else "Upload Screen-On MP3")
                }
                if (hasGreetMp3) {
                    OutlinedButton(
                        onClick = {
                            CustomAudioAndDialogueEngine.deleteSavedMp3(context, selectedStudioSkin, false)
                            hasGreetMp3 = false
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Clear")
                    }
                }
            }

            OutlinedTextField(
                value = customChargeText,
                onValueChange = { text ->
                    customChargeText = text.take(36)
                    CustomAudioAndDialogueEngine.setCustomDialogue(
                        context, selectedStudioSkin, isCharging = true, dialogueText = customChargeText
                    )
                },
                label = { Text("${selectedStudioSkin.displayName}: Charging Hinglish") },
                placeholder = { Text("Charge ke liye Thank U {name}!") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { chargeMp3Picker.launch("audio/*") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (hasChargeMp3) "✓ Charging MP3 Saved" else "Upload Charging MP3")
                }
                if (hasChargeMp3) {
                    OutlinedButton(
                        onClick = {
                            CustomAudioAndDialogueEngine.deleteSavedMp3(context, selectedStudioSkin, true)
                            hasChargeMp3 = false
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Clear")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = {
                        CompanionRepository.update(context) {
                            it.copy(skin = selectedStudioSkin, autoSwapCharacters = false)
                        }
                        onStartService()
                        CompanionRepository.manualCommand.value = "GREET_TEST"
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Test Screen-On")
                }
                FilledTonalButton(
                    onClick = {
                        CompanionRepository.update(context) {
                            it.copy(skin = selectedStudioSkin, autoSwapCharacters = false)
                        }
                        onStartService()
                        CompanionRepository.manualCommand.value = "CHARGE_TEST"
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Test Charging")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TuningControlsTab(config: CompanionConfig) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Physics & Smart Tuning", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)

        // Rope Physics Card
        GlassBentoCard {
            Text("Braided Rope Size", fontWeight = FontWeight.Bold)
            Text("Length: ${config.ropeLengthDp.roundToInt()} dp", fontSize = 13.sp, color = SubtleText)
            Slider(
                value = config.ropeLengthDp,
                onValueChange = { v -> CompanionRepository.update(context) { it.copy(ropeLengthDp = v) } },
                valueRange = 80f..360f
            )
            Text("Thickness: ${"%.1f".format(config.ropeThicknessDp)} dp", fontSize = 13.sp, color = SubtleText)
            Slider(
                value = config.ropeThicknessDp,
                onValueChange = { v -> CompanionRepository.update(context) { it.copy(ropeThicknessDp = v) } },
                valueRange = 2.0f..8.0f
            )
        }

        // Appearance Timer Card
        GlassBentoCard {
            Text("Appearance Interval Timer", fontWeight = FontWeight.Bold)
            val intervals = listOf(3, 5, 10, 15, 0)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                intervals.forEach { mins ->
                    FilterChip(
                        selected = config.intervalMinutes == mins,
                        onClick = { CompanionRepository.update(context) { it.copy(intervalMinutes = mins) } },
                        label = { Text(if (mins == 0) "Manual" else "${mins}m") }
                    )
                }
            }
        }

        // Smart Behaviors & Eco Guards Card
        GlassBentoCard {
            Text("Smart Behaviors & Eco Mode", fontWeight = FontWeight.Bold)

            TuningToggleRow(
                title = "Greet When Screen Turns On",
                checked = config.greetOnScreenOn
            ) { enabled -> CompanionRepository.update(context) { it.copy(greetOnScreenOn = enabled) } }

            TuningToggleRow(
                title = "Charging Animation & Thank You",
                checked = config.chargingAnimationEnabled
            ) { enabled -> CompanionRepository.update(context) { it.copy(chargingAnimationEnabled = enabled) } }

            TuningToggleRow(
                title = "Screen Edge Parkour",
                checked = config.allowEdgeWalk
            ) { enabled -> CompanionRepository.update(context) { it.copy(allowEdgeWalk = enabled) } }

            TuningToggleRow(
                title = "Dance to Music (Zero-Permission)",
                checked = config.danceToMusic
            ) { enabled -> CompanionRepository.update(context) { it.copy(danceToMusic = enabled) } }

            TuningToggleRow(
                title = "Auto-Hide in Landscape (Games/Videos)",
                checked = config.hideInLandscape
            ) { enabled -> CompanionRepository.update(context) { it.copy(hideInLandscape = enabled) } }

            TuningToggleRow(
                title = "Ultra-Eco Sleep Below 15% Battery",
                checked = config.ecoModeBelow15
            ) { enabled -> CompanionRepository.update(context) { it.copy(ecoModeBelow15 = enabled) } }

            StudioDivider()

            Text("Horizontal Cutout Offset: ${config.xOffsetPx} px", fontSize = 13.sp, color = SubtleText)
            Slider(
                value = config.xOffsetPx.toFloat(),
                onValueChange = { v -> CompanionRepository.update(context) { it.copy(xOffsetPx = v.roundToInt()) } },
                valueRange = -50f..50f
            )

            Text("Vertical Cutout Offset: ${config.yOffsetPx} px", fontSize = 13.sp, color = SubtleText)
            Slider(
                value = config.yOffsetPx.toFloat(),
                onValueChange = { v -> CompanionRepository.update(context) { it.copy(yOffsetPx = v.roundToInt()) } },
                valueRange = -40f..40f
            )
        }
    }
}

@Composable
fun TuningToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

package com.example.shadowcam

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.shadowcam.ui.theme.ShadowCamTheme
import kotlinx.coroutines.delay

private val Ink = Color(0xFF000000)
private val NearBlack = Color(0xFF0A0A0A)
private val CardBlack = Color(0xFF151515)
private val RaisedBlack = Color(0xFF1C1C1E)
private val Hairline = Color(0xFF292929)
private val NeonRed = Color(0xFFFF0000)
private val DeepRed = Color(0xFFB00000)
private val Muted = Color(0xFF8A8A8A)
private val White = Color(0xFFFFFFFF)

private enum class AppPage { Splash, Home, Gallery, Settings, Notification, Pin }
private enum class MainTab { Home, Gallery, Settings }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        setContent { ShadowCamTheme { ShadowCamApp() } }
    }
}

private fun startCameraRecordingService(context: Context, cameraIsBack: Boolean, quality: String, audioEnabled: Boolean) {
    val intent = Intent(context, CameraRecordingService::class.java).apply {
        action = CameraRecordingService.ACTION_START
        putExtra(CameraRecordingService.EXTRA_LENS_FACING, if (cameraIsBack) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT)
        putExtra(CameraRecordingService.EXTRA_QUALITY, quality)
        putExtra(CameraRecordingService.EXTRA_AUDIO, audioEnabled)
    }
    try {
        ContextCompat.startForegroundService(context, intent)
    } catch (exception: RuntimeException) {
        Toast.makeText(context, "تعذر بدء التسجيل: ${exception.localizedMessage ?: "تحقق من الأذونات"}", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun ShadowCamApp() {
    var page by remember { mutableStateOf(AppPage.Splash) }
    var selectedTab by remember { mutableStateOf(MainTab.Home) }
    val context = LocalContext.current
    val isRecording = CameraRecordingState.isRecording
    val elapsedSeconds = CameraRecordingState.elapsedSeconds
    var cameraIsBack by remember { mutableStateOf(true) }
    var videoQuality by remember { mutableStateOf("1080p") }
    var audioEnabled by remember { mutableStateOf(true) }
    var passwordEnabled by remember { mutableStateOf(true) }
    var nightMode by remember { mutableStateOf(true) }
    var pin by remember { mutableStateOf("") }
    var showMenuFor by remember { mutableStateOf<Int?>(null) }
    var appLanguage by remember { mutableStateOf("العربية") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val required = buildList {
            add(Manifest.permission.CAMERA)
            if (audioEnabled) add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = required.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) {
            startCameraRecordingService(context, cameraIsBack, videoQuality, audioEnabled)
        } else {
            val notificationDenied = Build.VERSION.SDK_INT >= 33 && Manifest.permission.POST_NOTIFICATIONS in missing
            val message = if (notificationDenied) {
                "اسمح بإشعارات ShadowCam ليبقى التسجيل واضحًا ويمكن إيقافه من شاشة القفل."
            } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P && Manifest.permission.WRITE_EXTERNAL_STORAGE in missing) {
                "يلزم إذن التخزين لحفظ الفيديو على هذا الإصدار من Android."
            } else {
                "يحتاج التسجيل إلى إذن الكاميرا" + if (audioEnabled) " والميكروفون." else "."
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    fun requestRecordingStart() {
        val required = mutableListOf(Manifest.permission.CAMERA)
        if (audioEnabled) required += Manifest.permission.RECORD_AUDIO
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) required += Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT >= 33) required += Manifest.permission.POST_NOTIFICATIONS
        val missing = required.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) {
            startCameraRecordingService(context, cameraIsBack, videoQuality, audioEnabled)
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    fun requestRecordingStop() {
        context.startService(Intent(context, CameraRecordingService::class.java).setAction(CameraRecordingService.ACTION_STOP))
    }

    LaunchedEffect(Unit) {
        delay(1_500)
        if (page == AppPage.Splash) page = AppPage.Home
    }
    val goToTab: (MainTab) -> Unit = { tab ->
        selectedTab = tab
        page = when (tab) {
            MainTab.Home -> AppPage.Home
            MainTab.Gallery -> AppPage.Gallery
            MainTab.Settings -> AppPage.Settings
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(color = Ink, contentColor = White, modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize().background(Ink)) {
                WaveBackdrop(modifier = Modifier.fillMaxSize())
                when (page) {
                    AppPage.Splash -> SplashScreen()
                    AppPage.Home -> HomeScreen(
                        isRecording = isRecording,
                        elapsedSeconds = elapsedSeconds,
                        cameraIsBack = cameraIsBack,
                        videoQuality = videoQuality,
                        audioEnabled = audioEnabled,
                        onRecord = {
                            if (isRecording) requestRecordingStop() else requestRecordingStart()
                        },
                        onCamera = {
                            if (isRecording) Toast.makeText(context, "أوقف التسجيل أولًا لتغيير الكاميرا.", Toast.LENGTH_SHORT).show()
                            else cameraIsBack = !cameraIsBack
                        },
                        onQuality = {
                            if (isRecording) Toast.makeText(context, "أوقف التسجيل أولًا لتغيير الجودة.", Toast.LENGTH_SHORT).show()
                            else videoQuality = if (videoQuality == "1080p") "720p" else "1080p"
                        },
                        onAudio = {
                            if (isRecording) Toast.makeText(context, "أوقف التسجيل أولًا لتغيير إعداد الصوت.", Toast.LENGTH_SHORT).show()
                            else audioEnabled = !audioEnabled
                        },
                        onSettings = { page = AppPage.Settings; selectedTab = MainTab.Settings },
                        onNotification = { page = AppPage.Notification }
                    )
                    AppPage.Gallery -> GalleryScreen(
                        onTab = goToTab,
                        menuFor = showMenuFor,
                        onMenu = { showMenuFor = if (showMenuFor == it) null else it }
                    )
                    AppPage.Settings -> SettingsScreen(
                        onTab = goToTab,
                        videoQuality = videoQuality,
                        onQuality = { if (!isRecording) videoQuality = it else Toast.makeText(context, "أوقف التسجيل أولًا لتغيير الجودة.", Toast.LENGTH_SHORT).show() },
                        audioEnabled = audioEnabled,
                        onAudio = { if (!isRecording) audioEnabled = it else Toast.makeText(context, "أوقف التسجيل أولًا لتغيير إعداد الصوت.", Toast.LENGTH_SHORT).show() },
                        cameraIsBack = cameraIsBack,
                        onCamera = { if (!isRecording) cameraIsBack = it else Toast.makeText(context, "أوقف التسجيل أولًا لتغيير الكاميرا.", Toast.LENGTH_SHORT).show() },
                        passwordEnabled = passwordEnabled,
                        onPassword = { passwordEnabled = it; if (it) page = AppPage.Pin },
                        nightMode = nightMode,
                        onNightMode = { nightMode = it },
                        appLanguage = appLanguage,
                        onLanguageChange = { appLanguage = it },
                        onPin = { pin = ""; page = AppPage.Pin }
                    )
                    AppPage.Notification -> NotificationScreen(
                        isRecording = isRecording,
                        elapsedSeconds = elapsedSeconds,
                        onStop = {
                            requestRecordingStop()
                            page = AppPage.Home
                        },
                        onHidePanel = { page = AppPage.Home }
                    )
                    AppPage.Pin -> PinScreen(
                        pin = pin,
                        onDigit = { digit ->
                            if (pin.length < 4) {
                                pin += digit
                                if (pin.length == 4) {
                                    page = AppPage.Settings
                                    selectedTab = MainTab.Settings
                                    pin = ""
                                }
                            }
                        },
                        onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                        onBack = { page = AppPage.Settings; selectedTab = MainTab.Settings }
                    )
                }
                if (page == AppPage.Home || page == AppPage.Gallery || page == AppPage.Settings) {
                    BottomNavigation(
                        selected = selectedTab,
                        onSelect = goToTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 22.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveBackdrop(modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "wave-glow").animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(2_800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wave-alpha"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        fun wave(startY: Float, lift: Float, offset: Float): Path = Path().apply {
            moveTo(-w * 0.08f, startY + offset)
            cubicTo(w * 0.22f, startY - lift, w * 0.45f, startY + lift * 0.45f, w * 0.72f, startY - lift * 0.16f)
            cubicTo(w * 0.90f, startY - lift * 0.38f, w * 0.98f, startY - lift * 0.72f, w * 1.08f, startY - lift * 0.90f)
        }
        val top = wave(h * 0.16f, h * 0.045f, 0f)
        val lower = wave(h * 0.93f, h * 0.075f, 0f)
        listOf(top, lower).forEach { path ->
            drawPath(path, NeonRed.copy(alpha = 0.035f * pulse), style = Stroke(width = 42.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, DeepRed.copy(alpha = 0.10f * pulse), style = Stroke(width = 17.dp.toPx(), cap = StrokeCap.Round))
            drawPath(
                path,
                brush = Brush.horizontalGradient(listOf(Color.Transparent, NeonRed.copy(alpha = 0.75f * pulse), DeepRed.copy(alpha = 0.40f), Color.Transparent)),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(NeonRed.copy(alpha = 0.075f * pulse), Color.Transparent), center = Offset(w * 0.5f, h * 0.49f), radius = w * 0.56f),
            radius = w * 0.56f,
            center = Offset(w * 0.5f, h * 0.49f)
        )
    }
}

@Composable
private fun SplashScreen() {
    val pulse by rememberInfiniteTransition(label = "logo-pulse").animateFloat(
        initialValue = 0.94f, targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1_700), RepeatMode.Reverse), label = "logo-scale"
    )
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EyeMark(modifier = Modifier.size((180 * pulse).dp))
        Spacer(Modifier.height(20.dp))
        BrandName(fontSize = 40)
        Spacer(Modifier.height(8.dp))
        Text("Background Video Recorder", color = Muted, fontSize = 15.sp, letterSpacing = 0.15.sp)
        Spacer(Modifier.height(86.dp))
        Box(Modifier.width(132.dp).height(5.dp).clip(CircleShape).background(Color(0xFF343434))) {
            Box(Modifier.fillMaxWidth(0.62f).height(5.dp).clip(CircleShape).background(NeonRed))
        }
    }
}

@Composable
private fun EyeMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val eye = Path().apply {
            moveTo(w * 0.06f, h * 0.52f)
            cubicTo(w * 0.27f, h * 0.16f, w * 0.71f, h * 0.14f, w * 0.94f, h * 0.50f)
            cubicTo(w * 0.70f, h * 0.84f, w * 0.29f, h * 0.85f, w * 0.06f, h * 0.52f)
        }
        drawPath(eye, NeonRed.copy(alpha = 0.16f), style = Stroke(width = w * 0.15f, cap = StrokeCap.Round))
        drawPath(eye, brush = Brush.verticalGradient(listOf(NeonRed, DeepRed)), style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))
        drawCircle(Color(0xFF171719), radius = w * 0.235f, center = Offset(w * 0.5f, h * 0.51f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF77777A), Color(0xFF101012), Color.Black)), radius = w * 0.185f, center = Offset(w * 0.5f, h * 0.51f))
        drawCircle(NeonRed.copy(alpha = 0.90f), radius = w * 0.082f, center = Offset(w * 0.5f, h * 0.51f))
        drawCircle(Color.Black, radius = w * 0.045f, center = Offset(w * 0.5f, h * 0.51f))
    }
}

@Composable
private fun BrandName(fontSize: Int = 25) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Shadow", color = White, fontSize = fontSize.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
        Text("Cam", color = NeonRed, fontSize = fontSize.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
    }
}

@Composable
private fun HomeScreen(
    isRecording: Boolean,
    elapsedSeconds: Int,
    cameraIsBack: Boolean,
    videoQuality: String,
    audioEnabled: Boolean,
    onRecord: () -> Unit,
    onCamera: () -> Unit,
    onQuality: () -> Unit,
    onAudio: () -> Unit,
    onSettings: () -> Unit,
    onNotification: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 18.dp, vertical = 12.dp).padding(bottom = 82.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.Filled.Settings, "الإعدادات", onSettings)
            Spacer(Modifier.weight(1f))
            BrandName(25)
            Spacer(Modifier.width(12.dp))
            RoundIconButton(Icons.Filled.Notifications, "إشعار التسجيل", onNotification, tint = if (isRecording) NeonRed else White)
        }
        Spacer(Modifier.height(10.dp))
        AnimatedVisibility(visible = isRecording) {
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF211014)).border(1.dp, DeepRed.copy(alpha = 0.8f), RoundedCornerShape(20.dp)).clickable(onClick = onNotification).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(NeonRed))
                Spacer(Modifier.width(8.dp))
                Text("جاري التسجيل الآن", color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (isRecording) {
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.fillMaxWidth().height(168.dp).clip(RoundedCornerShape(22.dp))
                    .border(1.dp, NeonRed.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            ) {
                CameraPreview(Modifier.fillMaxSize())
                Row(
                    Modifier.align(Alignment.BottomStart).padding(10.dp)
                        .clip(CircleShape).background(Color.Black.copy(alpha = 0.62f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(NeonRed))
                    Spacer(Modifier.width(6.dp))
                    Text("معاينة مباشرة", color = White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(formatTime(elapsedSeconds), color = White, fontSize = 31.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.1.sp)
            Spacer(Modifier.height(17.dp))
            RecordButton(isRecording = isRecording, onClick = onRecord)
            Spacer(Modifier.height(12.dp))
            Text(if (isRecording) "اضغط للإيقاف" else "اضغط للبدء", color = White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            if (isRecording) {
                Spacer(Modifier.height(8.dp))
                Text("يحفظ الفيديو في Movies/ShadowCam", color = Muted, fontSize = 11.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ControlCard(
                modifier = Modifier.weight(1f), icon = Icons.Filled.CameraAlt,
                title = "كاميرا", value = if (cameraIsBack) "خلفية" else "أمامية", onClick = onCamera
            )
            ControlCard(
                modifier = Modifier.weight(1f), icon = Icons.Filled.Tune,
                title = "جودة الفيديو", value = videoQuality, onClick = onQuality
            )
            ControlCard(
                modifier = Modifier.weight(1f), icon = Icons.Filled.Mic,
                title = "الصوت", value = if (audioEnabled) "مع الصوت" else "بدون صوت", onClick = onAudio
            )
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun CameraPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    DisposableEffect(previewView) {
        val provider = previewView.surfaceProvider
        CameraPreviewBridge.attachSurfaceProvider(provider)
        onDispose { CameraPreviewBridge.detachSurfaceProvider(provider) }
    }
    AndroidView(factory = { previewView }, modifier = modifier)
}

@Composable
private fun RecordButton(isRecording: Boolean, onClick: () -> Unit) {
    val breathe by rememberInfiniteTransition(label = "record-glow").animateFloat(
        initialValue = 0.55f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1_250), RepeatMode.Reverse), label = "glow"
    )
    Box(Modifier.size(208.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(Modifier.size(204.dp).border(2.dp, NeonRed.copy(alpha = if (isRecording) 0.62f else 0.40f), CircleShape))
        Box(Modifier.size(188.dp).border(10.dp, NeonRed.copy(alpha = 0.055f * breathe), CircleShape))
        Box(
            Modifier.size(166.dp).shadow(24.dp, CircleShape).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFF3939), Color(0xFFD50000), Color(0xFF990000))))
                .border(1.dp, Color(0xFFFF6666), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isRecording) {
                Icon(Icons.Filled.Stop, contentDescription = "إيقاف التسجيل", tint = White, modifier = Modifier.size(63.dp))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Videocam, contentDescription = "بدء التسجيل", tint = White, modifier = Modifier.size(49.dp))
                    Text("REC", color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
            }
        }
    }
}

@Composable
private fun ControlCard(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String, onClick: () -> Unit) {
    Column(
        modifier = modifier.height(98.dp).clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(Color(0xFF202022), CardBlack))).border(1.dp, Hairline, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 5.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(icon, contentDescription = null, tint = White, modifier = Modifier.size(25.dp))
        Text(title, color = White, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
        Text(value, color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun GalleryScreen(onTab: (MainTab) -> Unit, menuFor: Int?, onMenu: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader("المعرض", onBack = { onTab(MainTab.Home) }, trailing = null)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 94.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            VideoCard(0, "4 ديسمبر - 3:45 عصراً", "12:30 دقيقة", "250 MB", menuFor == 0, { onMenu(0) })
            VideoCard(1, "3 ديسمبر - 8:20 مساءً", "08:15 دقيقة", "180 MB", menuFor == 1, { onMenu(1) })
            VideoCard(2, "2 ديسمبر - 6:10 مساءً", "15:24 دقيقة", "320 MB", menuFor == 2, { onMenu(2) })
            VideoCard(3, "1 ديسمبر - 5:12 مساءً", "20:10 دقيقة", "420 MB", menuFor == 3, { onMenu(3) })
        }
    }
}

@Composable
private fun VideoCard(index: Int, date: String, duration: String, size: String, showMenu: Boolean, onMenu: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF101011)).border(1.dp, Hairline, RoundedCornerShape(18.dp)).padding(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScenicThumbnail(index, Modifier.width(118.dp).height(94.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(date, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AccessTime, null, tint = Muted, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(duration, color = Color(0xFFD2D2D4), fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Storage, null, tint = Muted, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(size, color = Color(0xFFD2D2D4), fontSize = 12.sp)
            }
        }
        Box {
            RoundIconButton(Icons.Filled.MoreVert, "خيارات الفيديو", onMenu, size = 34.dp, tint = Muted)
            if (showMenu) {
                Card(
                    modifier = Modifier.width(124.dp).padding(top = 34.dp).align(Alignment.TopEnd),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF242426)),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        listOf("مشاركة" to Icons.Filled.Share, "إعادة تسمية" to Icons.Filled.Tune, "حذف" to Icons.Filled.Delete).forEach { (label, icon) ->
                            Row(Modifier.fillMaxWidth().clickable(onClick = onMenu).padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, null, tint = if (label == "حذف") NeonRed else White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(label, color = White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScenicThumbnail(index: Int, modifier: Modifier = Modifier) {
    val skies = listOf(
        listOf(Color(0xFF553E4B), Color(0xFFEA805B), Color(0xFF24233C)),
        listOf(Color(0xFF16274C), Color(0xFF3C4882), Color(0xFF101323)),
        listOf(Color(0xFF7EB8D0), Color(0xFF498C6A), Color(0xFF132A27)),
        listOf(Color(0xFF455C8A), Color(0xFFDF9B65), Color(0xFF29354B))
    )[index % 4]
    Box(modifier.clip(RoundedCornerShape(13.dp)).background(Brush.verticalGradient(skies)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val skyline = Path().apply {
                moveTo(0f, height * 0.72f)
                for (i in 0..8) {
                    val x = width * i / 8f
                    val bh = height * (0.16f + ((i * 37 + index * 19) % 52) / 100f)
                    lineTo(x, height - bh)
                    lineTo(x + width * 0.075f, height - bh)
                }
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(skyline, Color(0xFF101216).copy(alpha = 0.82f))
            drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, height * 0.86f), Offset(width, height * 0.86f), 1.dp.toPx())
        }
        Box(Modifier.size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.38f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PlayArrow, "تشغيل الفيديو", tint = White, modifier = Modifier.size(25.dp))
        }
    }
}

@Composable
private fun SettingsScreen(
    onTab: (MainTab) -> Unit,
    videoQuality: String,
    onQuality: (String) -> Unit,
    audioEnabled: Boolean,
    onAudio: (Boolean) -> Unit,
    cameraIsBack: Boolean,
    onCamera: (Boolean) -> Unit,
    passwordEnabled: Boolean,
    onPassword: (Boolean) -> Unit,
    nightMode: Boolean,
    onNightMode: (Boolean) -> Unit,
    appLanguage: String,
    onLanguageChange: (String) -> Unit,
    onPin: () -> Unit
) {
    var showLanguagePicker by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader("الإعدادات", onBack = { onTab(MainTab.Home) }, trailing = null)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp).padding(bottom = 94.dp)) {
            SettingGroup {
                SettingHeading(Icons.Filled.Videocam, "جودة الفيديو")
                Row(Modifier.fillMaxWidth().padding(start = 38.dp, top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("720p", "1080p", "4K").forEach { quality ->
                        SelectPill(quality, selected = videoQuality == quality, onClick = { onQuality(quality) }, modifier = Modifier.weight(1f))
                    }
                }
            }
            SettingGroup { SettingToggle(Icons.Filled.Mic, "تسجيل الصوت", audioEnabled, onAudio) }
            SettingGroup {
                SettingHeading(Icons.Filled.CameraAlt, "الكاميرا الافتراضية")
                Row(Modifier.fillMaxWidth().padding(start = 38.dp, top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectPill("أمامية", selected = !cameraIsBack, onClick = { onCamera(false) }, modifier = Modifier.weight(1f))
                    SelectPill("خلفية", selected = cameraIsBack, onClick = { onCamera(true) }, modifier = Modifier.weight(1f))
                }
            }
            SettingGroup {
                SettingHeading(Icons.Filled.Notifications, "إشعار التسجيل")
                Text(
                    "يبقى إشعار Android مع زر إيقاف التسجيل. ويتبع عرضه على شاشة القفل إعدادات الجهاز.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(start = 36.dp, bottom = 10.dp, end = 4.dp)
                )
            }
            SettingGroup {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Storage, null, tint = White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("موقع التخزين", color = White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("في الذاكرة  ⌄", color = Muted, fontSize = 12.sp)
                }
            }
            SettingGroup {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { showLanguagePicker = true }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Language, null, tint = White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("لغة التطبيق", color = White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("$appLanguage  ⌄", color = Muted, fontSize = 12.sp)
                }
            }
            SettingGroup {
                Row(Modifier.fillMaxWidth().clickable(onClick = onPin).padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, null, tint = White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("قفل التطبيق بكلمة سر", color = White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(passwordEnabled, onCheckedChange = onPassword, colors = shadowSwitchColors())
                }
            }
            SettingGroup { SettingToggle(Icons.Filled.DarkMode, "الوضع الليلي", nightMode, onNightMode) }
            Spacer(Modifier.height(6.dp))
            Text("الإشعار يظل ظاهرًا أثناء التسجيل لضمان وضوح حالة التطبيق.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
        }
    }
    if (showLanguagePicker) {
        LanguagePickerDialog(
            selected = appLanguage,
            onDismiss = { showLanguagePicker = false },
            onSelect = { language ->
                onLanguageChange(language)
                showLanguagePicker = false
            }
        )
    }
}

@Composable
private fun LanguagePickerDialog(selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF171719))
                .border(1.dp, Hairline, RoundedCornerShape(24.dp)).padding(20.dp)
        ) {
            Text("لغة التطبيق", color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("اختر اللغة المفضلة", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            listOf("العربية", "English").forEach { language ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if (selected == language) Color(0x22FF0000) else Color.Transparent)
                        .clickable { onSelect(language) }.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(language, color = White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    if (selected == language) Icon(Icons.Filled.Check, null, tint = NeonRed, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingGroup(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 1.dp)) {
        content()
        androidx.compose.material3.HorizontalDivider(color = Hairline.copy(alpha = 0.72f), thickness = 1.dp)
    }
}

@Composable
private fun SettingHeading(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingToggle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked, onCheckedChange = onChecked, colors = shadowSwitchColors())
    }
}

@Composable
private fun shadowSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = White,
    checkedTrackColor = NeonRed,
    checkedBorderColor = NeonRed,
    uncheckedThumbColor = Color(0xFFEEEEEE),
    uncheckedTrackColor = Color(0xFF3A3A3C),
    uncheckedBorderColor = Color(0xFF555558)
)

@Composable
private fun SelectPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.height(37.dp).clip(CircleShape)
            .background(if (selected) Brush.horizontalGradient(listOf(Color(0xFFFF3939), Color(0xFFD50000))) else Brush.horizontalGradient(listOf(Color(0xFF222224), Color(0xFF19191B))))
            .border(1.dp, if (selected) NeonRed else Hairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = White, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun NotificationScreen(isRecording: Boolean, elapsedSeconds: Int, onStop: () -> Unit, onHidePanel: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("9:41", color = White, fontSize = 30.sp, fontWeight = FontWeight.Light)
            Text("الجمعة، 4 ديسمبر", color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile(Modifier.weight(1f), Icons.Filled.Wifi, "الإنترنت", true)
            QuickTile(Modifier.weight(1f), Icons.Filled.Bluetooth, "Bluetooth", false)
            QuickTile(Modifier.weight(1f), Icons.Filled.CameraAlt, "الكاميرا", false)
            QuickTile(Modifier.weight(1f), Icons.Filled.Tune, "الإعدادات", false)
        }
        Spacer(Modifier.height(24.dp))
        Text("الإشعارات", color = White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF202022), Color(0xFF151516)))).border(1.dp, Hairline, RoundedCornerShape(24.dp)).padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF080808)), contentAlignment = Alignment.Center) {
                    EyeMark(Modifier.size(34.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("ShadowCam  ·  الآن", color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (isRecording) NeonRed else Muted))
                        Spacer(Modifier.width(7.dp))
                        Text(if (isRecording) "ShadowCam يصور الآن - ${formatTime(elapsedSeconds)}" else "لا يوجد تسجيل نشط", color = Color(0xFFE7E7E8), fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                ActionPill("إيقاف", primary = true, icon = Icons.Filled.Stop, modifier = Modifier.weight(1f), onClick = onStop)
                ActionPill("إخفاء اللوحة", primary = false, icon = null, modifier = Modifier.weight(1f), onClick = onHidePanel)
            }
        }
        Spacer(Modifier.weight(1f))
        Text("الإشعار واضح أثناء التسجيل ولا يخفي نشاط الكاميرا.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp))
    }
}

@Composable
private fun QuickTile(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean) {
    Column(
        modifier.height(78.dp).clip(RoundedCornerShape(20.dp)).background(if (active) Color(0xFF1469D8) else Color(0xFF242426)).clickable { }.padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Icon(icon, null, tint = White, modifier = Modifier.size(22.dp))
        Text(label, color = White, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun ActionPill(label: String, primary: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(46.dp).clip(CircleShape)
            .background(if (primary) Brush.horizontalGradient(listOf(Color(0xFFFF3939), Color(0xFFD50000))) else Brush.horizontalGradient(listOf(Color(0xFF303033), Color(0xFF242426))))
            .clickable(onClick = onClick).padding(horizontal = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = White, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PinScreen(pin: String, onDigit: (String) -> Unit, onDelete: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.Filled.ArrowBack, "رجوع", onBack)
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.weight(0.7f))
        EyeMark(Modifier.size(84.dp))
        Spacer(Modifier.height(16.dp))
        BrandName(25)
        Spacer(Modifier.height(20.dp))
        Text("أدخل رمز المرور", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("أدخل رمز المرور للوصول إلى التطبيق.", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { index ->
                Box(Modifier.size(13.dp).clip(CircleShape).background(if (index < pin.length) NeonRed else Color.Transparent).border(1.5.dp, if (index < pin.length) NeonRed else Color(0xFF6A6A6D), CircleShape))
            }
        }
        Spacer(Modifier.height(30.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(19.dp)) {
                    row.forEach { digit -> PinKey(digit) { onDigit(digit) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(19.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(66.dp))
                PinKey("0") { onDigit("0") }
                Box(Modifier.size(66.dp).clip(CircleShape).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Delete, "حذف رقم", tint = Muted, modifier = Modifier.size(23.dp))
                }
            }
        }
        Spacer(Modifier.weight(0.9f))
    }
}

@Composable
private fun PinKey(digit: String, onClick: () -> Unit) {
    Box(Modifier.size(66.dp).clip(CircleShape).background(Color(0xFF19191B)).border(1.dp, Hairline, CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(digit, color = White, fontSize = 23.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ScreenHeader(title: String, onBack: () -> Unit, trailing: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Icons.Filled.ArrowBack, "رجوع", onBack)
        Spacer(Modifier.weight(1f))
        Text(title, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        if (trailing != null) RoundIconButton(trailing, "خيارات", {}) else Spacer(Modifier.size(42.dp))
    }
}

@Composable
private fun BottomNavigation(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().height(76.dp).shadow(22.dp, CircleShape).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xF01B1B1D), Color(0xEE0A0A0B))))
            .border(1.dp, Hairline.copy(alpha = 0.95f), CircleShape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // RTL layout places the first item at the right; this order keeps Settings right and Gallery left.
        BottomItem(Modifier.weight(1f).fillMaxHeight(), "الإعدادات", Icons.Filled.Settings, selected == MainTab.Settings) { onSelect(MainTab.Settings) }
        BottomItem(Modifier.weight(1f).fillMaxHeight(), "الرئيسية", Icons.Filled.Home, selected == MainTab.Home) { onSelect(MainTab.Home) }
        BottomItem(Modifier.weight(1f).fillMaxHeight(), "المعرض", Icons.Filled.PhotoLibrary, selected == MainTab.Gallery) { onSelect(MainTab.Gallery) }
    }
}

@Composable
private fun BottomItem(modifier: Modifier, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier.clip(CircleShape).background(if (selected) Color(0x24FF0000) else Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) NeonRed else Muted, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (selected) NeonRed else Color(0xFFC5C5C7), fontSize = 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun RoundIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    tint: Color = White
) {
    Box(Modifier.size(size).clip(CircleShape).background(Color(0xFF111113)).border(1.dp, Hairline, CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

private fun formatTime(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

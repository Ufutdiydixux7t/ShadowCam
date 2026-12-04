package com.example.shadowcam

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.shadowcam.ui.theme.ShadowCamTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private var Ink by mutableStateOf(Color(0xFF000000))
private var NearBlack by mutableStateOf(Color(0xFF0A0A0A))
private var CardBlack by mutableStateOf(Color(0xFF151515))
private var RaisedBlack by mutableStateOf(Color(0xFF1C1C1E))
private var Hairline by mutableStateOf(Color(0xFF292929))
private val NeonRed = Color(0xFFFF0000)
private val DeepRed = Color(0xFFB00000)
private var Muted by mutableStateOf(Color(0xFF8A8A8A))
private var White by mutableStateOf(Color(0xFFFFFFFF))
private var currentAppLanguage by mutableStateOf("ar")

private fun applyPalette(dark: Boolean) {
    Ink = if (dark) Color(0xFF000000) else Color(0xFFF4F4F6)
    NearBlack = if (dark) Color(0xFF0A0A0A) else Color(0xFFFFFFFF)
    CardBlack = if (dark) Color(0xFF151515) else Color(0xFFFFFFFF)
    RaisedBlack = if (dark) Color(0xFF1C1C1E) else Color(0xFFE9E9EC)
    Hairline = if (dark) Color(0xFF292929) else Color(0xFFD4D4D8)
    Muted = if (dark) Color(0xFF8A8A8A) else Color(0xFF66666B)
    White = if (dark) Color(0xFFFFFFFF) else Color(0xFF17171A)
}

private val englishCopy = mapOf(
    "الإعدادات" to "Settings", "إشعار التسجيل" to "Recording notification", "العربية" to "Arabic",
    "اسمح بإشعارات ShadowCam ليبقى التسجيل واضحًا ويمكن إيقافه من شاشة القفل." to "Allow ShadowCam notifications so recording remains visible and can be stopped from the lock screen.",
    "يلزم إذن التخزين لحفظ الفيديو على هذا الإصدار من Android." to "Storage permission is required to save video on this Android version.",
    "يحتاج التسجيل إلى إذن الكاميرا" to "Recording needs camera permission",
    " والميكروفون." to " and microphone permission.",
    "أوقف التسجيل أولًا لتغيير الكاميرا." to "Stop recording before changing the camera.",
    "أوقف التسجيل أولًا لتغيير الجودة." to "Stop recording before changing quality.",
    "أوقف التسجيل أولًا لتغيير إعداد الصوت." to "Stop recording before changing audio settings.",
    "يحتاج التسجيل إلى إذن الكاميرا والميكروفون." to "Recording needs camera and microphone permission.",
    "يحتاج التسجيل إلى إذن الكاميرا." to "Recording needs camera permission.",
    "جاري التسجيل الآن" to "Recording now", "معاينة مباشرة" to "Live preview",
    "اضغط للإيقاف" to "Tap to stop", "اضغط للبدء" to "Tap to start",
    "يحفظ الفيديو في Movies/ShadowCam" to "Saves video to Movies/ShadowCam",
    "كاميرا" to "Camera", "خلفية" to "Rear", "أمامية" to "Front",
    "جودة الفيديو" to "Video quality", "الصوت" to "Audio", "مع الصوت" to "With audio", "بدون صوت" to "Muted",
    "المعرض" to "Gallery", "خيارات الفيديو" to "Video options", "مشاركة" to "Share",
    "إعادة تسمية" to "Rename", "حذف" to "Delete", "تشغيل الفيديو" to "Play video",
    "تسجيل الصوت" to "Record audio", "الكاميرا الافتراضية" to "Default camera",
    "يبقى إشعار Android مع زر إيقاف التسجيل. ويتبع عرضه على شاشة القفل إعدادات الجهاز." to "The Android notification stays visible with a stop button. Lock-screen visibility follows your device settings.",
    "موقع التخزين" to "Storage location", "في الذاكرة  ⌄" to "Internal storage  ⌄",
    "لغة التطبيق" to "App language", "قفل التطبيق بكلمة سر" to "Lock app with PIN",
    "الوضع الليلي" to "Dark mode", "الإشعار يظل ظاهرًا أثناء التسجيل لضمان وضوح حالة التطبيق." to "The notification remains visible while recording to show the app's status.",
    "اختر اللغة المفضلة" to "Choose your preferred language",
    "رجوع" to "Back", "أدخل رمز المرور للوصول إلى التطبيق." to "Enter your PIN to access the app.",
    "حذف رقم" to "Delete digit", "خيارات" to "Options", "الرئيسية" to "Home",
    "يحفظ الفيديو في مساحة ShadowCam المخفية" to "Saves to ShadowCam private storage",
    "لا توجد فيديوهات بعد" to "No videos yet", "ابدأ التسجيل وستظهر مقاطع ShadowCam هنا." to "Start recording and your ShadowCam clips will appear here.",
    "Movies/ShadowCam" to "Movies/ShadowCam", "DCIM/ShadowCam" to "DCIM/ShadowCam",
    "إخفاء مجلد ShadowCam من معرض الصور" to "Hide the ShadowCam folder from photo gallery",
    "أوقف التسجيل أولًا لتغيير إعداد الإخفاء." to "Stop recording before changing the hide setting.",
    "تعذر نقل بعض الفيديوهات؛ لم يتغير إعداد الإخفاء." to "Some videos could not be moved; the hide setting was not changed.",
    "أوقف التسجيل أولًا لتغيير موقع التخزين." to "Stop recording before changing the storage location.",
    "تعذر فتح هذا الفيديو. تأكد من وجود مشغل فيديو." to "Couldn't open this video. Make sure a video player is installed.",
    "حذف الفيديو" to "Delete video", "هل تريد حذف هذا الفيديو نهائيًا؟" to "Delete this video permanently?",
    "تعذر حذف الفيديو." to "Couldn't delete this video.", "تعذرت مشاركة هذا الفيديو." to "Couldn't share this video.",
    "تعذرت إعادة تسمية الفيديو. اختر اسمًا صالحًا وجديدًا." to "Couldn't rename the video. Choose a valid, unused name.",
    "إعادة تسمية الفيديو" to "Rename video", "حفظ" to "Save", "إلغاء" to "Cancel", "اسم الفيديو" to "Video name",
    "أدخل رمز المرور" to "Enter PIN", "أنشئ رمز مرور" to "Create a PIN", "أكد رمز المرور" to "Confirm PIN",
    "اختر رمزًا من أربعة أرقام لحماية التطبيق." to "Choose a four-digit PIN to protect the app.",
    "أدخل الرمز نفسه مرة أخرى للتأكيد." to "Enter the same PIN again to confirm.",
    "الرمزان غير متطابقين. ابدأ من جديد." to "The PINs don't match. Start again.",
    "الرمز غير صحيح. حاول مرة أخرى." to "Incorrect PIN. Try again.",
    "إخفاء الخيارات" to "Hide options", "إظهار الخيارات" to "Show options",
    "نظرة عنا" to "About Us", "تطبيق احترافي لتصوير الفيديو في الخلفية بقدرات مخصصة وحماية عالية." to "Professional background video recording app with custom capabilities and high security.",
    "المطور" to "Developer", "م/ محمد المدي" to "MOHAMMED AL-MADDI", "إغلاق" to "Close",
    "تغيير كلمة السر" to "Change PIN", "كلمة المرور الحالية" to "Current PIN",
    "كلمة المرور الجديدة" to "New PIN", "تأكيد كلمة المرور الجديدة" to "Confirm New PIN",
    "كلمة المرور الحالية غير مكتملة." to "Current PIN incomplete.",
    "رمز المرور يجب أن يتكون من 4 أرقام." to "PIN must be 4 digits.",
    "الرمزان غير متطابقين." to "PINs do not match.",
    "الرمز الحالي غير صحيح." to "Current PIN is incorrect.",
    "تم تغيير كلمة السر بنجاح" to "PIN changed successfully"
)

private fun localized(value: String): String {
    if (currentAppLanguage != "en") return value
    englishCopy[value]?.let { return it }
    return value
        .replace("ShadowCam يصور الآن - ", "ShadowCam is recording - ")
        .replace("تم حفظ الفيديو في ", "Video saved to ")
        .replace("يحفظ الفيديو في ", "Saves video to ")
        .replace("مساحة ShadowCam المخفية", "ShadowCam private storage")
        .replace("تعذر بدء التسجيل:", "Couldn't start recording:")
        .replace("تحقق من الأذونات", "check permissions")
        .replace("العربية", "Arabic")
}

private fun showLocalizedToast(context: Context, message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(context, localized(message), duration).show()
}

@Composable
private fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    style: TextStyle = MaterialTheme.typography.bodyMedium
) {
    MaterialText(
        text = localized(text), modifier = modifier, color = color, fontSize = fontSize,
        fontWeight = fontWeight, fontFamily = fontFamily, letterSpacing = letterSpacing,
        textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
        softWrap = softWrap, maxLines = maxLines, minLines = minLines, style = style
    )
}

private enum class AppPage { Splash, Home, Gallery, Settings, Pin }
private enum class MainTab { Home, Gallery, Settings }
private enum class PinMode { Unlock, SetPin, ConfirmPin }
private var requestAppUnlock by mutableStateOf(false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        setContent { ShadowCamApp() }
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            val preferences = ShadowCamStorage.preferences(this)
            if (preferences.getBoolean(ShadowCamStorage.KEY_PASSWORD_ENABLED, false) && PinSecurity.hasPin(preferences)) {
                requestAppUnlock = true
            }
        }
        super.onStop()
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
        showLocalizedToast(context, "تعذر بدء التسجيل: ${exception.localizedMessage ?: "تحقق من الأذونات"}", Toast.LENGTH_LONG)
    }
}

@Composable
private fun ShadowCamApp() {
    val context = LocalContext.current
    val preferences = remember(context) { ShadowCamStorage.preferences(context) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val savedPinExists = remember(preferences) { PinSecurity.hasPin(preferences) }
    val initiallyLocked = preferences.getBoolean(ShadowCamStorage.KEY_PASSWORD_ENABLED, false) && savedPinExists
    var page by remember { mutableStateOf(if (initiallyLocked) AppPage.Pin else AppPage.Splash) }
    var selectedTab by remember { mutableStateOf(MainTab.Home) }
    val isRecording = CameraRecordingState.isRecording
    val elapsedSeconds = CameraRecordingState.elapsedSeconds
    var cameraIsBack by remember { mutableStateOf(preferences.getBoolean(ShadowCamStorage.KEY_CAMERA_BACK, true)) }
    var videoQuality by remember { mutableStateOf(preferences.getString(ShadowCamStorage.KEY_VIDEO_QUALITY, "1080p")?.takeIf { it in listOf("720p", "1080p", "4K") } ?: "1080p") }
    var audioEnabled by remember { mutableStateOf(preferences.getBoolean(ShadowCamStorage.KEY_AUDIO_ENABLED, true)) }
    var passwordEnabled by remember { mutableStateOf(initiallyLocked) }
    var nightMode by remember { mutableStateOf(preferences.getBoolean(ShadowCamStorage.KEY_NIGHT_MODE, true)) }
    var pin by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var pinMode by remember { mutableStateOf(if (initiallyLocked) PinMode.Unlock else PinMode.SetPin) }
    var pinMessage by remember { mutableStateOf<String?>(null) }
    var pinSubmitting by remember { mutableStateOf(false) }
    var appLanguage by remember { mutableStateOf(preferences.getString(ShadowCamStorage.KEY_LANGUAGE, "ar")?.takeIf { it in listOf("ar", "en") } ?: "ar") }
    var storageRoot by remember { mutableStateOf(ShadowCamStorage.selectedPublicRoot(context)) }
    var hideFromGallery by remember { mutableStateOf(preferences.getBoolean(ShadowCamStorage.KEY_HIDE_FROM_GALLERY, false)) }
    var galleryRefreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(requestAppUnlock) {
        if (requestAppUnlock && passwordEnabled && PinSecurity.hasPin(preferences)) {
            pinMode = PinMode.Unlock
            pin = ""
            pinMessage = null
            page = AppPage.Pin
            requestAppUnlock = false
        }
    }

    LaunchedEffect(nightMode, appLanguage, videoQuality, audioEnabled, cameraIsBack) {
        preferences.edit()
            .putBoolean(ShadowCamStorage.KEY_NIGHT_MODE, nightMode)
            .putString(ShadowCamStorage.KEY_LANGUAGE, appLanguage)
            .putString(ShadowCamStorage.KEY_VIDEO_QUALITY, videoQuality)
            .putBoolean(ShadowCamStorage.KEY_AUDIO_ENABLED, audioEnabled)
            .putBoolean(ShadowCamStorage.KEY_CAMERA_BACK, cameraIsBack)
            .apply()
        currentAppLanguage = appLanguage
        applyPalette(nightMode)
    }

    fun setHideFromGallery(enabled: Boolean) {
        if (isRecording) {
            showLocalizedToast(context, "أوقف التسجيل أولًا لتغيير إعداد الإخفاء.", Toast.LENGTH_LONG)
            return
        }
        scope.launch {
            val changed = withContext(Dispatchers.IO) {
                if (enabled) ShadowCamStorage.movePublicVideosToPrivate(context)
                else ShadowCamStorage.movePrivateVideosToPublic(context, storageRoot)
            }
            if (changed) {
                hideFromGallery = enabled
                preferences.edit().putBoolean(ShadowCamStorage.KEY_HIDE_FROM_GALLERY, enabled).apply()
                galleryRefreshKey++
            } else {
                showLocalizedToast(context, "تعذر نقل بعض الفيديوهات؛ لم يتغير إعداد الإخفاء.", Toast.LENGTH_LONG)
            }
        }
    }

    fun selectStorageRoot(root: String) {
        if (isRecording) {
            showLocalizedToast(context, "أوقف التسجيل أولًا لتغيير موقع التخزين.", Toast.LENGTH_LONG)
            return
        }
        storageRoot = root
        preferences.edit().putString(ShadowCamStorage.KEY_PUBLIC_ROOT, root).apply()
    }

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
            showLocalizedToast(context, message, Toast.LENGTH_LONG)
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

    fun submitPin(value: String) {
        when (pinMode) {
            PinMode.SetPin -> {
                firstPin = value
                pinMode = PinMode.ConfirmPin
                pinMessage = null
            }
            PinMode.ConfirmPin -> {
                if (value != firstPin) {
                    firstPin = ""
                    pinMode = PinMode.SetPin
                    pinMessage = "الرمزان غير متطابقين. ابدأ من جديد."
                } else {
                    pinSubmitting = true
                    scope.launch {
                        withContext(Dispatchers.IO) { PinSecurity.savePin(preferences, value) }
                        preferences.edit().putBoolean(ShadowCamStorage.KEY_PASSWORD_ENABLED, true).apply()
                        passwordEnabled = true
                        pinSubmitting = false
                        pinMessage = null
                        page = AppPage.Settings
                        selectedTab = MainTab.Settings
                    }
                }
            }
            PinMode.Unlock -> {
                pinSubmitting = true
                scope.launch {
                    val valid = withContext(Dispatchers.IO) { PinSecurity.verifyPin(preferences, value) }
                    pinSubmitting = false
                    pinMessage = if (valid) null else "الرمز غير صحيح. حاول مرة أخرى."
                    if (valid) {
                        page = AppPage.Home
                        selectedTab = MainTab.Home
                    }
                }
            }
        }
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

    ShadowCamTheme(darkTheme = nightMode) {
        CompositionLocalProvider(LocalLayoutDirection provides if (appLanguage == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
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
                        storageLocation = if (hideFromGallery) "يحفظ الفيديو في مساحة ShadowCam المخفية" else "يحفظ الفيديو في $storageRoot/ShadowCam",
                        onRecord = {
                            if (isRecording) requestRecordingStop() else requestRecordingStart()
                        },
                        onCamera = {
                            if (isRecording) showLocalizedToast(context, "أوقف التسجيل أولًا لتغيير الكاميرا.")
                            else cameraIsBack = !cameraIsBack
                        },
                        onQuality = {
                            if (isRecording) showLocalizedToast(context, "أوقف التسجيل أولًا لتغيير الجودة.")
                            else videoQuality = listOf("720p", "1080p", "4K")[(listOf("720p", "1080p", "4K").indexOf(videoQuality) + 1) % 3]
                        },
                        onAudio = {
                            if (isRecording) showLocalizedToast(context, "أوقف التسجيل أولًا لتغيير إعداد الصوت.")
                            else audioEnabled = !audioEnabled
                        },
                        onSettings = { page = AppPage.Settings; selectedTab = MainTab.Settings }
                    )
                    AppPage.Gallery -> GalleryScreen(
                        onTab = goToTab,
                        refreshKey = galleryRefreshKey
                    )
                    AppPage.Settings -> SettingsScreen(
                        onTab = goToTab,
                        videoQuality = videoQuality,
                        onQuality = { if (!isRecording) videoQuality = it else showLocalizedToast(context, "أوقف التسجيل أولًا لتغيير الجودة.") },
                        audioEnabled = audioEnabled,
                        onAudio = { if (!isRecording) audioEnabled = it else showLocalizedToast(context, "أوقف التسجيل أولًا لتغيير إعداد الصوت.") },
                        cameraIsBack = cameraIsBack,
                        onCamera = { if (!isRecording) cameraIsBack = it else showLocalizedToast(context, "أوقف التسجيل أولًا لتغيير الكاميرا.") },
                        passwordEnabled = passwordEnabled,
                        onPassword = { enabled ->
                            if (!enabled) {
                                passwordEnabled = false
                                preferences.edit().putBoolean(ShadowCamStorage.KEY_PASSWORD_ENABLED, false).apply()
                            } else if (PinSecurity.hasPin(preferences)) {
                                passwordEnabled = true
                                preferences.edit().putBoolean(ShadowCamStorage.KEY_PASSWORD_ENABLED, true).apply()
                            } else {
                                pinMode = PinMode.SetPin
                                pin = ""
                                firstPin = ""
                                pinMessage = null
                                page = AppPage.Pin
                            }
                        },
                        onChangePin = { currentPin, newPin ->
                            val valid = PinSecurity.verifyPin(preferences, currentPin)
                            if (valid) {
                                PinSecurity.savePin(preferences, newPin)
                                showLocalizedToast(context, "تم تغيير كلمة السر بنجاح")
                                true
                            } else {
                                false
                            }
                        },
                        nightMode = nightMode,
                        onNightMode = { nightMode = it },
                        appLanguage = appLanguage,
                        storageRoot = storageRoot,
                        hideFromGallery = hideFromGallery,
                        onStorageRoot = ::selectStorageRoot,
                        onHideFromGallery = ::setHideFromGallery,
                        onLanguageChange = { language ->
                            appLanguage = language
                            currentAppLanguage = language
                            preferences.edit().putString(ShadowCamStorage.KEY_LANGUAGE, language).apply()
                            if (Build.VERSION.SDK_INT >= 33) {
                                context.getSystemService(android.app.LocaleManager::class.java).applicationLocales = android.os.LocaleList.forLanguageTags(language)
                            }
                        }
                    )
                    AppPage.Pin -> PinScreen(
                        pin = pin,
                        mode = pinMode,
                        message = pinMessage,
                        enabled = !pinSubmitting,
                        onDigit = { digit ->
                            if (!pinSubmitting && pin.length < 4) {
                                val completedPin = pin + digit
                                pin = completedPin
                                if (completedPin.length == 4) {
                                    pin = ""
                                    submitPin(completedPin)
                                }
                            }
                        },
                        onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                        onBack = if (pinMode == PinMode.Unlock) null else {
                            { pin = ""; pinMessage = null; page = AppPage.Settings; selectedTab = MainTab.Settings }
                        }
                    )
                }
                if (page == AppPage.Home || page == AppPage.Gallery || page == AppPage.Settings) {
                    BottomNavigation(
                        selected = selectedTab,
                        onSelect = goToTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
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
    storageLocation: String,
    onRecord: () -> Unit,
    onCamera: () -> Unit,
    onQuality: () -> Unit,
    onAudio: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 18.dp, vertical = 12.dp).padding(bottom = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.Filled.Settings, "الإعدادات", onSettings)
            Spacer(Modifier.weight(1f))
            BrandName(25)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(40.dp))
        }
        Spacer(Modifier.height(10.dp))
        AnimatedVisibility(visible = isRecording) {
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF211014)).border(1.dp, DeepRed.copy(alpha = 0.8f), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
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
                Text(storageLocation, color = Muted, fontSize = 11.sp)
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
        modifier = modifier.height(98.dp).clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(RaisedBlack, CardBlack))).border(1.dp, Hairline, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 5.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(icon, contentDescription = null, tint = White, modifier = Modifier.size(25.dp))
        Text(title, color = White, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
        Text(value, color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun GalleryScreen(onTab: (MainTab) -> Unit, refreshKey: Int) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var videos by remember { mutableStateOf(emptyList<RecordedVideo>()) }
    var deleteTarget by remember { mutableStateOf<RecordedVideo?>(null) }
    var renameTarget by remember { mutableStateOf<RecordedVideo?>(null) }
    var renameValue by remember { mutableStateOf("") }
    LaunchedEffect(refreshKey) {
        videos = withContext(Dispatchers.IO) { ShadowCamStorage.loadVideos(context) }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader("المعرض", onBack = { onTab(MainTab.Home) }, trailing = null)
        if (videos.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(bottom = 84.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.PhotoLibrary, null, tint = Muted, modifier = Modifier.size(45.dp))
                Spacer(Modifier.height(12.dp))
                Text("لا توجد فيديوهات بعد", color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text("ابدأ التسجيل وستظهر مقاطع ShadowCam هنا.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 102.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                videos.forEach { video ->
                    VideoCard(
                        video = video,
                        onPlay = {
                            try {
                                val uri = ShadowCamStorage.playableUri(context, video)
                                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(viewIntent, localized("تشغيل الفيديو")))
                            } catch (_: Exception) {
                                showLocalizedToast(context, "تعذر فتح هذا الفيديو. تأكد من وجود مشغل فيديو.", Toast.LENGTH_LONG)
                            }
                        },
                        onShare = {
                            try {
                                val uri = ShadowCamStorage.playableUri(context, video)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    clipData = ClipData.newUri(context.contentResolver, video.displayName, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, localized("مشاركة")))
                            } catch (_: Exception) {
                                showLocalizedToast(context, "تعذرت مشاركة هذا الفيديو.", Toast.LENGTH_LONG)
                            }
                        },
                        onRename = {
                            renameValue = video.displayName.removePrefix("ShadowCam_").removeSuffix(".mp4")
                            renameTarget = video
                        },
                        onDelete = { deleteTarget = video }
                    )
                }
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = "حذف الفيديو",
            message = "هل تريد حذف هذا الفيديو نهائيًا؟",
            confirmLabel = "حذف",
            destructive = true,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    val deleted = withContext(Dispatchers.IO) { ShadowCamStorage.deleteVideo(context, target) }
                    if (deleted) videos = withContext(Dispatchers.IO) { ShadowCamStorage.loadVideos(context) }
                    else showLocalizedToast(context, "تعذر حذف الفيديو.", Toast.LENGTH_LONG)
                }
            }
        )
    }
    renameTarget?.let { target ->
        RenameVideoDialog(
            value = renameValue,
            onValueChange = { renameValue = it },
            onDismiss = { renameTarget = null },
            onConfirm = {
                val requestedName = renameValue
                renameTarget = null
                scope.launch {
                    val renamed = withContext(Dispatchers.IO) { ShadowCamStorage.renameVideo(context, target, requestedName) }
                    if (renamed) videos = withContext(Dispatchers.IO) { ShadowCamStorage.loadVideos(context) }
                    else showLocalizedToast(context, "تعذرت إعادة تسمية الفيديو. اختر اسمًا صالحًا وجديدًا.", Toast.LENGTH_LONG)
                }
            }
        )
    }
}

@Composable
private fun VideoCard(video: RecordedVideo, onPlay: () -> Unit, onShare: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    val dateLocale = if (currentAppLanguage == "en") Locale.ENGLISH else Locale("ar")
    val date = remember(video.modifiedMillis, dateLocale) {
        SimpleDateFormat("yyyy/MM/dd  ·  HH:mm", dateLocale).format(Date(video.modifiedMillis))
    }
    val durationSeconds = (video.durationMillis / 1_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val sizeMb = video.sizeBytes / (1024.0 * 1024.0)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardBlack).border(1.dp, Hairline, RoundedCornerShape(18.dp)).clickable(onClick = onPlay).padding(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VideoThumbnail(video, Modifier.width(118.dp).height(94.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(video.displayName.removePrefix("ShadowCam_").removeSuffix(".mp4"), color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(date, color = Muted, fontSize = 10.sp, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AccessTime, null, tint = Muted, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(formatTime(durationSeconds), color = White, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Storage, null, tint = Muted, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(String.format(Locale.US, "%.1f MB", sizeMb), color = White, fontSize = 12.sp)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SmallActionIcon(Icons.Filled.Share, "مشاركة", onShare)
            SmallActionIcon(Icons.Filled.Edit, "إعادة تسمية", onRename)
            SmallActionIcon(Icons.Filled.Delete, "حذف", onDelete, tint = NeonRed)
        }
    }
}

@Composable
private fun SmallActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = White
) {
    Box(Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = localized(label), tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(RaisedBlack).border(1.dp, Hairline, RoundedCornerShape(22.dp)).padding(20.dp)) {
            Text(title, color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            Text(message, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton("إلغاء", primary = false, modifier = Modifier.weight(1f), onClick = onDismiss)
                DialogButton(confirmLabel, primary = true, destructive = destructive, modifier = Modifier.weight(1f), onClick = onConfirm)
            }
        }
    }
}

@Composable
private fun RenameVideoDialog(value: String, onValueChange: (String) -> Unit, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(RaisedBlack).border(1.dp, Hairline, RoundedCornerShape(22.dp)).padding(20.dp)) {
            Text("إعادة تسمية الفيديو", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBlack).border(1.dp, Hairline, RoundedCornerShape(12.dp)).padding(13.dp)) {
                if (value.isEmpty()) Text("اسم الفيديو", color = Muted, fontSize = 14.sp)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(color = White, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(NeonRed),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton("إلغاء", primary = false, modifier = Modifier.weight(1f), onClick = onDismiss)
                DialogButton("حفظ", primary = true, modifier = Modifier.weight(1f), onClick = onConfirm)
            }
        }
    }
}

@Composable
private fun DialogButton(label: String, primary: Boolean, modifier: Modifier = Modifier, destructive: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier.height(42.dp).clip(CircleShape)
            .background(if (primary) (if (destructive) Brush.horizontalGradient(listOf(Color(0xFFFF3939), Color(0xFFD50000))) else Brush.horizontalGradient(listOf(Color(0xFFFF3939), Color(0xFFD50000)))) else Brush.horizontalGradient(listOf(CardBlack, RaisedBlack)))
            .border(1.dp, if (primary) NeonRed else Hairline, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun VideoThumbnail(video: RecordedVideo, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(video.uri, video.modifiedMillis) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(video.uri, video.modifiedMillis) {
        bitmap = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                val file = video.privateFile
                if (file != null) retriever.setDataSource(file.absolutePath)
                else retriever.setDataSource(context, video.uri)
                retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Exception) {
                null
            } finally {
                retriever.release()
            }
        }
    }
    Box(modifier.clip(RoundedCornerShape(13.dp)).background(RaisedBlack), contentAlignment = Alignment.Center) {
        bitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = video.displayName, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Box(Modifier.size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.48f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PlayArrow, "تشغيل الفيديو", tint = Color.White, modifier = Modifier.size(25.dp))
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
    onChangePin: (currentPin: String, newPin: String) -> Boolean,
    nightMode: Boolean,
    onNightMode: (Boolean) -> Unit,
    appLanguage: String,
    storageRoot: String,
    hideFromGallery: Boolean,
    onStorageRoot: (String) -> Unit,
    onHideFromGallery: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit
) {
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showAboutUsDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var qualityExpanded by remember { mutableStateOf(false) }
    var cameraExpanded by remember { mutableStateOf(false) }
    var storageExpanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader("الإعدادات", onBack = { onTab(MainTab.Home) }, trailing = null)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp).padding(bottom = 102.dp)) {
            // Top Section: Switches / Toggles (App Lock last)
            SettingGroup { SettingToggle(Icons.Filled.Mic, "تسجيل الصوت", audioEnabled, onAudio) }
            SettingGroup { SettingToggle(Icons.Filled.PhotoLibrary, "إخفاء مجلد ShadowCam من معرض الصور", hideFromGallery, onHideFromGallery) }
            SettingGroup { SettingToggle(Icons.Filled.DarkMode, "الوضع الليلي", nightMode, onNightMode) }
            SettingGroup { SettingToggle(Icons.Filled.Lock, "قفل التطبيق بكلمة سر", passwordEnabled, onPassword) }

            // Change PIN Card (First Card if password enabled)
            if (passwordEnabled) {
                SettingGroup {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { showChangePinDialog = true }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Lock, null, tint = White, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(14.dp))
                        Text("تغيير كلمة السر", color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(25.dp))
                    }
                }
            }

            // Bottom Section: Expandable Cards & Details
            ExpandableSettingCard(Icons.Filled.Videocam, "جودة الفيديو", videoQuality, qualityExpanded, { qualityExpanded = !qualityExpanded }) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("720p", "1080p", "4K").forEach { quality ->
                        SelectPill(quality, selected = videoQuality == quality, onClick = { onQuality(quality) }, modifier = Modifier.weight(1f))
                    }
                }
            }
            ExpandableSettingCard(Icons.Filled.CameraAlt, "الكاميرا الافتراضية", if (cameraIsBack) "خلفية" else "أمامية", cameraExpanded, { cameraExpanded = !cameraExpanded }) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectPill("أمامية", selected = !cameraIsBack, onClick = { onCamera(false) }, modifier = Modifier.weight(1f))
                    SelectPill("خلفية", selected = cameraIsBack, onClick = { onCamera(true) }, modifier = Modifier.weight(1f))
                }
            }
            ExpandableSettingCard(Icons.Filled.Storage, "موقع التخزين", if (storageRoot == Environment.DIRECTORY_DCIM) "DCIM" else "Movies", storageExpanded, { storageExpanded = !storageExpanded }) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectPill("Movies", selected = storageRoot == Environment.DIRECTORY_MOVIES, onClick = { onStorageRoot(Environment.DIRECTORY_MOVIES) }, modifier = Modifier.weight(1f))
                    SelectPill("DCIM", selected = storageRoot == Environment.DIRECTORY_DCIM, onClick = { onStorageRoot(Environment.DIRECTORY_DCIM) }, modifier = Modifier.weight(1f))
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
                    Text(if (appLanguage == "en") "English" else "العربية", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(25.dp))
                }
            }
            SettingGroup {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { showAboutUsDialog = true }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Info, null, tint = White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("نظرة عنا", color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(25.dp))
                }
            }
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
    if (showAboutUsDialog) {
        AboutUsDialog(onDismiss = { showAboutUsDialog = false })
    }
    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onConfirm = { curr, newP, _ -> onChangePin(curr, newP) }
        )
    }
}

@Composable
private fun ExpandableSettingCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 1.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onToggle)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(summary, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.width(5.dp))
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "إخفاء الخيارات" else "إظهار الخيارات",
                tint = Muted,
                modifier = Modifier.size(25.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.fillMaxWidth().padding(start = 36.dp, bottom = 10.dp)) {
                content()
            }
        }
        androidx.compose.material3.HorizontalDivider(color = Hairline.copy(alpha = 0.72f), thickness = 1.dp)
    }
}

@Composable
private fun LanguagePickerDialog(selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(RaisedBlack)
                .border(1.dp, Hairline, RoundedCornerShape(24.dp)).padding(20.dp)
        ) {
            Text("لغة التطبيق", color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("اختر اللغة المفضلة", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            listOf("ar" to "العربية", "en" to "English").forEach { (code, label) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if (selected == code) Color(0x22FF0000) else Color.Transparent)
                        .clickable { onSelect(code) }.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, color = White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    if (selected == code) Icon(Icons.Filled.Check, null, tint = NeonRed, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onConfirm: (currentPin: String, newPin: String, confirmPin: String) -> Boolean
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(RaisedBlack)
                .border(1.dp, Hairline, RoundedCornerShape(24.dp)).padding(20.dp)
        ) {
            Text("تغيير كلمة السر", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            PinInputField(label = "كلمة المرور الحالية", value = currentPin, onValueChange = { if (it.length <= 4) currentPin = it })
            Spacer(Modifier.height(10.dp))
            PinInputField(label = "كلمة المرور الجديدة", value = newPin, onValueChange = { if (it.length <= 4) newPin = it })
            Spacer(Modifier.height(10.dp))
            PinInputField(label = "تأكيد كلمة المرور الجديدة", value = confirmPin, onValueChange = { if (it.length <= 4) confirmPin = it })
            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(errorMessage!!, color = NeonRed, fontSize = 12.sp)
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton("إلغاء", primary = false, modifier = Modifier.weight(1f), onClick = onDismiss)
                DialogButton("حفظ", primary = true, modifier = Modifier.weight(1f), onClick = {
                    if (currentPin.length < 4) {
                        errorMessage = "كلمة المرور الحالية غير مكتملة."
                    } else if (newPin.length < 4) {
                        errorMessage = "رمز المرور يجب أن يتكون من 4 أرقام."
                    } else if (newPin != confirmPin) {
                        errorMessage = "الرمزان غير متطابقين."
                    } else {
                        val success = onConfirm(currentPin, newPin, confirmPin)
                        if (success) {
                            onDismiss()
                        } else {
                            errorMessage = "الرمز الحالي غير صحيح."
                        }
                    }
                })
            }
        }
    }
}

@Composable
private fun PinInputField(label: String, value: String, onValueChange: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = Muted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBlack)
                .border(1.dp, Hairline, RoundedCornerShape(12.dp)).padding(horizontal = 13.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = { newValue -> if (newValue.all { it.isDigit() }) onValueChange(newValue) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                textStyle = TextStyle(color = White, fontSize = 16.sp, letterSpacing = 3.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(NeonRed),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AboutUsDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(RaisedBlack)
                .border(1.dp, Hairline, RoundedCornerShape(24.dp)).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EyeMark(Modifier.size(68.dp))
            Spacer(Modifier.height(12.dp))
            BrandName(24)
            Spacer(Modifier.height(4.dp))
            Text("v1.0.0", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Text(
                "تطبيق احترافي لتصوير الفيديو في الخلفية بقدرات مخصصة وحماية عالية.",
                color = Muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(18.dp))
            androidx.compose.material3.HorizontalDivider(color = Hairline, thickness = 1.dp)
            Spacer(Modifier.height(14.dp))
            Text("المطور", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text("م/ محمد المدي", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("MOHAMMED AL-MADDI", color = NeonRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
            Spacer(Modifier.height(20.dp))
            DialogButton("إغلاق", primary = true, modifier = Modifier.fillMaxWidth(), onClick = onDismiss)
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
            .background(if (selected) Brush.horizontalGradient(listOf(Color(0xFFFF3939), Color(0xFFD50000))) else Brush.horizontalGradient(listOf(RaisedBlack, CardBlack)))
            .border(1.dp, if (selected) NeonRed else Hairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = White, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun PinScreen(pin: String, mode: PinMode, message: String?, enabled: Boolean, onDigit: (String) -> Unit, onDelete: () -> Unit, onBack: (() -> Unit)?) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) RoundIconButton(Icons.Filled.ArrowBack, "رجوع", onBack)
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.weight(0.7f))
        EyeMark(Modifier.size(84.dp))
        Spacer(Modifier.height(16.dp))
        BrandName(25)
        Spacer(Modifier.height(20.dp))
        Text(
            when (mode) {
                PinMode.Unlock -> "أدخل رمز المرور"
                PinMode.SetPin -> "أنشئ رمز مرور"
                PinMode.ConfirmPin -> "أكد رمز المرور"
            },
            color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            when (mode) {
                PinMode.Unlock -> "أدخل رمز المرور للوصول إلى التطبيق."
                PinMode.SetPin -> "اختر رمزًا من أربعة أرقام لحماية التطبيق."
                PinMode.ConfirmPin -> "أدخل الرمز نفسه مرة أخرى للتأكيد."
            },
            color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { index ->
                Box(Modifier.size(13.dp).clip(CircleShape).background(if (index < pin.length) NeonRed else Color.Transparent).border(1.5.dp, if (index < pin.length) NeonRed else Color(0xFF6A6A6D), CircleShape))
            }
        }
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(message, color = NeonRed, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(30.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(19.dp)) {
                    row.forEach { digit -> PinKey(digit, enabled) { onDigit(digit) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(19.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(66.dp))
                PinKey("0", enabled) { onDigit("0") }
                Box(Modifier.size(66.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onDelete), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Delete, "حذف رقم", tint = Muted, modifier = Modifier.size(23.dp))
                }
            }
        }
        Spacer(Modifier.weight(0.9f))
    }
}

@Composable
private fun PinKey(digit: String, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(66.dp).clip(CircleShape).background(CardBlack).border(1.dp, Hairline, CircleShape).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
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
        modifier.fillMaxWidth().height(74.dp).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(RaisedBlack, NearBlack)))
            .border(1.dp, Hairline.copy(alpha = 0.95f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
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
        modifier.clip(CircleShape).clickable(onClick = onClick).padding(vertical = 5.dp),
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
    Box(Modifier.size(size).clip(CircleShape).background(RaisedBlack).border(1.dp, Hairline, CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

private fun formatTime(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

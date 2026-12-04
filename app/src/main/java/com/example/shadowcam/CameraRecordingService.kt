package com.example.shadowcam

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import android.os.Environment
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import java.text.SimpleDateFormat
import java.io.File
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Compose-visible state shared between the recording service and the activity. */
object CameraRecordingState {
    var isRecording by mutableStateOf(false)
    var elapsedSeconds by mutableIntStateOf(0)
    var errorMessage by mutableStateOf<String?>(null)
    var lastSavedVideo by mutableStateOf<Uri?>(null)
}

/** Connects the in-app PreviewView to the Preview use case owned by the foreground service. */
object CameraPreviewBridge {
    @Volatile
    private var previewUseCase: Preview? = null

    @Volatile
    private var surfaceProvider: Preview.SurfaceProvider? = null

    fun attachSurfaceProvider(provider: Preview.SurfaceProvider) {
        surfaceProvider = provider
        previewUseCase?.setSurfaceProvider(provider)
    }

    fun detachSurfaceProvider(provider: Preview.SurfaceProvider) {
        if (surfaceProvider === provider) {
            surfaceProvider = null
            previewUseCase?.setSurfaceProvider(null)
        }
    }

    fun publishPreview(preview: Preview) {
        previewUseCase = preview
        preview.setSurfaceProvider(surfaceProvider)
    }

    fun clearPreview() {
        previewUseCase?.setSurfaceProvider(null)
        previewUseCase = null
    }
}

class CameraRecordingService : LifecycleService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var cameraProvider: ProcessCameraProvider? = null
    private var recording: Recording? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var startedAtMillis = 0L
    private var isStarting = false
    private var stopRequested = false
    private var audioEnabled = true
    private var hideFromGallery = false
    private var publicStorageRoot = Environment.DIRECTORY_MOVIES

    private val timer = object : Runnable {
        override fun run() {
            if (!CameraRecordingState.isRecording) return
            CameraRecordingState.elapsedSeconds = ((System.currentTimeMillis() - startedAtMillis) / 1_000L).toInt()
            updateNotification()
            mainHandler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun appIsEnglish(): Boolean =
        ShadowCamStorage.preferences(this).getString(ShadowCamStorage.KEY_LANGUAGE, "ar") == "en"

    private fun localizedServiceText(arabic: String, english: String): String =
        if (appIsEnglish()) english else arabic

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> startCapture(intent)
            ACTION_STOP -> stopCapture()
        }
        return START_NOT_STICKY
    }

    private fun startCapture(intent: Intent) {
        if (isStarting || recording != null || CameraRecordingState.isRecording) return
        isStarting = true
        stopRequested = false
        audioEnabled = intent.getBooleanExtra(EXTRA_AUDIO, true)
        val lensFacing = intent.getIntExtra(EXTRA_LENS_FACING, CameraSelector.LENS_FACING_BACK)
        val quality = intent.getStringExtra(EXTRA_QUALITY) ?: "1080p"
        val preferences = ShadowCamStorage.preferences(this)
        hideFromGallery = preferences.getBoolean(ShadowCamStorage.KEY_HIDE_FROM_GALLERY, false)
        publicStorageRoot = ShadowCamStorage.selectedPublicRoot(this)

        val audioGranted = !audioEnabled || ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val cameraGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (!cameraGranted || !audioGranted) {
            failAndStop("يلزم منح إذن الكاميرا" + if (!audioGranted) " والميكروفون" else "")
            return
        }

        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                var serviceTypes = ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                if (audioEnabled) serviceTypes = serviceTypes or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceTypes)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (securityException: SecurityException) {
            failAndStop("تعذر بدء خدمة التسجيل. تحقق من الأذونات وإعدادات الإشعارات.")
            return
        }

        CameraRecordingState.errorMessage = null
        CameraRecordingState.lastSavedVideo = null
        acquireWakeLock()
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                val preview = Preview.Builder().build()
                CameraPreviewBridge.publishPreview(preview)
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                val recorder = Recorder.Builder().setQualitySelector(qualitySelector(quality)).build()
                val capture = VideoCapture.withOutput(recorder)
                provider.unbindAll()
                provider.bindToLifecycle(this, selector, preview, capture)
                beginRecording(capture)
            } catch (exception: Exception) {
                failAndStop("تعذر تشغيل الكاميرا: ${exception.localizedMessage ?: "تحقق من توفر الكاميرا"}")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun beginRecording(capture: VideoCapture<Recorder>) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "ShadowCam_$timestamp.mp4"
        val pending = if (hideFromGallery) {
            val directory = ShadowCamStorage.privateVideoDirectory(this)
            if (!directory.exists() && !directory.mkdirs()) throw IllegalStateException("Cannot create private video folder")
            capture.output.prepareRecording(this, FileOutputOptions.Builder(File(directory, fileName)).build())
        } else {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "$publicStorageRoot/ShadowCam/")
                } else {
                    val legacyDirectory = Environment.getExternalStoragePublicDirectory("$publicStorageRoot/ShadowCam")
                    if (!legacyDirectory.exists() && !legacyDirectory.mkdirs()) {
                        throw IllegalStateException("Cannot create public video folder")
                    }
                    @Suppress("DEPRECATION")
                    put(MediaStore.Video.Media.DATA, File(legacyDirectory, fileName).absolutePath)
                }
            }
            val output = MediaStoreOutputOptions.Builder(
                contentResolver,
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            ).setContentValues(values).build()
            capture.output.prepareRecording(this, output)
        }
        var activePending = pending
        if (audioEnabled) activePending = activePending.withAudioEnabled()
        recording = activePending.start(ContextCompat.getMainExecutor(this)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    isStarting = false
                    if (stopRequested) {
                        recording?.stop()
                    } else {
                        startedAtMillis = System.currentTimeMillis()
                        CameraRecordingState.elapsedSeconds = 0
                        CameraRecordingState.isRecording = true
                        mainHandler.removeCallbacks(timer)
                        mainHandler.postDelayed(timer, 1_000L)
                        updateNotification()
                    }
                }
                is VideoRecordEvent.Finalize -> {
                    val savedUri = event.outputResults.outputUri
                    recording = null
                    if (event.hasError()) {
                        val reason = localizedServiceText("فشل حفظ الفيديو (رمز ${event.error})", "Video save failed (code ${event.error})")
                        CameraRecordingState.errorMessage = reason
                        Toast.makeText(this, reason, Toast.LENGTH_LONG).show()
                    } else {
                        CameraRecordingState.lastSavedVideo = savedUri
                        val folderName = if (hideFromGallery) localizedServiceText("مساحة ShadowCam المخفية", "ShadowCam private storage") else "$publicStorageRoot/ShadowCam"
                        val savedMessage = localizedServiceText("تم حفظ الفيديو في $folderName", "Video saved to $folderName")
                        Toast.makeText(this, savedMessage, Toast.LENGTH_LONG).show()
                    }
                    finishService()
                }
                else -> Unit
            }
        }
        if (stopRequested) recording?.stop()
    }

    private fun qualitySelector(name: String): QualitySelector = when (name) {
        "720p" -> QualitySelector.from(
            Quality.HD,
            FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
        )
        "4K" -> QualitySelector.from(
            Quality.UHD,
            FallbackStrategy.lowerQualityOrHigherThan(Quality.FHD)
        )
        else -> QualitySelector.from(
            Quality.FHD,
            FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)
        )
    }

    private fun stopCapture() {
        val activeRecording = recording
        if (activeRecording != null) {
            activeRecording.stop()
        } else if (isStarting) {
            stopRequested = true
        } else {
            finishService()
        }
    }

    private fun failAndStop(message: String) {
        val displayMessage = if (appIsEnglish()) when {
            message.startsWith("يلزم منح إذن الكاميرا") -> "Camera permission is required" + if (audioEnabled) " along with microphone permission." else "."
            message.startsWith("تعذر بدء خدمة التسجيل") -> "Could not start recording service. Check permissions and notification settings."
            message.startsWith("تعذر تشغيل الكاميرا:") -> "Could not start camera: ${message.substringAfter("تعذر تشغيل الكاميرا:").trim()}"
            else -> message
        } else message
        isStarting = false
        CameraRecordingState.errorMessage = displayMessage
        CameraRecordingState.isRecording = false
        Toast.makeText(this, displayMessage, Toast.LENGTH_LONG).show()
        finishService()
    }

    private fun finishService() {
        isStarting = false
        mainHandler.removeCallbacks(timer)
        CameraRecordingState.isRecording = false
        CameraRecordingState.elapsedSeconds = 0
        CameraPreviewBridge.clearPreview()
        cameraProvider?.unbindAll()
        cameraProvider = null
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ShadowCam:CameraRecording").apply {
            setReferenceCounted(false)
            acquire(6 * 60 * 60 * 1_000L)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                localizedServiceText("تسجيل ShadowCam", "ShadowCam recording"),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = localizedServiceText("إشعار واضح أثناء تسجيل الفيديو بالكاميرا", "A visible notification while recording video")
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, CameraRecordingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_recording)
            .setContentTitle(localizedServiceText("ShadowCam — التسجيل نشط", "ShadowCam — recording active"))
            .setContentText(localizedServiceText("التصوير مستمر. اضغط لإيقاف التسجيل.", "Recording is ongoing. Tap to stop."))
            .setContentIntent(openApp)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setWhen(if (startedAtMillis > 0L) startedAtMillis else System.currentTimeMillis())
            .setUsesChronometer(true)
            .addAction(R.drawable.ic_stat_recording, localizedServiceText("إيقاف التسجيل", "Stop recording"), stopIntent)
            .build()
    }

    private fun updateNotification() {
        if (CameraRecordingState.isRecording || isStarting) {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification())
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(timer)
        CameraPreviewBridge.clearPreview()
        cameraProvider?.unbindAll()
        cameraProvider = null
        CameraRecordingState.isRecording = false
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? {
        return super.onBind(intent)
    }

    companion object {
        const val ACTION_START = "com.example.shadowcam.action.START_RECORDING"
        const val ACTION_STOP = "com.example.shadowcam.action.STOP_RECORDING"
        const val EXTRA_AUDIO = "extra_audio"
        const val EXTRA_LENS_FACING = "extra_lens_facing"
        const val EXTRA_QUALITY = "extra_quality"
        private const val CHANNEL_ID = "shadowcam_recording"
        private const val NOTIFICATION_ID = 731
    }
}

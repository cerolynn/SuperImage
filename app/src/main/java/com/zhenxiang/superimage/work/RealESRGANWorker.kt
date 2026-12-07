package com.zhenxiang.superimage.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.*
import com.zhenxiang.realesrgan.InterpreterError
import com.zhenxiang.realesrgan.JNIProgressTracker
import com.zhenxiang.realesrgan.RealESRGAN
import com.zhenxiang.realesrgan.UpscalingModel
import com.zhenxiang.superimage.MainActivity
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.home.CerolynnPrefsRepository
import com.zhenxiang.superimage.home.CerolynnProgressLock
import com.zhenxiang.superimage.shared.model.DataResult
import com.zhenxiang.superimage.shared.model.OutputFormat
import com.zhenxiang.superimage.utils.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class RealESRGANWorker(
    context: Context,
    params: WorkerParameters
): CoroutineWorker(context, params) {

    private val realESRGAN = RealESRGAN()
    private val notificationManager = NotificationManagerCompat.from(context)
    private val notificationPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    private val progressNotificationBuilder = NotificationCompat.Builder(applicationContext, PROGRESS_NOTIFICATION_CHANNEL_ID)

    private val inputImageTempFile = params.inputData.getString(INPUT_IMAGE_TEMP_FILE_NAME_PARAM)?.let {
        RealESRGANWorkerManager.getTempFile(context, it)
    }
    private val inputImageName = params.inputData.getString(INPUT_IMAGE_NAME_PARAM) ?: throw IllegalArgumentException(
        "INPUT_IMAGE_NAME_PARAM must not be null"
    )
    private val outputFormat = params.inputData.getString(OUTPUT_IMAGE_FORMAT_PARAM)?.let {
        OutputFormat.fromFormatName(it)
    } ?: throw IllegalArgumentException("Invalid OUTPUT_IMAGE_FORMAT_PARAM")
    private val upscalingModel = UpscalingModel.fromId(
        params.inputData.getInt(UPSCALING_MODEL_ID_PARAM, Int.MIN_VALUE)
    ) ?: throw IllegalArgumentException("Invalid UPSCALING_MODEL_ID_PARAM")

    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val startMillis = SystemClock.elapsedRealtime()
        val resultData = actualWork()
        val executionTime = SystemClock.elapsedRealtime() - startMillis

        if (!ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && notificationPermission) {
            notificationManager.notifyAutoId(buildResultNotification(resultData))
        }

        when (resultData) {
            is DataResult.Success -> Result.success(
                workDataOf(
                    OUTPUT_FILE_URI_PARAM to resultData.data.toString(),
                    OUTPUT_EXECUTION_TIME_PARAM to executionTime
                )
            )
            is DataResult.Error -> Result.failure(
                workDataOf(OUTPUT_ERROR_PARAM to resultData.error)
            )
            null -> Result.failure()
        }
    }

    private suspend fun CoroutineScope.actualWork(): DataResult<Uri, Int>? {
        val appSettings = CerolynnPrefsRepository.loadAppSettings(applicationContext)
        val rawBitmap = getInputBitmap() ?: return null
        val isBgRemover = CerolynnProgressLock.activeStatusVerb.value.contains("Menghapus latar", ignoreCase = true)

        setupProgressNotificationBuilder()
        setForeground(createForegroundInfo())

        if (isBgRemover) {
            updateProgress(JNIProgressTracker.Progress(35f, 1500L))
            val cutoutBitmap = removeBackgroundOffline(rawBitmap)
            if (cutoutBitmap !== rawBitmap) rawBitmap.recycle()
            updateProgress(JNIProgressTracker.Progress(95f, 200L))
            return saveOutputImage(cutoutBitmap, forcePng = true, suffixOverride = "_cutout")?.let {
                DataResult.Success(it)
            }
        }

        if (upscalingModel.scale < 2) {
            rawBitmap.recycle()
            return null
        }

        val maxSideLimit = when (appSettings.speedPreset) {
            0 -> 960
            1 -> 1440
            else -> 2400
        }
        val inputBitmap = limitBitmapSide(rawBitmap, maxSideLimit)
        if (inputBitmap !== rawBitmap) rawBitmap.recycle()

        val upscalingModelData = getUpscalingModelData() ?: run {
            inputBitmap.recycle()
            return null
        }

        val progressTracker = JNIProgressTracker()
        val progressUpdateJob = progressTracker.progressFlow.onEach {
            updateProgress(it)
        }.launchIn(this)

        val outputBitmap = Bitmap.createBitmap(
            inputBitmap.width * upscalingModel.scale,
            inputBitmap.height * upscalingModel.scale,
            Bitmap.Config.ARGB_8888
        )

        val result = realESRGAN.runUpscaling(
            progressTracker,
            this,
            upscalingModelData,
            upscalingModel.scale,
            inputBitmap,
            outputBitmap
        )
        progressUpdateJob.cancelAndJoin()
        inputBitmap.recycle()

        return if (result == 0) {
            saveOutputImage(outputBitmap)?.let { DataResult.Success(it) }
        } else {
            outputBitmap.recycle()
            DataResult.Error(result)
        }
    }
    private fun limitBitmapSide(src: Bitmap, maxSide: Int): Bitmap {
        val largest = max(src.width, src.height)
        if (largest <= maxSide) return src
        val ratio = maxSide.toFloat() / largest.toFloat()
        val targetW = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    private fun removeBackgroundOffline(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val samples = mutableListOf<Int>()
        val stepX = max(1, w / 16)
        val stepY = max(1, h / 16)
        for (x in 0 until w step stepX) {
            samples.add(pixels[x])
            samples.add(pixels[(h - 1) * w + x])
        }
        for (y in 0 until h step stepY) {
            samples.add(pixels[y * w])
            samples.add(pixels[y * w + (w - 1)])
        }

        var sumR = 0L; var sumG = 0L; var sumB = 0L
        for (c in samples) {
            sumR += Color.red(c)
            sumG += Color.green(c)
            sumB += Color.blue(c)
        }
        val count = max(1, samples.size)
        val bgR = (sumR / count).toInt()
        val bgG = (sumG / count).toInt()
        val bgB = (sumB / count).toInt()

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun colorDist(c: Int): Int {
            val dr = abs(Color.red(c) - bgR)
            val dg = abs(Color.green(c) - bgG)
            val db = abs(Color.blue(c) - bgB)
            return (dr + dg + db) / 3
        }

        fun tryEnqueue(idx: Int) {
            if (!visited[idx] && colorDist(pixels[idx]) < 46) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            tryEnqueue(x)
            tryEnqueue((h - 1) * w + x)
        }
        for (y in 0 until h) {
            tryEnqueue(y * w)
            tryEnqueue(y * w + (w - 1))
        }

        while (head < tail) {
            val curr = queue[head++]
            val cx = curr % w
            val cy = curr / w
            if (cx > 0) tryEnqueue(curr - 1)
            if (cx < w - 1) tryEnqueue(curr + 1)
            if (cy > 0) tryEnqueue(curr - w)
            if (cy < h - 1) tryEnqueue(curr + w)
        }

        for (i in pixels.indices) {
            if (visited[i]) {
                pixels[i] = Color.TRANSPARENT
            } else {
                val dist = colorDist(pixels[i])
                if (dist in 46..62) {
                    val alpha = (((dist - 46) / 16f) * 255f).roundToInt().coerceIn(0, 255)
                    val c = pixels[i]
                    pixels[i] = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
                }
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun openProgressPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("cerolynn_open_progress", true)
        }
        return PendingIntent.getActivity(
            context,
            901,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun pauseTogglePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, CerolynnPauseReceiver::class.java).apply {
            action = CerolynnPauseReceiver.ACTION_TOGGLE_PAUSE
        }
        return PendingIntent.getBroadcast(
            context,
            902,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun setupProgressNotificationBuilder() = with(applicationContext) {
        val verb = CerolynnProgressLock.activeStatusVerb.value.ifBlank { "Mempertajam" }
        val openIntent = openProgressPendingIntent(applicationContext)
        val paused = CerolynnPauseController.isPaused.value
        progressNotificationBuilder.apply {
            setTitleAndTicker(if (paused) "Dijeda: $inputImageName" else "$verb $inputImageName")
            setSmallIcon(R.drawable.ic_cerolynn_notif)
            setOngoing(true)
            setContentIntent(openIntent)
            clearActions()
            addAction(R.drawable.baseline_close_24, "Batalkan", cancelWorkIntent)
            addAction(R.drawable.ic_cerolynn_reload, if (paused) "Lanjutkan" else "Jeda", pauseTogglePendingIntent(applicationContext))
        }
    }

    private fun getUpscalingModelData(): ByteArray? = upscalingModel.assetPath.let { path ->
        try {
            applicationContext.assets.open(path).use { it.readBytes() }
        } catch (e: IOException) {
            null
        }
    }

    private fun getInputBitmap(): Bitmap? = inputImageTempFile?.inputStream()?.use {
        val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        BitmapFactory.decodeStream(it, null, options)?.transformWithExif(ExifInterface(inputImageTempFile))
    }
    private fun createForegroundInfo(): ForegroundInfo {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannelCompat.Builder(
                PROGRESS_NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_LOW
            )
                .setName("Proses AI Cerolynn")
                .build()
                .let { notificationManager.createNotificationChannel(it) }
        } else {
            progressNotificationBuilder.priority = NotificationCompat.PRIORITY_LOW
        }
        return ForegroundInfo(PROGRESS_NOTIFICATION_ID, buildProgressNotification(null))
    }

    private fun buildProgressNotification(progress: JNIProgressTracker.Progress?): Notification = progressNotificationBuilder.apply {
        val value = progress?.value ?: JNIProgressTracker.INDETERMINATE_PROGRESS
        val estimatedMillisLeft = progress?.estimatedMillisLeft ?: JNIProgressTracker.INDETERMINATE_TIME
        if (value == JNIProgressTracker.INDETERMINATE_PROGRESS) setProgress(100, 0, true)
        else setProgress(100, value.roundToInt(), false)

        with(applicationContext) {
            if (value == JNIProgressTracker.INDETERMINATE_PROGRESS || estimatedMillisLeft == JNIProgressTracker.INDETERMINATE_TIME) {
                setBigContentText("Memproses secara lokal & 100% offline di perangkat...")
            } else {
                buildString {
                    append(getString(R.string.progress_and_estimated_time_template, value.coerceAtMost(100f).roundToInt(), TimeUtils.periodToString(this@with, estimatedMillisLeft)))
                    append('\n')
                    append("Ketuk 'Lihat di APK' untuk memantau progres secara langsung.")
                }.let { setBigContentText(it) }
            }
        }
    }.build()

    @SuppressLint("MissingPermission")
    private suspend fun updateProgress(progress: JNIProgressTracker.Progress) {
        while (CerolynnPauseController.isPaused.value && !isStopped) {
            setupProgressNotificationBuilder()
            if (notificationPermission) {
                notificationManager.notify(PROGRESS_NOTIFICATION_ID, buildProgressNotification(progress))
            }
            delay(450L)
        }
        setupProgressNotificationBuilder()
        setProgress(workDataOf(PROGRESS_VALUE_PARAM to progress.value, ESTIMATED_MILLIS_LEFT_PARAM to progress.estimatedMillisLeft))
        if (notificationPermission) notificationManager.notify(PROGRESS_NOTIFICATION_ID, buildProgressNotification(progress))
    }

    private fun buildResultNotification(dataResult: DataResult<Uri, Int>?) = with(applicationContext) {
        val notificationBuilder = NotificationCompat.Builder(this, RESULT_NOTIFICATION_CHANNEL_ID)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannelCompat.Builder(RESULT_NOTIFICATION_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Hasil AI Cerolynn").build().let { notificationManager.createNotificationChannel(it) }
        } else {
            notificationBuilder.priority = NotificationCompat.PRIORITY_HIGH
        }
        val openAppIntent = openProgressPendingIntent(applicationContext)
        if (dataResult is DataResult.Success) {
            notificationBuilder.apply {
                setTitleAndTicker("Selesai: $inputImageName")
                setSmallIcon(R.drawable.ic_cerolynn_notif)
                setContentText("Tersimpan di Pictures/${CerolynnPrefsRepository.getOutputFolderName(this@with)}")
                setAutoCancel(true)
                setContentIntent(openAppIntent)
                setContentIntent(openAppIntent)
            }.build()
        } else {
            notificationBuilder.apply {
                setTitleAndTicker("Gagal memproses $inputImageName")
                setSmallIcon(R.drawable.ic_cerolynn_notif)
                setAutoCancel(true)
                setContentIntent(openAppIntent)
            }.build()
        }
    }

    private fun createOutputFilePreQ(fileName: String): File? = createOutputDirPreQ()?.let {
        FileUtils.newFileAutoSuffix(it, fileName)
    }

    private fun createOutputDirPreQ(): File? {
        val folderName = CerolynnPrefsRepository.getOutputFolderName(applicationContext)
        val outputDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), folderName)
        val outputDirCreated = when {
            outputDir.exists() && !outputDir.isDirectory -> false
            !outputDir.exists() -> outputDir.mkdirs()
            else -> true
        }
        return if (!outputDirCreated) null else outputDir
    }

    private fun saveOutputImage(bitmap: Bitmap, forcePng: Boolean = false, suffixOverride: String? = null): Uri? {
        val effectiveFormat = if (forcePng) OutputFormat.PNG else outputFormat
        val rawSuffix = suffixOverride ?: upscalingModel.fileNameSuffix
        val suffix = rawSuffix.replace("_x16", "_4x").replace("x16", "4x")
        val outputFileName = inputImageName.addFileNameSuffix(suffix).replaceFileExtension(effectiveFormat.formatExtension)
        val customFolderName = CerolynnPrefsRepository.getOutputFolderName(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, outputFileName)
                put(MediaStore.Images.Media.MIME_TYPE, effectiveFormat.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}${File.separatorChar}$customFolderName")
            }
            return with(applicationContext.contentResolver) {
                val uri = insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                uri?.let { openOutputStream(it) }?.let {
                    val success = bitmap.compress(effectiveFormat, 100, it)
                    bitmap.recycle()
                    if (success) uri else null
                }
            }
        } else {
            val outputFile = createOutputFilePreQ(outputFileName)
            return outputFile?.outputStream()?.use {
                val success = bitmap.compress(effectiveFormat, 100, it)
                bitmap.recycle()
                if (success) {
                    val uri = FileProvider.getUriForFile(applicationContext, "${applicationContext.packageName}.fileprovider", outputFile)
                    applicationContext.sendBroadcast(Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, uri))
                    uri
                } else null
            }
        }
    }

    data class InputData(
        val originalFileName: String,
        val tempFileName: String,
        val outputFormat: OutputFormat,
        val upscalingModel: UpscalingModel
    ) {
        fun toWorkData(): Data = workDataOf(
            INPUT_IMAGE_TEMP_FILE_NAME_PARAM to tempFileName,
            INPUT_IMAGE_NAME_PARAM to originalFileName,
            OUTPUT_IMAGE_FORMAT_PARAM to outputFormat.formatName,
            UPSCALING_MODEL_ID_PARAM to upscalingModel.id
        )
    }

    sealed interface Progress {
        data class Running(val progress: Float, val estimatedMillisLeft: Long): Progress
        data class Success(val outputFileUri: Uri, val executionTime: Long): Progress
        data class Failed(val error: InterpreterError): Progress

        companion object {
            fun fromWorkInfo(workInfo: WorkInfo): Progress? = when (workInfo.state) {
                WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> Running(JNIProgressTracker.INDETERMINATE_PROGRESS, JNIProgressTracker.INDETERMINATE_TIME)
                WorkInfo.State.RUNNING -> workInfo.progress.let {
                    Running(it.getFloat(PROGRESS_VALUE_PARAM, JNIProgressTracker.INDETERMINATE_PROGRESS), it.getLong(ESTIMATED_MILLIS_LEFT_PARAM, JNIProgressTracker.INDETERMINATE_TIME))
                }
                WorkInfo.State.SUCCEEDED -> Success(workInfo.outputData.getString(OUTPUT_FILE_URI_PARAM)!!.toUri(), workInfo.outputData.getLong(OUTPUT_EXECUTION_TIME_PARAM, 0))
                WorkInfo.State.FAILED -> Failed(InterpreterError.fromNativeErrorEnum(workInfo.outputData.getInt(OUTPUT_ERROR_PARAM, -1)))
                WorkInfo.State.CANCELLED -> null
            }
        }
    }

    companion object {
        private const val INPUT_IMAGE_TEMP_FILE_NAME_PARAM = "input_image_uri"
        private const val INPUT_IMAGE_NAME_PARAM = "input_image_name"
        private const val PROGRESS_VALUE_PARAM = "progress"
        private const val ESTIMATED_MILLIS_LEFT_PARAM = "est_time"
        private const val OUTPUT_IMAGE_FORMAT_PARAM = "output_format"
        private const val OUTPUT_FILE_URI_PARAM = "output_uri"
        private const val OUTPUT_EXECUTION_TIME_PARAM = "exec_time"
        private const val OUTPUT_ERROR_PARAM = "output_error"
        private const val UPSCALING_MODEL_ID_PARAM = "model_id"
        private const val PROGRESS_NOTIFICATION_CHANNEL_ID = "progress_ch"
        private const val RESULT_NOTIFICATION_CHANNEL_ID = "result_ch"
        private const val PROGRESS_NOTIFICATION_ID = -1
    }
}

private val ListenableWorker.cancelWorkIntent: PendingIntent
    get() = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)

private fun NotificationCompat.Builder.setTitleAndTicker(title: String) = apply {
    setContentTitle(title)
    setTicker(title)
}

private fun NotificationCompat.Builder.setBigContentText(text: String) = apply {
    setContentText(text)
    setStyle(NotificationCompat.BigTextStyle().bigText(text))
}

@RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
private fun NotificationManagerCompat.notifyAutoId(notification: Notification) = notify(SystemClock.elapsedRealtime().toInt(), notification)

private fun Bitmap.transformWithExif(exifInterface: ExifInterface): Bitmap {
    val isFlipped = exifInterface.isFlipped
    val rotationDegrees = exifInterface.rotationDegrees
    if (!isFlipped && rotationDegrees == 0) return this
    val centerX = width / 2f
    val centerY = height / 2f
    val matrix = Matrix().apply {
        if (isFlipped) postScale(-1f, 1f, centerX, centerY)
        if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat(), centerX, centerY)
    }
    val transformed = Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    recycle()
    return transformed
}

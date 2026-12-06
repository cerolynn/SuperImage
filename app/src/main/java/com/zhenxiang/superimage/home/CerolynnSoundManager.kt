package com.zhenxiang.superimage.home
import android.os.SystemClock

import android.content.Context
import android.media.*
import android.net.Uri
import com.zhenxiang.superimage.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class BuiltInTouchSound(val id: String, val label: String, val resId: Int)

object CerolynnSoundManager {
    val builtInSounds = listOf(
        BuiltInTouchSound("scifi_click", "Sci-Fi UI Click", R.raw.snd_scifi_click),
        BuiltInTouchSound("menu_6", "Menu Click 6", R.raw.snd_menu_click_6),
        BuiltInTouchSound("menu_7", "Menu Click 7", R.raw.snd_menu_click_7),
        BuiltInTouchSound("menu_8", "Menu Click 8", R.raw.snd_menu_click_8),
        BuiltInTouchSound("wooden_click", "Wooden Click", R.raw.snd_wooden_click),
        BuiltInTouchSound("soft_tap", "Soft App Tap", R.raw.snd_soft_tap),
        BuiltInTouchSound("retro_pc", "Retro Computer", R.raw.snd_retro_computer),
        BuiltInTouchSound("modern_notif", "Modern Notification", R.raw.snd_modern_notif)
    )

    private var pool: SoundPool? = null
    private val loadedRaw = mutableMapOf<Int, Int>()
    private var loadedCustomKey: String = ""
    private var loadedCustomSoundId: Int = 0

    private fun ensurePool(): SoundPool {
        return pool ?: SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build().also { pool = it }
    }

    private var lastTapUptimeMs = 0L

    fun prewarm(context: Context) {
        val s = CerolynnPrefsRepository.loadAppSettings(context)
        runCatching {
            val sp = ensurePool()
            when (s.touchSoundMode) {
                "None", "Off", "" -> Unit
                "Custom" -> s.touchSoundUri?.let { path ->
                    val f = File(path).takeIf { it.exists() } ?: return
                    val key = "${f.absolutePath}_${f.lastModified()}"
                    if (loadedCustomKey != key) {
                        loadedCustomKey = key
                        loadedCustomSoundId = sp.load(f.absolutePath, 1)
                    }
                }
                else -> builtInSounds.find { it.id == s.touchSoundMode }?.let { snd ->
                    if (!loadedRaw.containsKey(snd.resId)) {
                        loadedRaw[snd.resId] = sp.load(context.applicationContext, snd.resId, 1)
                    }
                }
            }
        }
    }

    fun playTap(context: Context) {
        if (CerolynnSettingsNavState.route == "sound") return
        val now = SystemClock.uptimeMillis()
        if (now - lastTapUptimeMs < 85L) return
        lastTapUptimeMs = now
        val s = CerolynnPrefsRepository.loadAppSettings(context)
        when (s.touchSoundMode) {
            "None", "Off", "" -> return
            "Custom" -> s.touchSoundUri?.let { playCustomFile(it) }
            else -> builtInSounds.find { it.id == s.touchSoundMode }?.let { playRaw(context, it.resId) }
        }
    }

    fun playRaw(context: Context, resId: Int) {
        runCatching {
            val sp = ensurePool()
            val sid = loadedRaw[resId]
            if (sid != null) {
                sp.play(sid, 0.95f, 0.95f, 1, 0, 1f)
            } else {
                sp.setOnLoadCompleteListener { p, sampleId, status -> if (status == 0) p.play(sampleId, 0.95f, 0.95f, 1, 0, 1f) }
                loadedRaw[resId] = sp.load(context.applicationContext, resId, 1)
            }
        }
    }

    fun playCustomFile(path: String) {
        val f = File(path).takeIf { it.exists() } ?: return
        runCatching {
            val sp = ensurePool()
            val key = "${f.absolutePath}_${f.lastModified()}"
            if (loadedCustomKey == key && loadedCustomSoundId != 0) {
                sp.play(loadedCustomSoundId, 0.95f, 0.95f, 1, 0, 1f)
            } else {
                sp.setOnLoadCompleteListener { p, sampleId, status -> if (status == 0) p.play(sampleId, 0.95f, 0.95f, 1, 0, 1f) }
                loadedCustomKey = key
                loadedCustomSoundId = sp.load(f.absolutePath, 1)
            }
        }
    }

    fun getAudioDurationMs(context: Context, uri: Uri): Long {
        return runCatching {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(context, uri)
            val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L
            mmr.release()
            dur.coerceAtLeast(100L)
        }.getOrDefault(1000L)
    }

    fun trimAudioToWav1Sec(context: Context, sourceUri: Uri, startMs: Long, clipMs: Long = 1000L): String? {
        return runCatching {
            val extractor = MediaExtractor()
            extractor.setDataSource(context, sourceUri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) { trackIndex = i; format = f; break }
            }
            if (trackIndex < 0 || format == null) { extractor.release(); return null }
            extractor.selectTrack(trackIndex)
            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = startUs + clipMs.coerceIn(100L, 1000L) * 1000L
            if (startUs > 0L) extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val pcmOut = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(buf, 0)
                        val sampleTime = extractor.sampleTime
                        if (sampleSize < 0 || sampleTime > endUs) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val of = codec.outputFormat
                    sampleRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)!!
                    if (info.size > 0 && info.presentationTimeUs in startUs..endUs) {
                        val chunk = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(chunk)
                        pcmOut.write(chunk)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0 || info.presentationTimeUs > endUs) {
                        outputDone = true
                    }
                }
            }
            codec.stop(); codec.release(); extractor.release()

            val pcmBytes = pcmOut.toByteArray()
            if (pcmBytes.isEmpty()) return null
            val dir = File(context.filesDir, "cerolynn_media").apply { mkdirs() }
            dir.listFiles()?.filter { it.name.startsWith("custom_touch_") }?.forEach { it.delete() }
            val wavFile = File(dir, "custom_touch_${System.currentTimeMillis()}.wav")
            FileOutputStream(wavFile).use { fos ->
                fos.write(buildWavHeader(pcmBytes.size, sampleRate, channels, 16))
                fos.write(pcmBytes)
            }
            wavFile.absolutePath
        }.getOrNull()
    }

    private fun buildWavHeader(pcmLen: Int, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + pcmLen); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(channels.toShort())
            putInt(sampleRate); putInt(byteRate); putShort(blockAlign); putShort(bitsPerSample.toShort())
            put("data".toByteArray()); putInt(pcmLen)
        }.array()
    }
}

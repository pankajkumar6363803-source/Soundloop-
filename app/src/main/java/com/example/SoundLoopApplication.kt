package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.data.remote.FastCachedDns
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object CrashReportStore {
    private const val CRASH_FILE_NAME = "last_crash_report.txt"

    fun saveCrash(context: Context, thread: Thread, throwable: Throwable) {
        runCatching {
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val stack = throwable.stackTraceToString().lineSequence().take(32).joinToString("\n")
            val report = buildString {
                appendLine("Time: $ts")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})")
                appendLine("Thread: ${thread.name}")
                appendLine("Error: ${throwable::class.java.name}: ${throwable.message}")
                appendLine("---")
                append(stack)
            }
            File(context.filesDir, CRASH_FILE_NAME).writeText(report)
        }
    }

    fun readPendingReport(context: Context): String? = runCatching {
        val file = File(context.filesDir, CRASH_FILE_NAME)
        if (!file.exists()) return null
        file.readText().takeIf { it.isNotBlank() }
    }.getOrNull()

    fun clearPendingReport(context: Context) {
        runCatching {
            File(context.filesDir, CRASH_FILE_NAME).delete()
        }
    }
}

class SoundLoopApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            android.util.Log.e("SoundLoopApp", "Uncaught exception on thread ${thread.name}", throwable)
            CrashReportStore.saveCrash(this@SoundLoopApplication, thread, throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
        FastCachedDns.warmUpCommonHosts()
        com.example.data.remote.WorldVideosApi.init(this)
    }

    override fun newImageLoader(): ImageLoader {
        val am = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true

        val imageOkHttp = OkHttpClient.Builder()
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = if (isLowRam) 48 else 96
                    maxRequestsPerHost = if (isLowRam) 12 else 24
                }
            )
            .connectionPool(ConnectionPool(if (isLowRam) 12 else 24, 5, TimeUnit.MINUTES))
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS, ConnectionSpec.CLEARTEXT))
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .dns(FastCachedDns)
            .eventListenerFactory(FastCachedDns.eventListenerFactory)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageOkHttp)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isLowRam) 0.14 else 0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(if (isLowRam) 100L * 1024L * 1024L else 200L * 1024L * 1024L)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .allowHardware(false)
            .respectCacheHeaders(false)
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            runCatching {
                Coil.imageLoader(this).memoryCache?.trimMemory(level)
            }
        }
    }
}

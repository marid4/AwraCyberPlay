package com.awracyber.play.presentation.player.service

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.awracyber.play.presentation.player.PlaybackManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class FloatingLyricsService : Service() {

    @Inject
    lateinit var playbackManager: PlaybackManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: LinearLayout? = null
    private var titleView: TextView? = null
    private var prevLyricView: TextView? = null
    private var activeLyricView: TextView? = null
    private var nextLyricView: TextView? = null
    private var collectJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        setupOverlay()
        observePlayback()
    }

    private fun setupOverlay() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 22, 36, 24)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E60D101E"))
                cornerRadius = 38f
                setStroke(3, Color.parseColor("#00F5D4"))
            }
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleTv = TextView(this).apply {
            text = "AwraCyberPlay"
            setTextColor(Color.parseColor("#9D4EDD"))
            textSize = 11f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val closeTv = TextView(this).apply {
            text = "  ✕"
            setTextColor(Color.parseColor("#FF2A85"))
            textSize = 14f
            setOnClickListener {
                playbackManager.setFloatingLyricsVisible(false)
                stopSelf()
            }
        }

        headerRow.addView(titleTv)
        headerRow.addView(closeTv)

        val prevTv = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, 8, 0, 2)
        }

        val activeTv = TextView(this).apply {
            text = "Menunggu lirik..."
            setTextColor(Color.parseColor("#00F5D4"))
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, 2, 0, 2)
        }

        val nextTv = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, 2, 0, 0)
        }

        container.addView(headerRow)
        container.addView(prevTv)
        container.addView(activeTv)
        container.addView(nextTv)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 220
            width = (resources.displayMetrics.widthPixels * 0.86f).toInt()
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        container.setOnTouchListener { _: View, event: MotionEvent ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager?.updateViewLayout(container, params)
                    true
                }
                else -> false
            }
        }

        overlayView = container
        titleView = titleTv
        prevLyricView = prevTv
        activeLyricView = activeTv
        nextLyricView = nextTv
        runCatching { windowManager?.addView(container, params) }
    }

    private fun observePlayback() {
        collectJob = serviceScope.launch {
            playbackManager.uiState.collectLatest { state ->
                if (!state.showFloatingLyrics) {
                    stopSelf()
                    return@collectLatest
                }
                titleView?.text = state.currentItem?.title ?: "AwraCyberPlay"
                val lines = state.lyricsResult?.lines.orEmpty()
                if (lines.isNotEmpty()) {
                    val idx = lines.indexOfLast { it.timeMs <= state.positionMs }.coerceAtLeast(0)
                    prevLyricView?.text = lines.getOrNull(idx - 1)?.text.orEmpty()
                    activeLyricView?.text = lines.getOrNull(idx)?.text ?: "♪"
                    nextLyricView?.text = lines.getOrNull(idx + 1)?.text.orEmpty()
                } else if (state.isLoadingLyrics) {
                    prevLyricView?.text = ""
                    activeLyricView?.text = "Memuat lirik LRCLIB..."
                    nextLyricView?.text = ""
                } else {
                    prevLyricView?.text = ""
                    activeLyricView?.text = "Lirik tidak tersedia"
                    nextLyricView?.text = ""
                }
            }
        }
    }

    override fun onDestroy() {
        collectJob?.cancel()
        overlayView?.let { runCatching { windowManager?.removeView(it) } }
        serviceScope.cancel()
        super.onDestroy()
    }
}

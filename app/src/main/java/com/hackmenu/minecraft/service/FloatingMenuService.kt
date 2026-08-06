package com.hackmenu.minecraft.service

import android.annotation.SuppressLint
import android.app.Service
import android.graphics.PixelFormat
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.*
import android.view.animation.ScaleAnimation
import android.view.animation.Animation
import android.widget.*
import android.util.TypedValue

class FloatingMenuService : Service() {

    private var windowManager: WindowManager? = null
    private val panelViews = mutableListOf<View>()
    private val panelParams = mutableListOf<WindowManager.LayoutParams>()
    private var masterToggleView: View? = null
    private var statusView: View? = null
    private var allPanelsVisible = true
    private var topZIndex = 1000

    private data class HackFeature(val name: String, var enabled: Boolean = false)
    private data class PanelCategory(val id: String, val title: String, val color: String, val features: MutableList<HackFeature>)

    private val panels = mutableListOf(
        PanelCategory("combat", "⚡ 战斗", "#007AFF", mutableListOf(
            HackFeature("刀刀暴击"), HackFeature("杀戮光环"), HackFeature("投弹人"),
            HackFeature("攻击范围"), HackFeature("自动防御"), HackFeature("无限生命")
        )),
        PanelCategory("movement", "✈ 移动", "#34C759", mutableListOf(
            HackFeature("飞行"), HackFeature("速度"), HackFeature("传送"),
            HackFeature("穿墙"), HackFeature("高跳"), HackFeature("蜘蛛爬墙")
        )),
        PanelCategory("player", "👤 玩家", "#FF9500", mutableListOf(
            HackFeature("自动工具"), HackFeature("自动进食"), HackFeature("自动钓鱼"),
            HackFeature("背包整理"), HackFeature("自动挖矿"), HackFeature("自动农场")
        )),
        PanelCategory("visual", "👁 视觉", "#AF52DE", mutableListOf(
            HackFeature("透视"), HackFeature("夜视"), HackFeature("轨迹线"),
            HackFeature("自由视角"), HackFeature("缩放"), HackFeature("无雾")
        ))
    )

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        initMasterToggle()
        initStatusPanel()
        initPanels()
    }

    override fun onBind(intent: android.content.Intent?) = null

    // feng灵动岛按钮
    private fun initMasterToggle() {
        val container = FrameLayout(this)
        
        val bg = GradientDrawable()
        bg.setColor(Color.parseColor("#60FF6B6B"))
        bg.cornerRadius = 16f
        
        val textView = TextView(this)
        textView.text = "feng"
        textView.setTextColor(Color.WHITE)
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        textView.setTypeface(null, android.graphics.Typeface.BOLD)
        textView.gravity = Gravity.CENTER
        textView.setAllCaps(false)
        textView.background = bg
        textView.setPadding(dp(20), dp(8), dp(20), dp(8))

        container.addView(textView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        val params = createParams()
        params.width = dp(90)
        params.height = dp(32)
        params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        params.y = dp(15)

        windowManager?.addView(container, params)
        masterToggleView = container

        container.setOnClickListener {
            allPanelsVisible = !allPanelsVisible
            panelViews.forEachIndexed { index, view ->
                view.visibility = if (allPanelsVisible) View.VISIBLE else View.GONE
            }
        }
    }

    // 状态面板
    private fun initStatusPanel() {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(dp(8), dp(8), dp(8), dp(8))

        val bg = GradientDrawable()
        bg.setColor(Color.parseColor("#E02C2C2E"))
        bg.cornerRadius = 12f
        bg.setStroke(1, Color.parseColor("#3DFFFFFF"))
        container.background = bg

        val title = TextView(this)
        title.text = "⚡ 已启用 (0)"
        title.setTextColor(Color.parseColor("#007AFF"))
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        title.setPadding(0, dp(4), 0, dp(4))
        container.addView(title)

        val params = createParams()
        params.width = dp(100)
        params.gravity = Gravity.TOP or Gravity.END
        params.y = dp(15)
        params.x = dp(10)

        windowManager?.addView(container, params)
        statusView = container
    }

    // 初始化所有面板
    @SuppressLint("ClickableViewAccessibility")
    private fun initPanels() {
        val positions = listOf(
            Pair(dp(10), dp(60)),
            Pair(dp(150), dp(60)),
            Pair(dp(10), dp(200)),
            Pair(dp(150), dp(200))
        )

        panels.forEachIndexed { index, panel ->
            val panelView = createPanel(panel, index)
            val params = createParams()
            params.width = dp(140)
            params.gravity = Gravity.TOP or Gravity.START
            params.x = positions[index].first
            params.y = positions[index].second

            windowManager?.addView(panelView, params)
            panelViews.add(panelView)
            panelParams.add(params)
        }
    }

    // 创建面板
    @SuppressLint("ClickableViewAccessibility")
    private fun createPanel(panel: PanelCategory, panelIndex: Int): LinearLayout {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL

        val bg = GradientDrawable()
        bg.setColor(Color.parseColor("#E02C2C2E"))
        bg.cornerRadius = 12f
        bg.setStroke(1, Color.parseColor("#3DFFFFFF"))
        container.background = bg

        // 标题栏
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.setPadding(dp(10), dp(8), dp(10), dp(8))
        
        val headerBg = GradientDrawable()
        headerBg.setColor(Color.parseColor("#20FFFFFF"))
        headerBg.cornerRadius = 12f
        header.background = headerBg

        val title = TextView(this)
        title.text = panel.title
        title.setTextColor(Color.parseColor(panel.color))
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        title.setTypeface(null, android.graphics.Typeface.BOLD)
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val toggleBtn = TextView(this)
        toggleBtn.text = "−"
        toggleBtn.setTextColor(Color.parseColor("#AAAAAA"))
        toggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        toggleBtn.gravity = Gravity.CENTER
        toggleBtn.setPadding(dp(6), dp(2), dp(6), dp(2))
        
        val btnBg = GradientDrawable()
        btnBg.setColor(Color.parseColor("#30FFFFFF"))
        btnBg.cornerRadius = 6f
        toggleBtn.background = btnBg
        header.addView(toggleBtn)

        container.addView(header)

        // 功能网格容器
        val gridContainer = LinearLayout(this)
        gridContainer.orientation = LinearLayout.VERTICAL
        gridContainer.setPadding(dp(8), dp(8), dp(8), dp(8))

        // 添加功能按钮 - 使用LinearLayout网格
        for (row in 0 until 2) {
            val rowLayout = LinearLayout(this)
            rowLayout.orientation = LinearLayout.HORIZONTAL
            rowLayout.gravity = Gravity.CENTER
            rowLayout.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            for (col in 0 until 3) {
                val featureIndex = row * 3 + col
                if (featureIndex < panel.features.size) {
                    val featureView = createFeatureButton(panel.features[featureIndex], panelIndex)
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    params.setMargins(dp(2), dp(2), dp(2), dp(2))
                    featureView.layoutParams = params
                    rowLayout.addView(featureView)
                }
            }

            gridContainer.addView(rowLayout)
        }

        container.addView(gridContainer)

        // 收起/展开
        toggleBtn.setOnClickListener {
            if (gridContainer.visibility == View.VISIBLE) {
                gridContainer.visibility = View.GONE
                toggleBtn.text = "+"
            } else {
                gridContainer.visibility = View.VISIBLE
                toggleBtn.text = "−"
            }
        }

        // 拖动功能
        var lastX = 0
        var lastY = 0
        var startX = 0
        var startY = 0

        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX.toInt()
                    startY = event.rawY.toInt()
                    lastX = panelParams[panelIndex].x
                    lastY = panelParams[panelIndex].y
                    
                    // 置顶面板
                    bringToFront(panelIndex)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX.toInt() - startX
                    val dy = event.rawY.toInt() - startY
                    
                    panelParams[panelIndex].x = lastX + dx
                    panelParams[panelIndex].y = lastY + dy
                    windowManager?.updateViewLayout(panelViews[panelIndex], panelParams[panelIndex])
                    true
                }
                else -> false
            }
        }

        return container
    }

    // 创建功能按钮
    @SuppressLint("ClickableViewAccessibility")
    private fun createFeatureButton(feature: HackFeature, panelIndex: Int): LinearLayout {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.gravity = Gravity.CENTER
        container.setPadding(dp(4), dp(4), dp(4), dp(4))

        // 圆角正方形按钮
        val icon = View(this)
        val iconBg = GradientDrawable()
        iconBg.setColor(Color.parseColor("#40FFFFFF"))
        iconBg.cornerRadius = 8f
        iconBg.setStroke(1, Color.parseColor("#55FFFFFF"))
        icon.background = iconBg
        icon.layoutParams = LinearLayout.LayoutParams(dp(32), dp(32))
        
        // 功能名称
        val name = TextView(this)
        name.text = feature.name
        name.setTextColor(Color.WHITE)
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8f)
        name.gravity = Gravity.CENTER
        name.maxLines = 1

        container.addView(icon)
        container.addView(name)

        // 点击事件
        container.setOnClickListener {
            feature.enabled = !feature.enabled
            
            val newBg = GradientDrawable()
            if (feature.enabled) {
                newBg.setColor(Color.parseColor("#70007AFF"))
                newBg.setStroke(1, Color.parseColor("#AA007AFF"))
            } else {
                newBg.setColor(Color.parseColor("#40FFFFFF"))
                newBg.setStroke(1, Color.parseColor("#55FFFFFF"))
            }
            newBg.cornerRadius = 8f
            icon.background = newBg

            // Q弹动画
            val scale = ScaleAnimation(0.9f, 1.1f, 0.9f, 1.1f, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f)
            scale.duration = 150
            scale.repeatCount = 1
            scale.repeatMode = Animation.REVERSE
            icon.startAnimation(scale)

            updateStatusPanel()
            bringToFront(panelIndex)
        }

        return container
    }

    // 置顶面板
    private fun bringToFront(index: Int) {
        topZIndex++
        panelParams[index].type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE
        windowManager?.updateViewLayout(panelViews[index], panelParams[index])
    }

    private fun updateStatusPanel() {
        val count = panels.sumOf { p -> p.features.count { it.enabled } }
        val titleView = (statusView as? LinearLayout)?.getChildAt(0) as? TextView
        titleView?.text = "⚡ 已启用 ($count)"
    }

    private fun createParams(): WindowManager.LayoutParams {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
        } else {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        super.onDestroy()
        panelViews.forEach { windowManager?.removeView(it) }
        masterToggleView?.let { windowManager?.removeView(it) }
        statusView?.let { windowManager?.removeView(it) }
    }
}
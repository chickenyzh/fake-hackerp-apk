package com.hackmenu.minecraft.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.*
import android.widget.*
import com.hackmenu.minecraft.R
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.animation.ScaleAnimation
import android.view.animation.Animation
import android.graphics.Color

class FloatingMenuService : Service() {

    private var windowManager: WindowManager? = null
    private val panelViews = mutableListOf<View>()
    private var masterToggleView: View? = null
    private var statusView: View? = null
    private var allPanelsVisible = true

    // 所有功能
    private data class HackFeature(
        val name: String,
        var enabled: Boolean = false
    )

    private data class PanelCategory(
        val id: String,
        val title: String,
        val color: String,
        val features: List<HackFeature>
    )

    private val panels = listOf(
        PanelCategory("combat", "⚡ 战斗", "#007AFF", listOf(
            HackFeature("刀刀暴击"), HackFeature("杀戮光环"), HackFeature("投弹人"),
            HackFeature("攻击范围"), HackFeature("自动防御"), HackFeature("无限生命")
        )),
        PanelCategory("movement", "✈ 移动", "#34C759", listOf(
            HackFeature("飞行"), HackFeature("速度"), HackFeature("传送"),
            HackFeature("穿墙"), HackFeature("高跳"), HackFeature("蜘蛛爬墙")
        )),
        PanelCategory("player", "👤 玩家", "#FF9500", listOf(
            HackFeature("自动工具"), HackFeature("自动进食"), HackFeature("自动钓鱼"),
            HackFeature("背包整理"), HackFeature("自动挖矿"), HackFeature("自动农场")
        )),
        PanelCategory("visual", "👁 视觉", "#AF52DE", listOf(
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

    override fun onBind(intent: android.content.Intent?): android.os.IBinder? = null

    // 初始化灵动岛主控按钮
    @SuppressLint("ClickableViewAccessibility")
    private fun initMasterToggle() {
        val button = Button(this)
        button.text = "feng"
        button.setTextColor(Color.WHITE)
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
        button.setTypeface(null, android.graphics.Typeface.BOLD)
        button.setAllCaps(false)

        val bg = GradientDrawable()
        bg.setColor(Color.parseColor("#40FF6B6B"))
        bg.cornerRadius = 12f
        bg.setStroke(1, Color.parseColor("#4DFF6B6B"))
        button.background = bg

        val params = createParams()
        params.width = dp(80)
        params.height = dp(24)
        params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        params.y = dp(8)

        windowManager?.addView(button, params)
        masterToggleView = button

        button.setOnClickListener {
            allPanelsVisible = !allPanelsVisible
            panelViews.forEach { it.visibility = if (allPanelsVisible) View.VISIBLE else View.GONE }
        }
    }

    // 初始化状态面板（右上角）
    private fun initStatusPanel() {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(dp(5), dp(5), dp(5), dp(5))

        val bg = GradientDrawable()
        bg.setColor(Color.parseColor("#14282828"))
        bg.cornerRadius = dp(7).toFloat()
        bg.setStroke(1, Color.parseColor("#2DFFFFFF"))
        container.background = bg

        val title = TextView(this)
        title.text = "⚡ 已启用 (0)"
        title.setTextColor(Color.parseColor("#007AFF"))
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 5.5f)
        title.setPadding(dp(3), dp(3), dp(3), dp(3))
        container.addView(title)

        val params = createParams()
        params.width = dp(75)
        params.gravity = Gravity.TOP or Gravity.END
        params.y = dp(8)
        params.x = dp(8)

        windowManager?.addView(container, params)
        statusView = container
    }

    // 初始化所有独立面板
    @SuppressLint("ClickableViewAccessibility")
    private fun initPanels() {
        val positions = listOf(
            Pair(dp(10), dp(30)),
            Pair(dp(120), dp(30)),
            Pair(dp(10), dp(140)),
            Pair(dp(120), dp(140))
        )

        panels.forEachIndexed { index, panel ->
            val panelView = createPanel(panel)
            val params = createParams()
            params.width = dp(100)
            params.gravity = Gravity.TOP or Gravity.START
            params.x = positions[index].first
            params.y = positions[index].second

            windowManager?.addView(panelView, params)
            panelViews.add(panelView)

            // 拖动功能
            val header = panelView.findViewWithTag<LinearLayout>("header")
            var lastX = 0
            var lastY = 0

            header?.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        lastX = event.rawX.toInt()
                        lastY = event.rawY.toInt()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX.toInt() - lastX)
                        val dy = (event.rawY.toInt() - lastY)
                        
                        params.x += dx
                        params.y += dy
                        windowManager?.updateViewLayout(panelView, params)
                        
                        lastX = event.rawX.toInt()
                        lastY = event.rawY.toInt()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    // 创建单个面板
    private fun createPanel(panel: PanelCategory): LinearLayout {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(dp(5), dp(5), dp(5), dp(5))

        val bg = GradientDrawable()
        bg.setColor(Color.parseColor("#14282828"))
        bg.cornerRadius = dp(7).toFloat()
        bg.setStroke(1, Color.parseColor("#2DFFFFFF"))
        container.background = bg

        // 标题栏
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.tag = "header"
        
        val headerBg = GradientDrawable()
        headerBg.setColor(Color.parseColor("#0DFFFFFF"))
        headerBg.cornerRadius = dp(7).toFloat()
        header.background = headerBg
        header.setPadding(dp(3), dp(3), dp(3), dp(3))

        val title = TextView(this)
        title.text = panel.title
        title.setTextColor(Color.parseColor(panel.color))
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 7f)
        title.setTypeface(null, android.graphics.Typeface.BOLD)
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val toggleBtn = Button(this)
        toggleBtn.text = "−"
        toggleBtn.setTextColor(Color.parseColor("#8E8E93"))
        toggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 7f)
        toggleBtn.setPadding(0, 0, 0, 0)
        
        val btnBg = GradientDrawable()
        btnBg.setColor(Color.parseColor("#1AFFFFFF"))
        btnBg.cornerRadius = dp(3).toFloat()
        toggleBtn.background = btnBg
        toggleBtn.layoutParams = LinearLayout.LayoutParams(dp(11), dp(11))
        header.addView(toggleBtn)

        container.addView(header)

        // 功能网格
        val grid = GridLayout(this)
        grid.columnCount = 3
        grid.rowCount = 2
        grid.setPadding(dp(3), dp(3), dp(3), dp(3))

        panel.features.forEach { feature ->
            val btnContainer = LinearLayout(this)
            btnContainer.orientation = LinearLayout.VERTICAL
            btnContainer.gravity = Gravity.CENTER
            btnContainer.setPadding(dp(2), dp(2), dp(2), dp(2))
            btnContainer.layoutParams = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f))

            val icon = View(this)
            val iconBg = GradientDrawable()
            iconBg.setColor(Color.parseColor("#2DFFFFFF"))
            iconBg.cornerRadius = dp(4).toFloat()
            iconBg.setStroke(1, Color.parseColor("#33FFFFFF"))
            icon.background = iconBg
            icon.layoutParams = LinearLayout.LayoutParams(dp(21), dp(21))
            
            icon.setOnClickListener {
                feature.enabled = !feature.enabled
                val newBg = GradientDrawable()
                if (feature.enabled) {
                    newBg.setColor(Color.parseColor("#59007AFF"))
                    newBg.setStroke(1, Color.parseColor("#99007AFF"))
                } else {
                    newBg.setColor(Color.parseColor("#2DFFFFFF"))
                    newBg.setStroke(1, Color.parseColor("#33FFFFFF"))
                }
                newBg.cornerRadius = dp(4).toFloat()
                icon.background = newBg
                
                // Q弹动画
                val scale = ScaleAnimation(0.92f, 1.08f, 0.92f, 1.08f, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f)
                scale.duration = 200
                scale.repeatCount = 1
                scale.repeatMode = Animation.REVERSE
                icon.startAnimation(scale)
                
                updateStatusPanel()
            }

            val name = TextView(this)
            name.text = feature.name.substring(0, 1.coerceAtMost(feature.name.length))
            name.setTextColor(Color.WHITE)
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 4f)
            name.gravity = Gravity.CENTER

            btnContainer.addView(icon)
            btnContainer.addView(name)
            grid.addView(btnContainer)
        }

        container.addView(grid)

        // 收起/展开
        toggleBtn.setOnClickListener {
            grid.visibility = if (grid.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            toggleBtn.text = if (grid.visibility == View.VISIBLE) "−" else "+"
        }

        return container
    }

    private fun updateStatusPanel() {
        val enabledCount = panels.sumOf { p -> p.features.count { it.enabled } }
        val titleView = (statusView as? LinearLayout)?.getChildAt(0) as? TextView
        titleView?.text = "⚡ 已启用 ($enabledCount)"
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

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {
        super.onDestroy()
        panelViews.forEach { windowManager?.removeView(it) }
        masterToggleView?.let { windowManager?.removeView(it) }
        statusView?.let { windowManager?.removeView(it) }
    }
}
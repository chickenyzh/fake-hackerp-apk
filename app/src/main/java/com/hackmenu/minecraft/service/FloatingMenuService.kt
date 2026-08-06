package com.hackmenu.minecraft.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.*
import android.view.animation.*
import android.widget.*
import com.hackmenu.minecraft.R
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import android.view.animation.AlphaAnimation
import android.view.animation.AnimationSet
import android.view.animation.TranslateAnimation
import android.animation.ValueAnimator
import android.graphics.Color
import android.animation.ArgbEvaluator
import android.text.Editable
import android.text.TextWatcher

class FloatingMenuService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var statusView: View? = null
    private var masterToggleView: View? = null
    private var isMenuExpanded = true
    private var allPanelsVisible = true

    // 悬浮窗位置
    private var lastX = 0
    private var lastY = 0
    private var firstX = 0
    private var firstY = 0
    private var touchSlop = 0

    // 导航标签
    private val navTabs = listOf("模块", "设置", "HUD", "配置", "宏", "脚本")

    // 黑客功能分类 - 参考图一的功能列表
    private data class HackCategory(
        val name: String,
        val icon: String,
        val color: String,
        val features: List<HackFeature>
    )

    private data class HackFeature(
        val name: String,
        var enabled: Boolean = false,
        val description: String = "",
        val category: String = ""
    )

    // 所有功能分类 - 简化为6个核心分类
    private val hackCategories = listOf(
        HackCategory("⚡ 战斗", "⚡", "#007AFF", listOf(
            HackFeature("刀刀暴击", false, "强制暴击", "战斗"),
            HackFeature("杀戮光环", false, "自动攻击", "战斗"),
            HackFeature("投弹人", false, "传送攻击", "战斗"),
            HackFeature("攻击范围", false, "扩展距离", "战斗"),
            HackFeature("自动防御", false, "自动格挡", "战斗"),
            HackFeature("无限生命", false, "无敌模式", "战斗")
        )),
        HackCategory("✈ 移动", "✈", "#34C759", listOf(
            HackFeature("飞行", false, "自由飞翔", "移动"),
            HackFeature("速度", false, "加速移动", "移动"),
            HackFeature("传送", false, "瞬移", "移动"),
            HackFeature("穿墙", false, "穿透方块", "移动"),
            HackFeature("高跳", false, "跳得更高", "移动"),
            HackFeature("蜘蛛爬墙", false, "爬墙", "移动")
        )),
        HackCategory("👤 玩家", "👤", "#FF9500", listOf(
            HackFeature("自动工具", false, "智能切换", "玩家"),
            HackFeature("自动进食", false, "饥饿管理", "玩家"),
            HackFeature("自动钓鱼", false, "挂机钓鱼", "玩家"),
            HackFeature("背包整理", false, "自动排序", "玩家"),
            HackFeature("自动挖矿", false, "矿物挖掘", "玩家"),
            HackFeature("自动农场", false, "自动收割", "玩家")
        )),
        HackCategory("👁 视觉", "👁", "#AF52DE", listOf(
            HackFeature("透视", false, "看穿方块", "视觉"),
            HackFeature("夜视", false, "最大亮度", "视觉"),
            HackFeature("轨迹线", false, "实体连线", "视觉"),
            HackFeature("自由视角", false, "灵魂出窍", "视觉"),
            HackFeature("缩放", false, "望远功能", "视觉"),
            HackFeature("无雾", false, "移除迷雾", "视觉")
        )),
        HackCategory("🌐 世界", "🌐", "#FF3B30", listOf(
            HackFeature("自动建造", false, "建筑复制", "世界"),
            HackFeature("物品复制", false, "复制物品", "世界"),
            HackFeature("时间控制", false, "改变时间", "世界"),
            HackFeature("天气控制", false, "改变天气", "世界"),
            HackFeature("生物生成", false, "生成生物", "世界"),
            HackFeature("自动寻路", false, "Baritone", "世界")
        )),
        HackCategory("⚙️ 杂项", "⚙️", "#8E8E93", listOf(
            HackFeature("游戏速度", false, "时间倍率", "杂项"),
            HackFeature("防火", false, "免疫火焰", "杂项"),
            HackFeature("防溺水", false, "无限氧气", "杂项"),
            HackFeature("防摔伤", false, "无摔落伤害", "杂项"),
            HackFeature("防凋零", false, "免疫凋零", "杂项"),
            HackFeature("自动整理", false, "库存管理", "杂项")
        ))
    )

    // 所有功能列表（扁平化）
    private val allFeatures: List<HackFeature> = hackCategories.flatMap { it.features }

    override fun onCreate() {
        super.onCreate()
        initFloatingWindow()
        initStatusWindow()
        initMasterToggle()
    }

    override fun onBind(intent: android.content.Intent?): android.os.IBinder? {
        return null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun initFloatingWindow() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        
        // 根据屏幕方向选择布局
        val isLandscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val layoutId = if (isLandscape) R.layout.floating_menu_land else R.layout.floating_menu
        floatingView = inflater.inflate(layoutId, null)

        // 设置悬浮窗参数
        val params = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
        } else {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
        }

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 0
        params.y = 100

        windowManager?.addView(floatingView, params)

        // 初始化导航标签
        val navTabsContainer = floatingView?.findViewById<LinearLayout>(R.id.nav_tabs)
        navTabsContainer?.let { container ->
            navTabs.forEachIndexed { index, tab ->
                val tabView = createNavTab(tab, index == 0)
                tabView.setOnClickListener {
                    // 切换选中状态
                    for (i in 0 until container.childCount) {
                        val child = container.getChildAt(i)
                        child.isSelected = (i == index)
                    }
                    // 可以根据不同标签显示不同内容
                }
                container.addView(tabView)
            }
        }

        // 初始化功能网格
        val featuresGrid = floatingView?.findViewById<GridLayout>(R.id.features_grid)
        featuresGrid?.let { grid ->
            // 添加功能卡片
            hackCategories.forEach { category ->
                val cardView = createFeatureCard(category)
                val params = GridLayout.LayoutParams()
                params.width = 0
                params.height = GridLayout.LayoutParams.WRAP_CONTENT
                params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
                cardView.layoutParams = params
                grid.addView(cardView)
            }
        }

        // 搜索功能
        val searchInput = floatingView?.findViewById<EditText>(R.id.search_input)
        searchInput?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterFeatures(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // 拖动监听
        val rootView = floatingView?.findViewById<LinearLayout>(R.id.root_container)
        val toggleButton = floatingView?.findViewById<ImageView>(R.id.toggle_button)
        val menuContainer = floatingView?.findViewById<ScrollView>(R.id.menu_container)

        rootView?.setOnTouchListener(object : View.OnTouchListener {
            override fun onTouch(v: View?, event: MotionEvent?): Boolean {
                when (event?.action) {
                    MotionEvent.ACTION_DOWN -> {
                        firstX = params.x
                        firstY = params.y
                        lastX = event.rawX.toInt()
                        lastY = event.rawY.toInt()
                        touchSlop = 0
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX.toInt() - lastX
                        val dy = event.rawY.toInt() - lastY
                        params.x += dx
                        params.y += dy
                        windowManager?.updateViewLayout(floatingView, params)
                        lastX = event.rawX.toInt()
                        lastY = event.rawY.toInt()
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        return true
                    }
                }
                return false
            }
        })

        // 开关按钮点击
        toggleButton?.setOnClickListener {
            toggleMenu(menuContainer, toggleButton)
        }
    }

    // 创建导航标签
    private fun createNavTab(text: String, selected: Boolean): TextView {
        val textView = TextView(this)
        textView.text = text
        textView.setTextColor(if (selected) Color.WHITE else Color.parseColor("#8E8E93"))
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        textView.setPadding(16, 8, 16, 8)
        textView.setBackgroundResource(R.drawable.nav_tab_bg)
        textView.isSelected = selected
        return textView
    }

    // 创建功能卡片
    @SuppressLint("SetTextI18n")
    private fun createFeatureCard(category: HackCategory): View {
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val cardView = inflater.inflate(R.layout.feature_card, null)

        val titleText = cardView.findViewById<TextView>(R.id.category_title)
        titleText.text = category.name

        // 设置标题颜色
        try {
            titleText.setTextColor(Color.parseColor(category.color))
        } catch (e: Exception) {
            titleText.setTextColor(Color.parseColor("#007AFF"))
        }

        // 添加功能按钮
        val buttonsGrid = cardView.findViewById<GridLayout>(R.id.feature_buttons_grid)
        category.features.forEach { feature ->
            val button = createFeatureButton(feature)
            buttonsGrid.addView(button)
        }

        return cardView
    }

    // 创建功能按钮 - 毛玻璃风格圆角正方形
    @SuppressLint("SetTextI18n", "UseCompatLoadingForDrawables")
    private fun createFeatureButton(feature: HackFeature): LinearLayout {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.gravity = Gravity.CENTER

        // 设置按钮大小 - 缩小一半
        val size = 40
        val params = GridLayout.LayoutParams()
        params.width = size
        params.height = GridLayout.LayoutParams.WRAP_CONTENT
        container.layoutParams = params
        container.setPadding(2, 2, 2, 4)

        // 圆角正方形按钮 - 毛玻璃风格
        val iconButton = View(this)
        val iconSize = 27 // 缩小一半
        val iconParams = LinearLayout.LayoutParams(iconSize, iconSize)
        iconButton.layoutParams = iconParams

        // 根据状态设置毛玻璃背景
        updateButtonNeumorphismStyle(iconButton, feature.enabled)

        // 功能名称
        val nameText = TextView(this)
        nameText.text = feature.name
        nameText.setTextColor(Color.parseColor("#FFFFFF"))
        nameText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8f)
        nameText.gravity = Gravity.CENTER
        nameText.maxLines = 1

        container.addView(iconButton)
        container.addView(nameText)

        // 点击事件
        container.setOnClickListener {
            feature.enabled = !feature.enabled

            // 更新毛玻璃样式
            updateButtonNeumorphismStyle(iconButton, feature.enabled)

            // 缩放动画 - Q弹效果
            val scaleAnimation = ScaleAnimation(
                0.92f, 1.08f, 0.92f, 1.08f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f
            )
            scaleAnimation.duration = 200
            scaleAnimation.repeatCount = 1
            scaleAnimation.repeatMode = Animation.REVERSE
            iconButton.startAnimation(scaleAnimation)

            // 更新状态面板
            updateStatusPanel()
        }

        return container
    }

    // 更新按钮的新拟态样式
    @SuppressLint("UseCompatLoadingForDrawables")
    private fun updateButtonNeumorphismStyle(button: View, enabled: Boolean) {
        if (enabled) {
            // 激活状态 - 凹陷效果（蓝色发光）
            button.background = resources.getDrawable(R.drawable.feature_button_neumorphism_pressed, null)
        } else {
            // 未激活状态 - 凸起效果（灰色高光）
            button.background = resources.getDrawable(R.drawable.feature_button_neumorphism, null)
        }
    }

    // 过滤功能
    private fun filterFeatures(query: String) {
        if (query.isEmpty()) {
            // 显示所有
            return
        }
        // 简单的搜索实现
    }

    // 切换菜单显示/隐藏
    private fun toggleMenu(menuContainer: ScrollView?, toggleButton: ImageView) {
        isMenuExpanded = !isMenuExpanded

        if (isMenuExpanded) {
            menuContainer?.visibility = View.VISIBLE
            toggleButton.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
        } else {
            menuContainer?.visibility = View.GONE
            toggleButton.setImageResource(android.R.drawable.ic_menu_more)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun initStatusWindow() {
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        statusView = inflater.inflate(R.layout.status_panel, null)

        // 设置状态栏参数（右上角）
        val params = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
        } else {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
        }

        params.gravity = Gravity.TOP or Gravity.END
        params.x = 0
        params.y = 100

        windowManager?.addView(statusView, params)

        // 初始隐藏
        statusView?.visibility = View.GONE

        // 点击可拖动
        statusView?.setOnTouchListener(object : View.OnTouchListener {
            override fun onTouch(v: View?, event: MotionEvent?): Boolean {
                return true
            }
        })
    }

    // 更新状态面板
    @SuppressLint("SetTextI18n")
    private fun updateStatusPanel() {
        val enabledFeatures = allFeatures.filter { it.enabled }
        val statusContainer = statusView?.findViewById<LinearLayout>(R.id.status_container)

        statusContainer?.removeAllViews()

        if (enabledFeatures.isEmpty()) {
            statusView?.visibility = View.GONE
            return
        }

        statusView?.visibility = View.VISIBLE

        val titleText = TextView(this)
        titleText.text = "已启用 (${enabledFeatures.size})"
        titleText.setTextColor(Color.parseColor("#007AFF"))
        titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        titleText.setPadding(8, 4, 8, 4)
        statusContainer?.addView(titleText)

        enabledFeatures.forEach { feature ->
            val tagText = TextView(this)
            tagText.text = "• ${feature.name}"
            tagText.setTextColor(Color.WHITE)
            tagText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            tagText.setPadding(8, 2, 8, 2)
            statusContainer?.addView(tagText)
        }
    }

    // 初始化主控按钮
    @SuppressLint("ClickableViewAccessibility")
    private fun initMasterToggle() {
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        masterToggleView = inflater.inflate(R.layout.master_toggle, null)

        // 设置主控按钮参数（底部居中）
        val params = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
        } else {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
        }

        params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        params.y = 8

        windowManager?.addView(masterToggleView, params)

        // 点击切换所有面板显示/隐藏
        masterToggleView?.setOnClickListener {
            allPanelsVisible = !allPanelsVisible
            floatingView?.visibility = if (allPanelsVisible) View.VISIBLE else View.GONE
            // 状态面板保持显示
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (floatingView != null) {
            windowManager?.removeView(floatingView)
        }
        if (statusView != null) {
            windowManager?.removeView(statusView)
        }
        if (masterToggleView != null) {
            windowManager?.removeView(masterToggleView)
        }
    }
}
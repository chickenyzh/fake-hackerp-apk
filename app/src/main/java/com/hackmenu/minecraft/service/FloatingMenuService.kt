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

class FloatingMenuService : Service() {
    
    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var statusView: View? = null
    private var isMenuExpanded = false
    
    // 悬浮窗位置
    private var lastX = 0
    private var lastY = 0
    private var firstX = 0
    private var firstY = 0
    private var touchSlop = 0
    
    // 黑客功能分类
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
    
    // 所有功能分类
    private val hackCategories = listOf(
        HackCategory("🏃 移动", "🏃", "#7B68EE", listOf(
            HackFeature("飞行模式", false, "自由翱翔天际", "移动"),
            HackFeature("超速移动", false, "移动速度提升10倍", "移动"),
            HackFeature("无限跳跃", false, "可以无限跳跃", "移动"),
            HackFeature("穿墙模式", false, "穿越任何方块", "移动"),
            HackFeature("反重力", false, "跳得更高", "移动"),
            HackFeature("水上行走", false, "在水面上行走", "移动"),
            HackFeature("蜘蛛爬墙", false, "像蜘蛛一样爬墙", "移动"),
            HackFeature("瞬移", false, "瞬移到指定位置", "移动")
        )),
        HackCategory("⚔️ 战斗", "⚔️", "#FF6B6B", listOf(
            HackFeature("无敌模式", false, "不会受到任何伤害", "战斗"),
            HackFeature("自动瞄准", false, "自动锁定目标", "战斗"),
            HackFeature("快速攻击", false, "攻击速度提升", "战斗"),
            HackFeature("一击必杀", false, "一击消灭敌人", "战斗"),
            HackFeature("无限生命", false, "生命值永不减少", "战斗"),
            HackFeature("自动防御", false, "自动格挡攻击", "战斗"),
            HackFeature("暴击加成", false, "必定暴击", "战斗"),
            HackFeature("远程攻击", false, "远程攻击伤害提升", "战斗")
        )),
        HackCategory("👁️ 视觉", "👁️", "#4ECDC4", listOf(
            HackFeature("透视眼", false, "看穿所有方块", "视觉"),
            HackFeature("夜视能力", false, "黑暗中也能看清", "视觉"),
            HackFeature("ESP透视", false, "显示实体轮廓", "视觉"),
            HackFeature("坐标显示", false, "显示精确坐标", "视觉"),
            HackFeature("X射线", false, "显示矿物位置", "视觉"),
            HackFeature("实体追踪", false, "显示所有生物", "视觉"),
            HackFeature("发光效果", false, "所有实体发光", "视觉"),
            HackFeature("无雾模式", false, "移除迷雾效果", "视觉")
        )),
        HackCategory("📦 物品", "📦", "#FFD93D", listOf(
            HackFeature("物品复制", false, "复制手中物品", "物品"),
            HackFeature("自动挖掘", false, "快速破坏方块", "物品"),
            HackFeature("自动钓鱼", false, "自动钓鱼机", "物品"),
            HackFeature("无限物品", false, "物品永不减少", "物品"),
            HackFeature("物品磁铁", false, "自动拾取物品", "物品"),
            HackFeature("自动整理", false, "自动整理背包", "物品"),
            HackFeature("魔法背包", false, "无限背包空间", "物品"),
            HackFeature("快速合成", false, "瞬间合成物品", "物品")
        )),
        HackCategory("🌾 自动化", "🌾", "#95E1D3", listOf(
            HackFeature("自动农场", false, "自动收割农作物", "自动化"),
            HackFeature("自动寻路", false, "自动寻找目标", "自动化"),
            HackFeature("自动挖掘", false, "自动挖掘方块", "自动化"),
            HackFeature("自动建造", false, "自动建造结构", "自动化"),
            HackFeature("自动砍树", false, "自动砍伐树木", "自动化"),
            HackFeature("自动挖矿", false, "自动挖掘矿物", "自动化"),
            HackFeature("自动喂食", false, "自动喂养动物", "自动化"),
            HackFeature("自动交易", false, "自动与村民交易", "自动化")
        )),
        HackCategory("🎮 其他", "🎮", "#A8E6CF", listOf(
            HackFeature("游戏速度", false, "调整游戏速度", "其他"),
            HackFeature("时间控制", false, "控制游戏时间", "其他"),
            HackFeature("天气控制", false, "控制天气", "其他"),
            HackFeature("生物生成", false, "生成任意生物", "其他"),
            HackFeature("无敌坐骑", false, "坐骑不会死亡", "其他"),
            HackFeature("瞬间治愈", false, "瞬间恢复生命", "其他"),
            HackFeature("防火模式", false, "免疫火焰伤害", "其他"),
            HackFeature("防溺水", false, "无限氧气", "其他")
        ))
    )
    
    // 所有功能列表（扁平化）
    private val allFeatures: List<HackFeature> = hackCategories.flatMap { it.features }
    
    // 当前展开的分类
    private var expandedCategory = -1
    
    override fun onCreate() {
        super.onCreate()
        initFloatingWindow()
        initStatusWindow()
    }
    
    override fun onBind(intent: android.content.Intent?): android.os.IBinder? {
        return null
    }
    
    @SuppressLint("ClickableViewAccessibility")
    private fun initFloatingWindow() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        floatingView = inflater.inflate(R.layout.floating_menu, null)
        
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
        
        params.gravity = Gravity.TOP | Gravity.START
        params.x = 0
        params.y = 100
        
        windowManager?.addView(floatingView, params)
        
        // 设置拖动和点击监听
        val rootView = floatingView?.findViewById<LinearLayout>(R.id.root_container)
        val toggleButton = floatingView?.findViewById<ImageView>(R.id.toggle_button)
        val menuContainer = floatingView?.findViewById<ScrollView>(R.id.menu_container)
        val categoriesContainer = floatingView?.findViewById<LinearLayout>(R.id.categories_container)
        
        // 添加所有分类
        categoriesContainer?.let { container ->
            hackCategories.forEachIndexed { index, category ->
                val categoryView = createCategoryView(category, index)
                container.addView(categoryView)
            }
        }
        
        // 拖动监听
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
        
        // 初始隐藏菜单
        menuContainer?.visibility = View.GONE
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
        
        params.gravity = Gravity.TOP | Gravity.END
        params.x = 0
        params.y = 100
        
        windowManager?.addView(statusView, params)
        
        // 拖动监听
        statusView?.setOnTouchListener(object : View.OnTouchListener {
            private var statusParams = params
            private var statusLastX = 0
            private var statusLastY = 0
            
            override fun onTouch(v: View?, event: MotionEvent?): Boolean {
                when (event?.action) {
                    MotionEvent.ACTION_DOWN -> {
                        statusLastX = event.rawX.toInt()
                        statusLastY = event.rawY.toInt()
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX.toInt() - statusLastX
                        val dy = event.rawY.toInt() - statusLastY
                        statusParams.x -= dx
                        statusParams.y += dy
                        windowManager?.updateViewLayout(statusView, statusParams)
                        statusLastX = event.rawX.toInt()
                        statusLastY = event.rawY.toInt()
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        return true
                    }
                }
                return false
            }
        })
        
        updateStatusPanel()
    }
    
    private fun toggleMenu(menuContainer: ScrollView?, toggleButton: ImageView?) {
        isMenuExpanded = !isMenuExpanded
        
        if (isMenuExpanded) {
            // 展开 - 带动画
            menuContainer?.visibility = View.VISIBLE
            menuContainer?.alpha = 0f
            menuContainer?.animate()
                ?.alpha(1f)
                ?.setDuration(300)
                ?.setInterpolator(AccelerateDecelerateInterpolator())
                ?.start()
            
            toggleButton?.animate()
                ?.rotation(180f)
                ?.setDuration(300)
                ?.start()
            
            // 标签呼吸动画
            startBreathingAnimation(menuContainer)
        } else {
            // 收起
            menuContainer?.animate()
                ?.alpha(0f)
                ?.setDuration(200)
                ?.withEndAction {
                    menuContainer.visibility = View.GONE
                }
                ?.start()
            
            toggleButton?.animate()
                ?.rotation(0f)
                ?.setDuration(300)
                ?.start()
        }
    }
    
    private fun startBreathingAnimation(view: View?) {
        view?.animate()
            ?.scaleX(1.02f)
            ?.scaleY(1.02f)
            ?.setDuration(2000)
            ?.setInterpolator(AccelerateDecelerateInterpolator())
            ?.withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(2000)
                    .start()
            }
            ?.start()
    }
    
    @SuppressLint("SetTextI18n")
    private fun createCategoryView(category: HackCategory, categoryIndex: Int): View {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        
        // 分类标题
        val headerContainer = LinearLayout(this)
        headerContainer.orientation = LinearLayout.HORIZONTAL
        headerContainer.setPadding(12, 12, 12, 12)
        headerContainer.gravity = Gravity.CENTER_VERTICAL
        
        // 玻璃面板背景
        val headerBackground = GradientDrawable()
        headerBackground.setColor(Color.parseColor("#1A1A2E"))
        headerBackground.cornerRadius = 12f
        headerBackground.setStroke(2, Color.parseColor(category.color))
        headerContainer.background = headerBackground
        
        val headerParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        headerParams.setMargins(0, 0, 0, 8)
        headerContainer.layoutParams = headerParams
        
        // 分类图标和名称
        val iconText = TextView(this)
        iconText.text = category.icon
        iconText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        iconText.setPadding(0, 0, 8, 0)
        
        val nameText = TextView(this)
        nameText.text = category.name
        nameText.setTextColor(Color.parseColor(category.color))
        nameText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        nameText.setTypeface(null, android.graphics.Typeface.BOLD)
        
        val nameParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        nameText.layoutParams = nameParams
        
        // 展开/收起指示器
        val expandIcon = TextView(this)
        expandIcon.text = "▼"
        expandIcon.setTextColor(Color.parseColor(category.color))
        expandIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        
        headerContainer.addView(iconText)
        headerContainer.addView(nameText)
        headerContainer.addView(expandIcon)
        
        // 功能容器
        val featuresContainer = LinearLayout(this)
        featuresContainer.orientation = LinearLayout.VERTICAL
        featuresContainer.setPadding(8, 0, 8, 0)
        featuresContainer.visibility = View.GONE
        
        // 添加所有功能
        category.features.forEachIndexed { index, feature ->
            val featureView = createFeatureView(feature, index, category.color)
            featuresContainer.addView(featureView)
        }
        
        // 点击分类标题展开/收起
        headerContainer.setOnClickListener {
            if (expandedCategory == categoryIndex) {
                // 收起当前分类
                featuresContainer.visibility = View.GONE
                expandIcon.text = "▼"
                expandIcon.animate().rotation(0f).setDuration(200).start()
                expandedCategory = -1
            } else {
                // 收起之前的分类
                val parentContainer = container.parent as? LinearLayout
                parentContainer?.let { parent ->
                    for (i in 0 until parent.childCount) {
                        val child = parent.getChildAt(i) as? LinearLayout
                        child?.let { ll ->
                            if (ll.childCount > 1) {
                                val fc = ll.getChildAt(1) as? LinearLayout
                                fc?.visibility = View.GONE
                                val ei = (ll.getChildAt(0) as? LinearLayout)?.getChildAt(2) as? TextView
                                ei?.text = "▼"
                                ei?.animate()?.rotation(0f)?.setDuration(200)?.start()
                            }
                        }
                    }
                }
                
                // 展开当前分类
                featuresContainer.visibility = View.VISIBLE
                featuresContainer.alpha = 0f
                featuresContainer.animate()
                    .alpha(1f)
                    .setDuration(300)
                    .setInterpolator(AccelerateDecelerateInterpolator())
                    .start()
                
                expandIcon.text = "▲"
                expandIcon.animate().rotation(180f).setDuration(200).start()
                expandedCategory = categoryIndex
            }
        }
        
        container.addView(headerContainer)
        container.addView(featuresContainer)
        
        // 入场动画
        container.alpha = 0f
        container.translationY = 30f
        container.postDelayed({
            container.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(400)
                .setStartDelay((categoryIndex * 80).toLong())
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
        }, 100)
        
        return container
    }
    
    @SuppressLint("SetTextI18n")
    private fun createFeatureView(feature: HackFeature, index: Int, categoryColor: String): View {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.HORIZONTAL
        container.setPadding(16, 12, 16, 12)
        container.gravity = Gravity.CENTER_VERTICAL
        
        // 设置玻璃面板背景
        val backgroundDrawable = GradientDrawable()
        backgroundDrawable.setColor(Color.parseColor("#1A1A2E"))
        backgroundDrawable.cornerRadius = 12f
        backgroundDrawable.setStroke(1, Color.parseColor("#4A00E0"))
        container.background = backgroundDrawable
        
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 6)
        container.layoutParams = params
        
        // 功能名称
        val nameText = TextView(this)
        nameText.text = feature.name
        nameText.setTextColor(Color.WHITE)
        nameText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        nameText.setTypeface(null, android.graphics.Typeface.BOLD)
        
        val nameParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        nameText.layoutParams = nameParams
        
        // 自定义开关
        val switch = Switch(this)
        switch.isChecked = feature.enabled
        switch.setSwitchTextAppearance(this, R.style.SwitchTextAppearance)
        
        // 设置开关颜色
        switch.thumbDrawable = createThumbDrawable(feature.enabled, categoryColor)
        switch.trackDrawable = createTrackDrawable(feature.enabled, categoryColor)
        
        switch.setOnCheckedChangeListener { _, isChecked ->
            feature.enabled = isChecked
            // 更新开关外观
            switch.thumbDrawable = createThumbDrawable(isChecked, categoryColor)
            switch.trackDrawable = createTrackDrawable(isChecked, categoryColor)
            
            // 触感反馈动画
            animateSwitch(switch)
            
            // 悬浮提示
            showFeatureToast(feature, isChecked)
            
            // 更新状态面板
            updateStatusPanel()
        }
        
        container.addView(nameText)
        container.addView(switch)
        
        // 入场动画 - 淡入+上浮
        container.alpha = 0f
        container.translationY = 20f
        container.postDelayed({
            container.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(400)
                .setStartDelay((index * 40).toLong())
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
        }, 100)
        
        return container
    }
    
    private fun createThumbDrawable(enabled: Boolean, categoryColor: String): GradientDrawable {
        val drawable = GradientDrawable()
        drawable.shape = GradientDrawable.OVAL
        drawable.setSize(36, 36)
        
        if (enabled) {
            drawable.setColor(Color.parseColor(categoryColor))
        } else {
            drawable.setColor(Color.parseColor("#666666"))
        }
        
        return drawable
    }
    
    private fun createTrackDrawable(enabled: Boolean, categoryColor: String): GradientDrawable {
        val drawable = GradientDrawable()
        drawable.shape = GradientDrawable.RECTANGLE
        drawable.cornerRadius = 18f
        
        if (enabled) {
            drawable.setColor(Color.parseColor("#3D2E8E"))
            drawable.setStroke(2, Color.parseColor(categoryColor))
        } else {
            drawable.setColor(Color.parseColor("#2A2A2A"))
            drawable.setStroke(1, Color.parseColor("#444444"))
        }
        
        return drawable
    }
    
    private fun animateSwitch(switch: Switch) {
        // 缩放弹跳动画
        val scaleDown = ScaleAnimation(
            1f, 0.9f, 1f, 0.9f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        )
        scaleDown.duration = 100
        
        val scaleUp = ScaleAnimation(
            0.9f, 1.1f, 0.9f, 1.1f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        )
        scaleUp.duration = 150
        scaleUp.startOffset = 100
        
        val scaleNormal = ScaleAnimation(
            1.1f, 1f, 1.1f, 1f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        )
        scaleNormal.duration = 100
        scaleNormal.startOffset = 250
        
        val animationSet = AnimationSet(true)
        animationSet.addAnimation(scaleDown)
        animationSet.addAnimation(scaleUp)
        animationSet.addAnimation(scaleNormal)
        animationSet.interpolator = BounceInterpolator()
        
        switch.startAnimation(animationSet)
    }
    
    private fun showFeatureToast(feature: HackFeature, enabled: Boolean) {
        val status = if (enabled) "已开启" else "已关闭"
        val message = "${feature.name} $status"
        
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        
        // 如果是开启状态，额外显示描述
        if (enabled && feature.description.isNotEmpty()) {
            Toast.makeText(this, feature.description, Toast.LENGTH_SHORT).show()
        }
    }
    
    @SuppressLint("SetTextI18n")
    private fun updateStatusPanel() {
        val enabledFeatures = allFeatures.filter { it.enabled }
        
        val statusContainer = statusView?.findViewById<LinearLayout>(R.id.status_container)
        val enabledList = statusView?.findViewById<LinearLayout>(R.id.enabled_list)
        val statusTitle = statusView?.findViewById<TextView>(R.id.status_title)
        
        if (enabledFeatures.isEmpty()) {
            // 没有开启的功能
            statusView?.visibility = View.GONE
        } else {
            statusView?.visibility = View.VISIBLE
            
            // 清空列表
            enabledList?.removeAllViews()
            
            // 添加已开启的功能
            enabledFeatures.forEach { feature ->
                val featureTag = TextView(this)
                featureTag.text = "✓ ${feature.name}"
                featureTag.setTextColor(Color.parseColor("#7B68EE"))
                featureTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                featureTag.setPadding(4, 4, 4, 4)
                
                // 标签背景
                val tagBackground = GradientDrawable()
                tagBackground.setColor(Color.parseColor("#1A1A2E"))
                tagBackground.cornerRadius = 8f
                tagBackground.setStroke(1, Color.parseColor("#7B68EE"))
                featureTag.background = tagBackground
                
                val tagParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                tagParams.setMargins(0, 0, 4, 4)
                featureTag.layoutParams = tagParams
                
                enabledList?.addView(featureTag)
            }
            
            // 更新标题
            statusTitle?.text = "已开启: ${enabledFeatures.size}"
            
            // 显示动画
            statusView?.alpha = 0f
            statusView?.animate()
                ?.alpha(1f)
                ?.setDuration(300)
                ?.start()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        if (floatingView != null && windowManager != null) {
            windowManager?.removeView(floatingView)
        }
        if (statusView != null && windowManager != null) {
            windowManager?.removeView(statusView)
        }
    }
}
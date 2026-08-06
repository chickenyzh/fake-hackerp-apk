package com.hackmenu.minecraft

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.content.Context
import com.hackmenu.minecraft.service.FloatingMenuService

class MainActivity : AppCompatActivity() {
    
    private val OVERLAY_PERMISSION_REQUEST_CODE = 1001
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        // 检查并请求悬浮窗权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
        } else {
            startFloatingMenu()
        }
    }
    
    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivityForResult(intent, OVERLAY_PERMISSION_REQUEST_CODE)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == OVERLAY_PERMISSION_REQUEST_CODE) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(this)) {
                startFloatingMenu()
            } else {
                Toast.makeText(this, "需要悬浮窗权限才能运行", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun startFloatingMenu() {
        val serviceIntent = Intent(this, FloatingMenuService::class.java)
        startService(serviceIntent)
        Toast.makeText(this, "黑客菜单已启动", Toast.LENGTH_SHORT).show()
        // 移动到后台
        moveTaskToBack(true)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // 停止悬浮窗服务
        val serviceIntent = Intent(this, FloatingMenuService::class.java)
        stopService(serviceIntent)
    }
}
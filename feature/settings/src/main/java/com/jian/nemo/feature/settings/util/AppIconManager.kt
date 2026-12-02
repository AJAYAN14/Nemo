package com.jian.nemo.feature.settings.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.jian.nemo.core.domain.repository.AppIconStyle

/**
 * 桌面启动图标管理工具
 *
 * 紧凑原子同步替换：启用目标别名并立即禁用其余别名，
 * 触发系统 Launcher 就地刷新，锁定桌面排版位置。
 */
object AppIconManager {
    private const val TAG = "AppIconManager"
    private const val PACKAGE_NAME = "com.jian.nemo"

    private const val ALIAS_DEFAULT = "com.jian.nemo.MainActivityDefault"
    private const val ALIAS_BLUE = "com.jian.nemo.MainActivityBlue"
    private const val ALIAS_RED = "com.jian.nemo.MainActivityRed"
    private const val ALIAS_SKY = "com.jian.nemo.MainActivitySky"
    private const val ALIAS_PURPLE = "com.jian.nemo.MainActivityPurple"

    // 历史遗留别名白名单（用于平滑迁移并自动禁用）
    private val LEGACY_ALIASES = listOf(
        "com.jian.nemo.MainActivityMonochrome",
        "com.jian.nemo.MainActivityBlack",
        "com.jian.nemo.MainActivityGreen",
        "com.jian.nemo.MainActivityOrange",
        "com.jian.nemo.MainActivityPink",
        "com.jian.nemo.MainActivityYellow",
        "com.jian.nemo.MainActivityCustom",
        "com.jian.nemo.MainActivityCustom2",
        "com.jian.nemo.MainActivityCustom3"
    )

    private val aliasMap = mapOf(
        AppIconStyle.DEFAULT to ALIAS_DEFAULT,
        AppIconStyle.BLUE to ALIAS_BLUE,
        AppIconStyle.RED to ALIAS_RED,
        AppIconStyle.SKY to ALIAS_SKY,
        AppIconStyle.PURPLE to ALIAS_PURPLE
    )

    /**
     * 启动时校验桌面入口状态：若当前无任何有效别名启用（例如旧图标被移除后覆盖升级），自动恢复默认图标。
     */
    fun ensureValidIconEnabled(context: Context) {
        val packageManager = context.packageManager
        val hasEnabledAlias = aliasMap.any { (style, alias) ->
            val state = packageManager.getComponentEnabledSetting(ComponentName(PACKAGE_NAME, alias))
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (style == AppIconStyle.DEFAULT && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
        if (!hasEnabledAlias) {
            Log.w(TAG, "No active launcher alias detected, restoring default icon")
            switchIcon(context, AppIconStyle.DEFAULT)
        }
    }

    @Synchronized
    fun switchIcon(context: Context, targetStyle: AppIconStyle) {
        val packageManager = context.packageManager
        val components = aliasMap.mapValues { (_, alias) -> ComponentName(PACKAGE_NAME, alias) }

        val targetComponent = components[targetStyle] ?: return
        val disableComponents = components.filterKeys { it != targetStyle }.values.toMutableList()
        // 同时追加历史遗留别名，确保彻底清理
        LEGACY_ALIASES.forEach { alias ->
            disableComponents.add(ComponentName(PACKAGE_NAME, alias))
        }

        try {
            packageManager.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            for (component in disableComponents) {
                packageManager.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            Log.d(TAG, "Successfully atomic-switched app icon to $targetStyle")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to atomic-switch app icon to $targetStyle", e)
        }
    }
}

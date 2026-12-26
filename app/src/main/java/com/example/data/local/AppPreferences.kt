package com.example.data.local

import android.content.Context
import androidx.core.content.edit
import com.example.core.docengine.WatermarkConfig
import com.example.core.docengine.WatermarkPosition

enum class AppThemeMode(val labelAz: String) {
    SYSTEM("Sistem"),
    LIGHT("İşıqlı"),
    DARK("Qaranlıq"),
}

enum class SortOption(val labelAz: String) {
    RECENT("Son açılan"),
    NAME("Ada görə"),
    SIZE("Ölçüyə görə"),
    TYPE("Formata görə"),
}

data class UserPrefsState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val showBannerAds: Boolean = true,
    val showOpenAdOnLaunch: Boolean = true,
    val showAdEvenIfPro: Boolean = false, // Optional ad support for Pro users!
    val isProPreview: Boolean = false,
    val isGridView: Boolean = false,
    val sortOption: SortOption = SortOption.RECENT,
    val watermark: WatermarkConfig = WatermarkConfig(), // 100% FREE for everyone!
)

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("quaddoc_prefs", Context.MODE_PRIVATE)

    fun load(): UserPrefsState {
        val themeName = prefs.getString(KEY_THEME, AppThemeMode.SYSTEM.name)
        val sortName = prefs.getString(KEY_SORT, SortOption.RECENT.name)
        val wmPosName = prefs.getString(KEY_WM_POS, WatermarkPosition.BOTTOM.name)
        return UserPrefsState(
            themeMode = runCatching { AppThemeMode.valueOf(themeName.orEmpty()) }.getOrDefault(AppThemeMode.SYSTEM),
            showBannerAds = prefs.getBoolean(KEY_BANNER, true),
            showOpenAdOnLaunch = prefs.getBoolean(KEY_OPEN_AD, true),
            showAdEvenIfPro = prefs.getBoolean(KEY_AD_EVEN_PRO, false),
            isProPreview = prefs.getBoolean(KEY_PRO, false),
            isGridView = prefs.getBoolean(KEY_GRID, false),
            sortOption = runCatching { SortOption.valueOf(sortName.orEmpty()) }.getOrDefault(SortOption.RECENT),
            watermark = WatermarkConfig(
                enabled = prefs.getBoolean(KEY_WM_ENABLED, false),
                text = prefs.getString(KEY_WM_TEXT, "QuadDoc • Rəsmi sənəd") ?: "QuadDoc • Rəsmi sənəd",
                position = runCatching { WatermarkPosition.valueOf(wmPosName.orEmpty()) }.getOrDefault(WatermarkPosition.BOTTOM),
                opacity = prefs.getFloat(KEY_WM_OPACITY, 0.25f),
                fontSizeSp = prefs.getInt(KEY_WM_SIZE, 18),
                colorHex = prefs.getString(KEY_WM_COLOR, "64748B") ?: "64748B",
            ),
        )
    }

    fun isSeeded(): Boolean = prefs.getBoolean(KEY_SEEDED, false)
    fun markSeeded() = prefs.edit { putBoolean(KEY_SEEDED, true) }

    fun setThemeMode(mode: AppThemeMode) = prefs.edit { putString(KEY_THEME, mode.name) }
    fun setShowBannerAds(show: Boolean) = prefs.edit { putBoolean(KEY_BANNER, show) }
    fun setShowOpenAdOnLaunch(show: Boolean) = prefs.edit { putBoolean(KEY_OPEN_AD, show) }
    fun setShowAdEvenIfPro(show: Boolean) = prefs.edit { putBoolean(KEY_AD_EVEN_PRO, show) }
    fun setProPreview(enabled: Boolean) = prefs.edit { putBoolean(KEY_PRO, enabled) }
    fun setGridView(grid: Boolean) = prefs.edit { putBoolean(KEY_GRID, grid) }
    fun setSortOption(option: SortOption) = prefs.edit { putString(KEY_SORT, option.name) }

    fun setWatermark(config: WatermarkConfig) = prefs.edit {
        putBoolean(KEY_WM_ENABLED, config.enabled)
        putString(KEY_WM_TEXT, config.text)
        putString(KEY_WM_POS, config.position.name)
        putFloat(KEY_WM_OPACITY, config.opacity)
        putInt(KEY_WM_SIZE, config.fontSizeSp)
        putString(KEY_WM_COLOR, config.colorHex)
    }

    companion object {
        private const val KEY_SEEDED = "seeded_v2"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_BANNER = "show_banner_ads"
        private const val KEY_OPEN_AD = "show_open_ad"
        private const val KEY_AD_EVEN_PRO = "show_ad_even_pro"
        private const val KEY_PRO = "is_pro_preview"
        private const val KEY_GRID = "is_grid_view"
        private const val KEY_SORT = "sort_option"
        private const val KEY_WM_ENABLED = "wm_enabled"
        private const val KEY_WM_TEXT = "wm_text"
        private const val KEY_WM_POS = "wm_pos"
        private const val KEY_WM_OPACITY = "wm_opacity"
        private const val KEY_WM_SIZE = "wm_size"
        private const val KEY_WM_COLOR = "wm_color"
    }
}

package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppAppearanceMode
import com.example.data.model.BrightnessEdge
import com.example.data.model.ReaderFont
import com.example.data.model.ReaderPreferences
import com.example.data.model.ReadingTheme
import com.example.data.model.SpreadMode
import com.example.data.model.TapZonePreset
import com.example.data.model.TranslateLang
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aurea_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val APP_APPEARANCE = stringPreferencesKey("app_appearance")
        val THEME = stringPreferencesKey("theme")
        val PAGE_ANIM = booleanPreferencesKey("page_turn_animation")
        val PAGE_SOUND = booleanPreferencesKey("page_turn_sound")
        val EINK_REFRESH = booleanPreferencesKey("eink_refresh")
        val FONT = stringPreferencesKey("font")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val LINE_HEIGHT = floatPreferencesKey("line_height")
        val H_MARGIN = floatPreferencesKey("h_margin")
        val JUSTIFIED = booleanPreferencesKey("justified")
        val SPREAD_MODE = stringPreferencesKey("spread_mode")
        val VOLUME_KEYS = booleanPreferencesKey("volume_keys")
        val BT_DOUBLE_TAP = booleanPreferencesKey("bt_double_tap")
        val TAP_ZONE = stringPreferencesKey("tap_zone")
        val BRIGHTNESS_EDGE = stringPreferencesKey("brightness_edge")
        val GESTURE_BRIGHTNESS = booleanPreferencesKey("gesture_brightness")
        val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
        val WARM_FILTER = floatPreferencesKey("warm_filter")
        val BREAK_REMINDER = intPreferencesKey("break_reminder_min")
        val INVERT_PDF = booleanPreferencesKey("invert_pdf")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
        val TTS_SPEED = floatPreferencesKey("tts_speed")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val TTS_VOICE = stringPreferencesKey("tts_voice")
        val TRANS_SRC = stringPreferencesKey("trans_src")
        val TRANS_DST = stringPreferencesKey("trans_dst")
        val AUDIO_SPEED = floatPreferencesKey("audio_speed")
        val GRID_MODE = booleanPreferencesKey("library_grid_mode")
    }

    val preferencesFlow: Flow<ReaderPreferences> = context.dataStore.data.map { prefs ->
        ReaderPreferences(
            appAppearanceMode = AppAppearanceMode.fromId(prefs[Keys.APP_APPEARANCE] ?: AppAppearanceMode.PAPER.id),
            theme = ReadingTheme.fromId(prefs[Keys.THEME] ?: ReadingTheme.PAPER.id),
            font = ReaderFont.fromId(prefs[Keys.FONT] ?: ReaderFont.LORA.id),
            fontSizeSp = prefs[Keys.FONT_SIZE] ?: 18f,
            lineHeightMultiplier = prefs[Keys.LINE_HEIGHT] ?: 1.60f,
            horizontalMarginDp = prefs[Keys.H_MARGIN] ?: 26f,
            justified = prefs[Keys.JUSTIFIED] ?: true,
            spreadMode = SpreadMode.fromId(prefs[Keys.SPREAD_MODE] ?: SpreadMode.AUTO.id),
            pageTurnAnimation = prefs[Keys.PAGE_ANIM] ?: true,
            pageTurnSound = prefs[Keys.PAGE_SOUND] ?: false,
            einkRefreshEnabled = prefs[Keys.EINK_REFRESH] ?: false,
            volumeKeysTurnPage = prefs[Keys.VOLUME_KEYS] ?: true,
            bluetoothDoubleTapEnabled = prefs[Keys.BT_DOUBLE_TAP] ?: true,
            tapZonePreset = TapZonePreset.fromId(prefs[Keys.TAP_ZONE] ?: TapZonePreset.CLASSIC.id),
            brightnessEdge = BrightnessEdge.fromId(prefs[Keys.BRIGHTNESS_EDGE] ?: BrightnessEdge.LEFT.id),
            gestureBrightnessEnabled = prefs[Keys.GESTURE_BRIGHTNESS] ?: true,
            readerBrightness = prefs[Keys.READER_BRIGHTNESS] ?: -1f,
            warmFilterStrength = prefs[Keys.WARM_FILTER] ?: 0f,
            breakReminderMinutes = prefs[Keys.BREAK_REMINDER] ?: 30,
            invertPdfInDarkMode = prefs[Keys.INVERT_PDF] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            autoScrollSpeed = prefs[Keys.AUTO_SCROLL_SPEED] ?: 1.0f,
            ttsSpeed = prefs[Keys.TTS_SPEED] ?: 1.0f,
            ttsPitch = prefs[Keys.TTS_PITCH] ?: 1.0f,
            ttsVoiceName = prefs[Keys.TTS_VOICE] ?: "",
            translateSourceLang = TranslateLang.fromCode(prefs[Keys.TRANS_SRC] ?: TranslateLang.ES.code),
            translateTargetLang = TranslateLang.fromCode(prefs[Keys.TRANS_DST] ?: TranslateLang.EN.code),
            audioSpeed = prefs[Keys.AUDIO_SPEED] ?: 1.0f,
            libraryGridMode = prefs[Keys.GRID_MODE] ?: true
        )
    }

    suspend fun updateAppAppearanceMode(mode: AppAppearanceMode) { context.dataStore.edit { it[Keys.APP_APPEARANCE] = mode.id } }
    suspend fun updatePageTurnAnimation(enabled: Boolean) { context.dataStore.edit { it[Keys.PAGE_ANIM] = enabled } }
    suspend fun updatePageTurnSound(enabled: Boolean) { context.dataStore.edit { it[Keys.PAGE_SOUND] = enabled } }
    suspend fun updateEinkRefresh(enabled: Boolean) { context.dataStore.edit { it[Keys.EINK_REFRESH] = enabled } }
    suspend fun updateTheme(theme: ReadingTheme) { context.dataStore.edit { it[Keys.THEME] = theme.id } }
    suspend fun updateFont(font: ReaderFont) { context.dataStore.edit { it[Keys.FONT] = font.id } }
    suspend fun updateFontSize(sizeSp: Float) { context.dataStore.edit { it[Keys.FONT_SIZE] = sizeSp.coerceIn(13f, 30f) } }
    suspend fun updateLineHeight(multiplier: Float) { context.dataStore.edit { it[Keys.LINE_HEIGHT] = multiplier.coerceIn(1.2f, 2.1f) } }
    suspend fun updateHorizontalMargin(marginDp: Float) { context.dataStore.edit { it[Keys.H_MARGIN] = marginDp.coerceIn(12f, 44f) } }
    suspend fun updateJustified(justified: Boolean) { context.dataStore.edit { it[Keys.JUSTIFIED] = justified } }
    suspend fun updateSpreadMode(mode: SpreadMode) { context.dataStore.edit { it[Keys.SPREAD_MODE] = mode.id } }
    suspend fun updateVolumeKeys(enabled: Boolean) { context.dataStore.edit { it[Keys.VOLUME_KEYS] = enabled } }
    suspend fun updateBluetoothDoubleTap(enabled: Boolean) { context.dataStore.edit { it[Keys.BT_DOUBLE_TAP] = enabled } }
    suspend fun updateTapZonePreset(preset: TapZonePreset) { context.dataStore.edit { it[Keys.TAP_ZONE] = preset.id } }
    suspend fun updateBrightnessEdge(edge: BrightnessEdge) {
        context.dataStore.edit {
            it[Keys.BRIGHTNESS_EDGE] = edge.id
            it[Keys.GESTURE_BRIGHTNESS] = edge != BrightnessEdge.OFF
        }
    }
    suspend fun updateGestureBrightness(enabled: Boolean) { context.dataStore.edit { it[Keys.GESTURE_BRIGHTNESS] = enabled } }
    suspend fun updateReaderBrightness(brightness: Float) { context.dataStore.edit { it[Keys.READER_BRIGHTNESS] = brightness } }
    suspend fun updateWarmFilter(strength: Float) { context.dataStore.edit { it[Keys.WARM_FILTER] = strength.coerceIn(0f, 0.65f) } }
    suspend fun updateBreakReminder(minutes: Int) { context.dataStore.edit { it[Keys.BREAK_REMINDER] = minutes.coerceAtLeast(0) } }
    suspend fun updateInvertPdf(enabled: Boolean) { context.dataStore.edit { it[Keys.INVERT_PDF] = enabled } }
    suspend fun updateKeepScreenOn(enabled: Boolean) { context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled } }
    suspend fun updateAutoScrollSpeed(speed: Float) { context.dataStore.edit { it[Keys.AUTO_SCROLL_SPEED] = speed.coerceIn(0.3f, 3.0f) } }
    suspend fun updateTtsSettings(speed: Float, pitch: Float, voiceName: String) {
        context.dataStore.edit {
            it[Keys.TTS_SPEED] = speed.coerceIn(0.6f, 2.0f)
            it[Keys.TTS_PITCH] = pitch.coerceIn(0.7f, 1.5f)
            it[Keys.TTS_VOICE] = voiceName
        }
    }
    suspend fun updateTranslateLangs(source: TranslateLang, target: TranslateLang) {
        context.dataStore.edit {
            it[Keys.TRANS_SRC] = source.code
            it[Keys.TRANS_DST] = target.code
        }
    }
    suspend fun updateAudioSpeed(speed: Float) { context.dataStore.edit { it[Keys.AUDIO_SPEED] = speed.coerceIn(0.5f, 2.5f) } }
    suspend fun updateLibraryGridMode(grid: Boolean) { context.dataStore.edit { it[Keys.GRID_MODE] = grid } }
}

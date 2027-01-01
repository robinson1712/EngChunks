package com.example.studyheros.ui.theme

import android.content.Context
import androidx.annotation.FontRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.studyheros.R
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.SettingsStore
import kotlinx.coroutines.launch
import com.example.studyheros.domain.ThemeMode

/** Bảng màu người dùng chọn: màu chủ đạo, nền chuyển sắc sáng/tối và các sắc phụ đi kèm. */
class AppPalette(
    val id: String,
    val name: String,
    val primary: Color,
    val primaryDark: Color,
    val skyTop: Color,
    val skyBottom: Color,
    val soft: Color,
    val secondaryContainer: Color,
    val line: Color,
    val nightTop: Color,
    val night: Color,
    val nightCard: Color,
    val darkContainer: Color,
)

val AppPalettes = listOf(
    AppPalette("blue", "Xanh dương", Blue600, Blue400, SkyTop, SkyBottom, BlueSoft, Color(0xFFC9DAFB), Line, NightTop, Night, NightCard, Color(0xFF263A66)),
    AppPalette("green", "Xanh lá", Color(0xFF2E8B57), Color(0xFF6FCF97), Color(0xFFD6F0DE), Color(0xFFF3FBF5), Color(0xFFE3F4E8), Color(0xFFBFE5CB), Color(0xFFDCEEE1), Color(0xFF12291C), Color(0xFF0C1A12), Color(0xFF1A2E22), Color(0xFF1F4A31)),
    AppPalette("teal", "Xanh ngọc", Color(0xFF0F9DA8), Color(0xFF5CD6DF), Color(0xFFD2F0F2), Color(0xFFF2FBFC), Color(0xFFDFF4F5), Color(0xFFB5E4E7), Color(0xFFD8EEF0), Color(0xFF10282B), Color(0xFF0B1A1C), Color(0xFF183033), Color(0xFF195A5F)),
    AppPalette("purple", "Tím", Color(0xFF7C4DDB), Color(0xFFB69BFF), Color(0xFFE6DCFB), Color(0xFFF8F5FF), Color(0xFFEEE8FC), Color(0xFFD7C8F7), Color(0xFFE8E1F7), Color(0xFF1E1838), Color(0xFF141026), Color(0xFF251E3F), Color(0xFF3A2D66)),
    AppPalette("pink", "Hồng", Color(0xFFE0457B), Color(0xFFFF8FB4), Color(0xFFFBDCE8), Color(0xFFFFF5F8), Color(0xFFFCE6EE), Color(0xFFF8C6D8), Color(0xFFF5E1E9), Color(0xFF2E1520), Color(0xFF1F0E16), Color(0xFF33202B), Color(0xFF5C2640)),
    AppPalette("orange", "Cam", Color(0xFFE8710A), Color(0xFFFFAA66), Color(0xFFFDE5CF), Color(0xFFFFF8F1), Color(0xFFFEEEDD), Color(0xFFFAD3AE), Color(0xFFF6E5D2), Color(0xFF2E2012), Color(0xFF1F150C), Color(0xFF332619), Color(0xFF5C3A18)),
)

/** Phông chữ người dùng chọn. [scale] phóng chữ lên cho phông có nét nhỏ, để cỡ nhìn ngang phông mặc định. */
class AppFont(val id: String, val name: String, val family: FontFamily, val scale: Float = 1f)

/** Phông một tệp có nhiều độ đậm (trục wght 400–700). */
@OptIn(ExperimentalTextApi::class)
private fun variable(@FontRes res: Int) = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
        .map { Font(res, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight))) },
)

/**
 * Trừ "Mặc định" (phông của máy), các phông đều nhúng trong res/font: phông "serif", "monospace" có sẵn bị một số máy
 * (OPPO, realme…) thay bằng một phông chung nên chọn kiểu nào cũng như nhau.
 * Nguồn: Google Fonts, giấy phép SIL OFL 1.1, đều có đủ dấu tiếng Việt.
 */
val AppFonts = listOf(
    AppFont("default", "Mặc định", FontFamily.Default),
    AppFont("handwriting", "Viết tay", FontFamily(Font(R.font.patrick_hand)), scale = 1.1f),
    AppFont("cursive", "Uốn lượn", variable(R.font.dancing_script), scale = 1.15f),
    AppFont("calligraphy", "Thư pháp", FontFamily(Font(R.font.charm_regular), Font(R.font.charm_bold, FontWeight.Bold)), scale = 1.1f),
    AppFont("brush", "Nét cọ", FontFamily(Font(R.font.pacifico))),
    AppFont("serif", "Có chân", variable(R.font.lora)),
)

/** Lựa chọn giao diện hiện tại; là state của Compose nên đổi là toàn app đổi theo ngay, và được lưu vào [SettingsStore]. */
// AI GỌI: MainActivity, StudyHerosTheme và các màn đọc màu; AppearanceRows gọi select;
//         AppStartup và LockScreenVocabViewModel gọi load
// ĐỌC/GHI: SettingsStore (paletteId, fontId, themeModeId); chỉ ở máy
object Appearance {
    var palette by mutableStateOf(AppPalettes.first())
        private set
    var font by mutableStateOf(AppFonts.first())
        private set
    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
        private set

    /** App đang ở giao diện tối không (theo lựa chọn sáng/tối, hoặc theo máy). */
    @Composable
    fun isDark(): Boolean = themeMode.isDark(isSystemInDarkTheme())

    /** Đọc lựa chọn đã lưu trong DataStore (gọi khi app khởi động). */
    suspend fun load(context: Context) {
        val s = SettingsStore(context).current()
        palette = AppPalettes.firstOrNull { it.id == s.paletteId } ?: AppPalettes.first()
        font = AppFonts.firstOrNull { it.id == s.fontId } ?: AppFonts.first()
        themeMode = ThemeMode.fromId(s.themeModeId)
    }

    // đổi giao diện ngay, ghi DataStore ở nền
    fun select(context: Context, p: AppPalette) { palette = p; AppScope.launch { SettingsStore(context).setPaletteId(p.id) } }
    fun select(context: Context, f: AppFont) { font = f; AppScope.launch { SettingsStore(context).setFontId(f.id) } }
    fun select(context: Context, m: ThemeMode) { themeMode = m; AppScope.launch { SettingsStore(context).setThemeModeId(m.id) } }
}

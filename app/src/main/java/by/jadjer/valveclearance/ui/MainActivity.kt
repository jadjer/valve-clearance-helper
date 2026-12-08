package by.jadjer.valveclearance.ui

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import by.jadjer.valveclearance.ValveClearanceApplication
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme
import by.jadjer.valveclearance.ui.theme.appColorScheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        applyWindowTheme()

        super.onCreate(savedInstanceState)

        val app = application as ValveClearanceApplication

        enableEdgeToEdge()

        setContent {
            ValveClearanceTheme {
                AppNavGraph(app)
            }
        }
    }

    /**
     * Тема окна задаётся кодом: XML-ресурсов цветов и стилей в проекте нет.
     *
     * Нужна только до первой отрисовки Compose — задаёт фон окна и убирает ActionBar,
     * который платформенная тема по умолчанию добавляет (панель приложения рисует Compose).
     * Фон берётся из той же цветовой схемы, что и сам интерфейс, поэтому вспышки
     * другого цвета при запуске нет ни в светлой, ни в тёмной теме.
     */
    private fun applyWindowTheme() {
        val darkTheme = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        setTheme(
            if (darkTheme) android.R.style.Theme_Material_NoActionBar
            else android.R.style.Theme_Material_Light_NoActionBar,
        )

        val windowBackground = appColorScheme(this, darkTheme).background
        window.setBackgroundDrawable(ColorDrawable(windowBackground.toArgb()))
    }
}

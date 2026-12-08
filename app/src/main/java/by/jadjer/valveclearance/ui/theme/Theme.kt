package by.jadjer.valveclearance.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Формы Material 3 Expressive: заметно более скруглённые углы, чем в классическом M3.
 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

/**
 * Доступна ли динамическая палитра (Material You) на этом устройстве.
 */
private val supportsDynamicColor: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Цветовая схема приложения: динамическая палитра из обоев на Android 12+, иначе —
 * встроенная экспрессивная схема.
 *
 * Функция не композиционная, поэтому её можно вызвать до первой композиции: например,
 * чтобы задать цвет фона окна в [by.jadjer.valveclearance.ui.MainActivity]. XML-ресурсы
 * цветов и тем в проекте не используются — единственный источник цветов это этот файл
 * и [androidx.compose.material3.MaterialTheme].
 *
 * @param darkTheme использовать тёмную схему.
 * @param dynamicColor включить динамические цвета (Android 12+).
 */
fun appColorScheme(
    context: Context,
    darkTheme: Boolean,
    dynamicColor: Boolean = true,
): ColorScheme {
    val useDynamicColor = dynamicColor && supportsDynamicColor
    return when {
        useDynamicColor -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> darkColorScheme()
        else -> expressiveLightColorScheme()
    }
}

/**
 * Тема приложения на базе Material 3 Expressive.
 *
 * На Android 12+ берёт динамическую палитру из обоев пользователя, иначе — встроенную
 * экспрессивную схему. Набор motion-спеков тоже экспрессивный: анимации компонентов
 * пружинные и «живые», как в актуальном Material Design.
 *
 * @param darkTheme использовать тёмную схему.
 * @param dynamicColor включить динамические цвета (Android 12+).
 */
@Composable
fun ValveClearanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current

    MaterialExpressiveTheme(
        colorScheme = appColorScheme(context, darkTheme, dynamicColor),
        motionScheme = MotionScheme.expressive(),
        shapes = AppShapes,
        content = content,
    )
}

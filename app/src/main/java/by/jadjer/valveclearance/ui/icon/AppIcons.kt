package by.jadjer.valveclearance.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Локальный набор иконок Material Symbols.
 *
 * Заменяет устаревший артефакт `androidx.compose.material:material-icons-core`,
 * который заморожен на версии 1.7.8 и больше не получает обновлений.
 * Иконки описаны как [ImageVector], поэтому не тянут лишних ресурсов и классов.
 */
object AppIcons {

    /** "add" — плюс. */
    val Add: ImageVector by lazy {
        filledIcon("Add", "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
    }

    /** "remove" — минус. */
    val Remove: ImageVector by lazy {
        filledIcon("Remove", "M19,13H5v-2h14v2z")
    }

    /** "edit" — карандаш. */
    val Edit: ImageVector by lazy {
        filledIcon(
            name = "Edit",
            pathData = "M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25z" +
                "M20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34" +
                "c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z",
        )
    }

    /** "delete" — корзина. */
    val Delete: ImageVector by lazy {
        filledIcon(
            name = "Delete",
            pathData = "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12z" +
                "M19,4h-3.5l-1,-1h-5l-1,1H5v2h14V4z",
        )
    }

    /** "warning" — треугольник с восклицательным знаком. */
    val Warning: ImageVector by lazy {
        filledIcon("Warning", "M1,21h22L12,2 1,21zM13,18h-2v-2h2v2zM13,14h-2v-4h2v4z")
    }

    /** "check" — галочка. */
    val Check: ImageVector by lazy {
        filledIcon("Check", "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z")
    }

    /** "arrow_back" — зеркалится в RTL-локалях. */
    val ArrowBack: ImageVector by lazy {
        filledIcon("ArrowBack", "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z", autoMirror = true)
    }

    /** "arrow_forward" — зеркалится в RTL-локалях. */
    val ArrowForward: ImageVector by lazy {
        filledIcon("ArrowForward", "M12,4l-1.41,1.41L16.17,11H4v2h12.17l-5.58,5.59L12,20l8,-8z", autoMirror = true)
    }

    /** "chevron_right" — указатель на переход, зеркалится в RTL-локалях. */
    val ChevronRight: ImageVector by lazy {
        filledIcon("ChevronRight", "M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z", autoMirror = true)
    }

    /** "backspace" — стереть последний символ в экранной клавиатуре. */
    val Backspace: ImageVector by lazy {
        filledIcon(
            name = "Backspace",
            pathData = "M22,3H7c-0.69,0 -1.23,0.35 -1.59,0.88L0,12l5.41,8.11" +
                "c0.36,0.53 0.9,0.89 1.59,0.89h15c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2z" +
                "M19,15.59L17.59,17 14,13.41 10.41,17 9,15.59 12.59,12 9,8.41 10.41,7" +
                "14,10.59 17.59,7 19,8.41 15.41,12 19,15.59z",
        )
    }

    private fun filledIcon(
        name: String,
        pathData: String,
        autoMirror: Boolean = false,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).apply {
        addPath(
            pathData = addPathNodes(pathData),
            fill = SolidColor(Color.Black),
        )
    }.build()
}

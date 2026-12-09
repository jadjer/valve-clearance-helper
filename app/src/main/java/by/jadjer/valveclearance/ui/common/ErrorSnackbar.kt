package by.jadjer.valveclearance.ui.common

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

/**
 * Готовит состояние снекбара и показывает сообщение об ошибке один раз.
 *
 * Заменяет четыре копии одной и той же связки «`SnackbarHostState` +
 * `LaunchedEffect` + сброс флага в ViewModel», которые были разбросаны по
 * экранам замеров, формы, инструкций и истории. Важен именно сброс: без него
 * сообщение возвращалось бы при каждом возврате на экран.
 *
 * @param visible есть ли сейчас ошибка, которую надо показать.
 * @param message текст сообщения.
 * @param onConsumed вызывается после показа — здесь ошибка сбрасывается,
 * чтобы следующее событие снова её подняло.
 * @return состояние, которое передаётся в слот `snackbarHost` каркаса экрана.
 */
@Composable
fun rememberErrorSnackbar(
    visible: Boolean,
    message: String,
    onConsumed: () -> Unit,
): SnackbarHostState {
    val host = remember { SnackbarHostState() }
    LaunchedEffect(visible, message) {
        if (visible) {
            host.showSnackbar(message)
            onConsumed()
        }
    }
    return host
}
package by.jadjer.valveclearance.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import by.jadjer.valveclearance.R

/**
 * Диалог подтверждения необратимого действия.
 *
 * В проекте так подтверждают удаление — и записи замера, и целого транспорта
 * вместе с его историей. Отличаются только строки, структура одна, поэтому
 * кнопка «отмена» берётся из общих ресурсов: диалог нельзя случайно оставить
 * без возможности отказаться.
 *
 * @param title заголовок диалога.
 * @param message чем именно рискует пользователь.
 * @param confirmText подпись подтверждающего действия.
 * @param onConfirm подтверждение: закрытие диалога и само удаление делает вызывающий.
 * @param onDismiss отказ или закрытие диалога мимо него.
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
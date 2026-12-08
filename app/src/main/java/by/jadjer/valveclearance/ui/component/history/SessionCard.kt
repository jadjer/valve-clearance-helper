package by.jadjer.valveclearance.ui.component.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.repository.MeasurementSession
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.SessionStatus
import by.jadjer.valveclearance.domain.repository.SessionVerdict
import by.jadjer.valveclearance.domain.repository.verdict
import by.jadjer.valveclearance.ui.common.SelectionIndicator
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme
import by.jadjer.valveclearance.utils.formatTimestamp

/**
 * Цвета, которыми вердикт записи красит карточку.
 *
 * @property containerColor заливка карточки.
 * @property accentColor цвет рамки — он же акцент вердикта.
 */
private data class SessionVerdictStyle(
    val containerColor: Color,
    val accentColor: Color,
)

/**
 * Одно описание того, как вердикт красит карточку.
 *
 * Раньше `when (verdict)` был выписан дважды — на заливку и на цвет рамки, — и при
 * любой правке цвета могли разъехаться. Здесь заливка и рамка считаются одной
 * функцией: акцент вердикта и есть цвет его рамки.
 *
 * Приоритеты те же, что были: отметка важнее вердикта, затем незавершённый замер,
 * затем ожидание регулировки, затем нейтральная заливка. В обычном списке рамки
 * нет совсем, в режиме выбора она проявляется контуром.
 */
@Composable
private fun sessionVerdictStyle(
    verdict: SessionVerdict,
    selectionMode: Boolean,
    selected: Boolean,
): SessionVerdictStyle {
    val colors = MaterialTheme.colorScheme
    return when {
        // Отметка важнее вердикта: выбранная запись должна быть видна сразу.
        selectionMode && selected -> SessionVerdictStyle(colors.primaryContainer, colors.primary)
        verdict == SessionVerdict.IN_PROGRESS -> SessionVerdictStyle(
            containerColor = colors.secondaryContainer,
            accentColor = colors.secondary,
        )

        verdict == SessionVerdict.NEEDS_ADJUSTMENT -> SessionVerdictStyle(
            containerColor = colors.tertiaryContainer,
            accentColor = colors.tertiary,
        )

        // Вне выбора контур не нужен: карточка не должна «звенеть» рамкой.
        selectionMode -> SessionVerdictStyle(colors.surfaceContainer, colors.outlineVariant)
        else -> SessionVerdictStyle(colors.surfaceContainer, Color.Transparent)
    }
}

/**
 * Карточка записи истории.
 *
 * Нажатие открывает зазоры на редактирование: оттуда их можно сохранить или
 * перейти к вводу шайб. Долгое нажатие — вход в режим выбора: карточка сразу
 * отмечается, у всех карточек проявляются индикаторы отметки, а действия на них
 * гаснут. Размер карточки при этом не меняется. Регулировка остаётся кнопкой
 * на самой карточке.
 */
@Composable
fun SessionCard(
    session: MeasurementSession,
    onOpenDetails: () -> Unit,
    onAdjust: () -> Unit,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onStartSelection: () -> Unit = {},
    onToggleSelection: () -> Unit = {},
) {
    val verdict = session.verdict
    val shape = MaterialTheme.shapes.large
    val haptic = LocalHapticFeedback.current

    // В режиме выбора карточка перестаёт быть действием: нажатие только отмечает
    // запись, повторное долгое нажатие ничего нового не открывает.
    val interaction = if (selectionMode) {
        Modifier.toggleable(
            value = selected,
            role = Role.Checkbox,
            onValueChange = { onToggleSelection() },
        )
    } else {
        Modifier.combinedClickable(
            onClick = onOpenDetails,
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onStartSelection()
            },
        )
    }

    // Заливка и рамка переключаются плавно: режим выбора меняет вид, но не геометрию.
    // Цвета берутся из одного описания вердикта, поэтому заливка и рамка не разъедутся.
    val verdictStyle = sessionVerdictStyle(verdict, selectionMode, selected)
    val containerColor by animateColorAsState(
        targetValue = verdictStyle.containerColor,
        label = "sessionContainerColor",
    )
    val borderColor by animateColorAsState(
        targetValue = verdictStyle.accentColor,
        label = "sessionBorderColor",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selectionMode && selected) 2.dp else 1.dp,
        label = "sessionBorderWidth",
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            // Clip до combinedClickable: иначе волна нажатия вылезает за скруглённые углы.
            .clip(shape)
            .then(interaction),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(borderWidth, borderColor),
        shape = shape,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
        ) {
            // Место под индикатор занято всегда, а в обычном списке он прозрачный:
            // карточка не меняет ни высоту, ни положение текста при выборе.
            SelectionIndicator(
                visible = selectionMode,
                selected = selected,
                // Центр индикатора совпадает с центром строки заголовка.
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatTimestamp(session.timestamp),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    SessionBadge(verdict = verdict)
                }

                // Действия не прячутся в режиме выбора, а гаснут: скрытая кнопка
                // укорачивала бы карточку.
                when (verdict) {
                    SessionVerdict.IN_PROGRESS -> {
                        Text(
                            text = stringResource(R.string.draft_stage_clearances),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(onClick = onOpenDetails, enabled = !selectionMode) {
                                Text(stringResource(R.string.resume_measurement))
                            }
                        }
                    }

                    SessionVerdict.NEEDS_ADJUSTMENT -> {
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FilledTonalButton(onClick = onAdjust, enabled = !selectionMode) {
                                Text(stringResource(R.string.action_adjust))
                            }
                        }
                    }

                    SessionVerdict.WITHIN_TOLERANCE,
                    SessionVerdict.ADJUSTED,
                    -> Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Долгое нажатие теперь занимает выбор, поэтому регулировка
                        // закрытых записей остаётся отдельной кнопкой.
                        TextButton(onClick = onAdjust, enabled = !selectionMode) {
                            Text(stringResource(R.string.action_adjust))
                        }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 380, heightDp = 520)
@Composable
private fun SessionCardsPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Ждёт регулировки — кнопка «Регулировать» и долгое нажатие для выбора.
            SessionCard(
                session = MeasurementSession(
                    id = 1L,
                    vehicleId = 1L,
                    timestamp = 1_700_000_000_000L,
                    status = SessionStatus.DRAFT,
                    stage = MeasurementStage.SHIMS,
                ),
                onOpenDetails = {},
                onAdjust = {},
            )
            // Замер не доведён до конца.
            SessionCard(
                session = MeasurementSession(
                    id = 2L,
                    vehicleId = 1L,
                    timestamp = 1_700_000_000_000L,
                    status = SessionStatus.DRAFT,
                    stage = MeasurementStage.CLEARANCES,
                ),
                onOpenDetails = {},
                onAdjust = {},
            )
            // Всё в норме: регулировка не требуется.
            SessionCard(
                session = MeasurementSession(
                    id = 3L,
                    vehicleId = 1L,
                    timestamp = 1_700_000_000_000L,
                    status = SessionStatus.NO_ADJUSTMENT,
                    stage = MeasurementStage.CLEARANCES,
                ),
                onOpenDetails = {},
                onAdjust = {},
            )
            // Отрегулировано по инструкциям.
            SessionCard(
                session = MeasurementSession(
                    id = 4L,
                    vehicleId = 1L,
                    timestamp = 1_700_000_000_000L,
                    status = SessionStatus.COMPLETED,
                ),
                onOpenDetails = {},
                onAdjust = {},
            )
        }
    }
}

@Preview(widthDp = 380, heightDp = 420)
@Composable
private fun SessionSelectionPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Обычный вид: индикатор прозрачный, но место под него занято.
            SessionCard(
                session = MeasurementSession(
                    id = 1L,
                    vehicleId = 1L,
                    timestamp = 1_700_000_000_000L,
                    status = SessionStatus.DRAFT,
                    stage = MeasurementStage.SHIMS,
                ),
                onOpenDetails = {},
                onAdjust = {},
            )
            // Та же запись в режиме выбора: размер и текст на месте, меняется только вид.
            SessionCard(
                session = MeasurementSession(
                    id = 2L,
                    vehicleId = 1L,
                    timestamp = 1_700_000_000_000L,
                    status = SessionStatus.DRAFT,
                    stage = MeasurementStage.SHIMS,
                ),
                onOpenDetails = {},
                onAdjust = {},
                selectionMode = true,
                selected = true,
                onToggleSelection = {},
            )
            // Неотмеченная запись рядом: индикатор пустой, действия погашены.
            SessionCard(
                session = MeasurementSession(
                    id = 3L,
                    vehicleId = 1L,
                    timestamp = 1_700_000_000_000L,
                    status = SessionStatus.DRAFT,
                    stage = MeasurementStage.SHIMS,
                ),
                onOpenDetails = {},
                onAdjust = {},
                selectionMode = true,
            )
        }
    }
}

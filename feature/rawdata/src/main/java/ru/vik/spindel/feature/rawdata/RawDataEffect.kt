package ru.vik.spindel.feature.rawdata

import ru.vik.spindel.core.designsystem.UiText

/** Одноразовые побочные эффекты экрана [RawDataScreen]. */
sealed interface RawDataEffect {
    /** Показать пользователю сообщение об ошибке. */
    data class ShowError(val message: UiText) : RawDataEffect
}
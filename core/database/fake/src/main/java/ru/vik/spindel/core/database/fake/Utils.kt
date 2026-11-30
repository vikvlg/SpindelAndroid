package ru.vik.spindel.core.database.fake

import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Имитация внутренних задержек при работе с локальной БД. **/
internal suspend fun simulateDbDelay() = delay(2000.milliseconds)

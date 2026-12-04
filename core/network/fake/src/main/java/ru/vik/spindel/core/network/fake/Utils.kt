package ru.vik.spindel.core.network.fake

import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Имитация внутренних задержек при работе с сетью. **/
internal suspend fun simulateNetDelay() = delay(1500.milliseconds)

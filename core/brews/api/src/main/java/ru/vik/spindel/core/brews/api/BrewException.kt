package ru.vik.spindel.core.brews.api

/**
 * Исключения репозитория варок.
 *
 * Несут техническую (отладочную) информацию для диагностики.
 * Маппинг в понятные пользователю сообщения должен выполняться на UI-слое.
 */
sealed class BrewException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** Варка не найдена в локальном хранилище. */
    class NotFound(brewId: Long) : BrewException("Brew not found: id=$brewId")

    /** Статистика по варке не найдена в локальном хранилище. */
    class StatsNotFound(brewId: Long) : BrewException("Brew stats not found: id=$brewId")

    /** Ошибка обращения к удалённому источнику данных. */
    class Network(cause: Throwable?) :
        BrewException("Failed to fetch brews from remote data source", cause)

    /** Ошибка обращения к локальному хранилищу. */
    class Storage(cause: Throwable?) :
        BrewException("Failed to save brews to local storage", cause)
}
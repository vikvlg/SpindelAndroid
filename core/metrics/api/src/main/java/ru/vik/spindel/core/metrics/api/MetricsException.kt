package ru.vik.spindel.core.metrics.api

/**
 * Исключения репозитория метрик.
 *
 * Несут техническую (отладочную) информацию для диагностики.
 * Маппинг в понятные пользователю сообщения должен выполняться на UI-слое.
 */
sealed class MetricsException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** Ошибка обращения к удалённому источнику данных. */
    class Network(cause: Throwable?) :
        MetricsException("Failed to fetch metrics from remote data source", cause)

    /** Ошибка обращения к локальному хранилищу. */
    class Storage(cause: Throwable?) :
        MetricsException("Failed to save metrics to local storage", cause)
}
package ru.vik.spindel.core.network.api

import ru.vik.spindel.core.brews.api.Brew

/** Удаленный источник данных для работы с варками. **/
interface BrewsRemoteDataSource {
    //fun createBrew(): BrewDto
    suspend fun getBrew(brewId: Long): Result<Brew>
    suspend fun getBrewList(): Result<List<Brew>>
}
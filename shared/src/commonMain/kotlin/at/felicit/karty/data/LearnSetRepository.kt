package at.felicit.karty.data

import at.felicit.karty.db.KartyDatabase
import at.felicit.karty.model.LearnSet
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface LearnSetRepository {
    fun observeLearnSets(): Flow<List<LearnSet>>
    suspend fun createLearnSet(name: String): LearnSet
    suspend fun deleteLearnSet(id: String)
}

class LearnSetRepositoryImpl(
    private val database: KartyDatabase
) : LearnSetRepository {

    override fun observeLearnSets(): Flow<List<LearnSet>> =
        database.learnSetQueries.selectAllLearnSets()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { LearnSet(it.id, it.name, it.createdAt) } }

    @OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
    override suspend fun createLearnSet(name: String): LearnSet {
        val learnSet = LearnSet(
            id = Uuid.random().toString(),
            name = name,
            createdAt = Clock.System.now().toEpochMilliseconds()
        )
        database.learnSetQueries.insertLearnSet(learnSet.id, learnSet.name, learnSet.createdAt)
        return learnSet
    }

    override suspend fun deleteLearnSet(id: String) {
        database.transaction {
            database.flashcardQueries.deleteFlashcardsForSet(id)
            database.studyPlanQueries.deleteStudyPlanLearnSetsForLearnSet(id)
            database.learnSetQueries.deleteLearnSet(id)
        }
    }
}

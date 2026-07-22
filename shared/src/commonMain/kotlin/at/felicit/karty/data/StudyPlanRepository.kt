package at.felicit.karty.data

import at.felicit.karty.db.KartyDatabase
import at.felicit.karty.model.StudyPlan
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface StudyPlanRepository {
    fun observeStudyPlans(): Flow<List<StudyPlan>>
    suspend fun createStudyPlan(name: String, targetDate: Long, learnSetIds: List<String>): StudyPlan
    suspend fun deleteStudyPlan(id: String)
}

class StudyPlanRepositoryImpl(
    private val database: KartyDatabase
) : StudyPlanRepository {

    override fun observeStudyPlans(): Flow<List<StudyPlan>> =
        database.studyPlanQueries.selectAllStudyPlans()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    StudyPlan(
                        id = row.id,
                        name = row.name,
                        targetDate = row.targetDate,
                        createdAt = row.createdAt,
                        learnSetIds = database.studyPlanQueries
                            .selectLearnSetIdsForPlan(row.id)
                            .executeAsList()
                    )
                }
            }

    @OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
    override suspend fun createStudyPlan(
        name: String,
        targetDate: Long,
        learnSetIds: List<String>
    ): StudyPlan {
        val plan = StudyPlan(
            id = Uuid.random().toString(),
            name = name,
            targetDate = targetDate,
            createdAt = Clock.System.now().toEpochMilliseconds(),
            learnSetIds = learnSetIds
        )
        database.transaction {
            database.studyPlanQueries.insertStudyPlan(plan.id, plan.name, plan.targetDate, plan.createdAt)
            learnSetIds.forEach { learnSetId ->
                database.studyPlanQueries.insertStudyPlanLearnSet(plan.id, learnSetId)
            }
        }
        return plan
    }

    override suspend fun deleteStudyPlan(id: String) {
        database.transaction {
            database.studyPlanQueries.deleteStudyPlanLearnSets(id)
            database.studyPlanQueries.deleteStudyPlan(id)
        }
    }
}

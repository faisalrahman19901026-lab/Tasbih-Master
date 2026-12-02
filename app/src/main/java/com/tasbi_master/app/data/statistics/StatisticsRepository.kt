package com.tasbi_master.app.data.statistics

import com.tasbi_master.app.data.local.db.TasbiDatabase
import com.tasbi_master.app.data.local.db.entity.CountEventEntity
import com.tasbi_master.app.data.local.db.entity.SessionEntity
import com.tasbi_master.app.data.local.db.entity.CounterEntity

class StatisticsRepository(private val database: TasbiDatabase) {
    suspend fun counters(): List<CounterEntity> = database.counterDao().getAll()

    suspend fun events(counterId: String?, sinceMillis: Long): List<CountEventEntity> =
        database.countEventDao().getEvents(counterId, sinceMillis)

    suspend fun sessions(counterId: String?): List<SessionEntity> =
        database.sessionDao().getSessions(counterId)
}
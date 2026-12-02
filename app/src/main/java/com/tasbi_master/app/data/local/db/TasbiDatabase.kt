package com.tasbi_master.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tasbi_master.app.core.model.defaultDhikrCounters
import com.tasbi_master.app.data.local.db.dao.CountEventDao
import com.tasbi_master.app.data.local.db.dao.CounterDao
import com.tasbi_master.app.data.local.db.dao.SessionDao
import com.tasbi_master.app.data.local.db.entity.CounterEntity
import com.tasbi_master.app.data.local.db.entity.CountEventEntity
import com.tasbi_master.app.data.local.db.entity.SessionEntity
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Room database for TASBI. Room is the source of truth for V1.
 *
 * Starter counters are inserted exactly once by [seedCallback] when the database
 * file is created, so a user who intentionally deletes every counter will never
 * be re-seeded.
 */
@Database(
    entities = [
        CounterEntity::class,
        CountEventEntity::class,
        SessionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TasbiDatabase : RoomDatabase() {
    abstract fun counterDao(): CounterDao
    abstract fun countEventDao(): CountEventDao
    abstract fun sessionDao(): SessionDao

    companion object {
        const val NAME = "tasbi.db"

        private val instanceRef = AtomicReference<TasbiDatabase?>()
        private val lock = Mutex()

        fun getInstance(context: Context): TasbiDatabase {
            instanceRef.get()?.let { return it }
            return runBlocking {
                lock.withLock {
                    instanceRef.get()?.let { return@withLock it }
                    val instance = Room.databaseBuilder(
                        context.applicationContext,
                        TasbiDatabase::class.java,
                        NAME
                    )
                        .addCallback(seedCallback)
                        .build()
                    instanceRef.set(instance)
                    instance
                }
            }
        }

        private val seedCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                val seed = defaultDhikrCounters
                db.beginTransaction()
                try {
                    seed.forEachIndexed { index, preset ->
                        db.execSQL(
                            """
                            INSERT INTO counters
                            (id, name, arabicText, target, count, completedRounds, sortOrder, isActive, isArchived, createdAt, updatedAt)
                            VALUES (?, ?, ?, ?, 0, 0, ?, ?, 0, ?, ?)
                            """.trimIndent(),
                            arrayOf<Any?>(
                                preset.id,
                                preset.name,
                                preset.arabicText,
                                preset.target,
                                index,
                                if (index == 0) 1 else 0,
                                now,
                                now
                            )
                        )
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
    }
}
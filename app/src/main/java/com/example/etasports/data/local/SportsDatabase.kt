package com.example.etasports.data.local

import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.Upsert
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.example.etasports.domain.model.Benchmark
import com.example.etasports.domain.model.SetEntry
import kotlinx.coroutines.flow.Flow

/**
 * Everything trained and measured. Settings are not in here but in
 * `SettingsStore`: they are one small record, read before the first frame.
 */
@Database(
    entities = [Benchmark::class, SetEntry::class],
    version = 3,
    exportSchema = true,
)
abstract class SportsDatabase : RoomDatabase() {
    abstract fun trainingDao(): TrainingDao

    companion object {
        const val NAME = "eta_sports.db"
    }
}

/** Version 2: the band a pull-up test was done on. Old tests were without one. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `benchmarks` ADD COLUMN `assistKg` INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE `benchmarks` ADD COLUMN `assistLabel` TEXT NOT NULL DEFAULT ''")
    }
}

/** Version 3: the squat ladder's stage, and a second side for tests by side. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `benchmarks` ADD COLUMN `level` INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE `benchmarks` ADD COLUMN `rightValue` INTEGER NOT NULL DEFAULT -1")
    }
}

@Dao
interface TrainingDao {

    @Upsert
    suspend fun upsertBenchmark(benchmark: Benchmark)

    @Query("DELETE FROM benchmarks WHERE id = :id")
    suspend fun deleteBenchmark(id: String)

    /** Oldest first, the order the charts draw them in. */
    @Query("SELECT * FROM benchmarks ORDER BY epochDay, createdAt")
    fun observeBenchmarks(): Flow<List<Benchmark>>

    @Query("SELECT * FROM benchmarks ORDER BY epochDay, createdAt")
    suspend fun benchmarks(): List<Benchmark>

    @Upsert
    suspend fun upsertSet(set: SetEntry)

    @Query("DELETE FROM sets WHERE id = :id")
    suspend fun deleteSet(id: String)

    @Query("SELECT * FROM sets ORDER BY epochDay, createdAt")
    fun observeSets(): Flow<List<SetEntry>>

    @Query("SELECT * FROM sets ORDER BY epochDay, createdAt")
    suspend fun sets(): List<SetEntry>
}

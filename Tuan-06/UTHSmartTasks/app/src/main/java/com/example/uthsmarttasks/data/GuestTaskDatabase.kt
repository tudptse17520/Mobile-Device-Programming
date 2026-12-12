package com.example.uthsmarttasks.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import com.example.uthsmarttasks.model.SampleTasks
import com.example.uthsmarttasks.model.Subtask
import com.example.uthsmarttasks.model.Task
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Entity(tableName = "guest_tasks", primaryKeys = ["source", "id"])
internal data class GuestTaskRow(
    val source: String,
    @Embedded val task: Task,
    val editedLocally: Boolean = false,
    val deleted: Boolean = false,
    val remoteId: Int? = null
) {
    companion object {
        const val DEMO = "demo"
        const val TRY_APPS = "try_apps"
    }
}

@Entity(tableName = "initialized_sources")
internal data class InitializedSource(@PrimaryKey val source: String)

internal class SubtaskConverter {
    private val gson = Gson()
    private val listType = object : TypeToken<List<Subtask>>() {}.type

    @TypeConverter
    fun encode(items: List<Subtask>): String = gson.toJson(items, listType)

    @TypeConverter
    fun decode(json: String): List<Subtask> = gson.fromJson(json, listType)
}

@Dao
internal abstract class GuestTaskDao {
    @Query("SELECT * FROM guest_tasks WHERE source = :source ORDER BY date, time, id")
    abstract suspend fun load(source: String): List<GuestTaskRow>

    @Upsert
    abstract suspend fun save(row: GuestTaskRow)

    @Insert
    protected abstract suspend fun insertAll(rows: List<GuestTaskRow>)

    @Query("DELETE FROM guest_tasks WHERE source = :source AND id = :id")
    abstract suspend fun delete(source: String, id: Int)

    @Query("DELETE FROM guest_tasks WHERE source = 'try_apps' AND editedLocally = 0")
    protected abstract suspend fun clearServerRows()

    @Query("SELECT EXISTS(SELECT 1 FROM initialized_sources WHERE source = 'demo')")
    protected abstract suspend fun isDemoInitialized(): Boolean

    @Insert
    protected abstract suspend fun markInitialized(source: InitializedSource)

    @Transaction
    open suspend fun loadDemo(): List<Task> {
        if (!isDemoInitialized()) {
            insertAll(SampleTasks.items.map { GuestTaskRow(GuestTaskRow.DEMO, it) })
            markInitialized(InitializedSource(GuestTaskRow.DEMO))
        }
        return load(GuestTaskRow.DEMO).map { it.task }
    }

    @Transaction
    open suspend fun replaceServerRows(rows: List<GuestTaskRow>) {
        clearServerRows()
        insertAll(rows)
    }
}

@Database(entities = [GuestTaskRow::class, InitializedSource::class], version = 1)
@TypeConverters(SubtaskConverter::class)
internal abstract class GuestTaskDatabase : RoomDatabase() {
    abstract fun tasks(): GuestTaskDao

    companion object {
        @Volatile private var instance: GuestTaskDatabase? = null

        fun get(context: Context): GuestTaskDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, GuestTaskDatabase::class.java, "uth_guest_tasks.db"
            ).build().also { instance = it }
        }
    }
}

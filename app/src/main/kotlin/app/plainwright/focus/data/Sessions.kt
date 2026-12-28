package app.plainwright.focus.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** One stretch of focus: when it ran, and how much of it was focus, without the pauses. Breaks aren't kept. */
@Entity(tableName = "sessions", indices = [Index("startedAt")])
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long,
    val focused: Long,
    val planned: Long,
    val tag: String,
    /** False when it was stopped before its time was up. */
    val finished: Boolean,
)

@Dao
interface SessionDao {
    @Insert suspend fun add(session: Session): Long

    @Delete suspend fun remove(session: Session)

    @Query("SELECT * FROM sessions WHERE startedAt >= :from ORDER BY startedAt DESC")
    fun since(from: Long): Flow<List<Session>>
}

/** The sessions, stored only on this phone. Never change an old version's layout: add a migration instead. */
@Database(entities = [Session::class], version = 1, exportSchema = true)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun sessions(): SessionDao

    companion object {
        fun create(context: Context): FocusDatabase = Room.databaseBuilder(context, FocusDatabase::class.java, "focus.db").build()
    }
}

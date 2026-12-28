package app.plainwright.focus.data

import android.content.Context
import androidx.room.ColumnInfo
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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** One stretch of focus: when it ran, and how much of it was focus, without the pauses. Breaks aren't kept. */
@Entity(tableName = "sessions", indices = [Index("startedAt")])
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long,
    val focused: Long,
    /** How long it was meant to be; 0 for one that counted up. */
    val planned: Long,
    val tag: String,
    /** False when it was stopped before its time was up. */
    val finished: Boolean,
    /** What someone said they would do; may be empty. */
    @ColumnInfo(defaultValue = "") val note: String = "",
)

@Dao
interface SessionDao {
    @Insert suspend fun add(session: Session): Long

    @Insert suspend fun addAll(sessions: List<Session>)

    @Query("SELECT * FROM sessions ORDER BY startedAt")
    suspend fun all(): List<Session>

    @Delete suspend fun remove(session: Session)

    @Query("SELECT * FROM sessions WHERE startedAt >= :from ORDER BY startedAt DESC")
    fun since(from: Long): Flow<List<Session>>

    @Query("SELECT * FROM sessions WHERE startedAt >= :from AND startedAt < :until ORDER BY startedAt")
    fun between(from: Long, until: Long): Flow<List<Session>>

    /** How long was focused from then on. */
    @Query("SELECT COALESCE(SUM(focused), 0) FROM sessions WHERE startedAt >= :from")
    suspend fun total(from: Long): Long

    /** How many there are; it speaks up whenever one is added or deleted. */
    @Query("SELECT COUNT(*) FROM sessions")
    fun count(): Flow<Int>
}

/** The sessions, stored only on this phone. Never change an old version's layout: add a migration instead. */
@Database(entities = [Session::class], version = 2, exportSchema = true)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun sessions(): SessionDao

    companion object {
        fun create(context: Context): FocusDatabase = Room.databaseBuilder(context, FocusDatabase::class.java, "focus.db").addMigrations(NOTES).build()

        /** From 0.1.0 on, a session can have a name. */
        private val NOTES = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) = db.execSQL("ALTER TABLE sessions ADD COLUMN note TEXT NOT NULL DEFAULT ''")
        }
    }
}

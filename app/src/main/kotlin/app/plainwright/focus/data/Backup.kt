package app.plainwright.focus.data

import app.plainwright.focus.model.Kept
import app.plainwright.focus.model.Lengths
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * A FocusWright backup: one JSON file with every session, your tags and your timers. The layout is shared by all Plainwright apps: `format`
 * is always "plainwright-backup", `app` says which app wrote it, and `formatVersion` goes up only when an older app could no longer
 * read the file correctly.
 */
object Backup {
    const val MIME_TYPE = "application/json"
    private const val FORMAT = "plainwright-backup"
    private const val APP = "focuswright"
    private const val VERSION = 1
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

    class Contents(val sessions: List<Session>, val tags: List<String>, val timers: List<Kept>)

    sealed interface Read {
        class Ok(val contents: Contents) : Read
        data object NotABackup : Read
        data object OtherApp : Read
        data object Newer : Read
        data object Damaged : Read
    }

    fun fileName(now: Long, zone: ZoneId = ZoneId.systemDefault()): String = "FocusWright backup ${Instant.ofEpochMilli(now).atZone(zone).toLocalDate()}.json"

    fun write(contents: Contents, version: String, now: Long): String = json.encodeToString(
        BackupFile.serializer(),
        BackupFile(
            FORMAT, VERSION, APP, version, Instant.ofEpochMilli(now).toString(),
            contents.sessions.map { BackupSession(it.startedAt, it.endedAt, it.focused, it.planned, it.tag, it.finished, it.note) },
            contents.tags,
            contents.timers.map { BackupTimer(it.name, it.lengths.focus, it.lengths.short, it.lengths.long, it.lengths.rounds) },
        ),
    )

    /** Never throws. */
    fun read(text: String): Read {
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return if (FORMAT in text) Read.Damaged else Read.NotABackup
        fun value(key: String) = runCatching { root[key]?.jsonPrimitive }.getOrNull()
        if (value("format")?.contentOrNull != FORMAT) return Read.NotABackup
        if (value("app")?.contentOrNull != APP) return Read.OtherApp
        val version = value("formatVersion")?.intOrNull ?: return Read.Damaged
        if (version > VERSION) return Read.Newer
        val file = runCatching { json.decodeFromJsonElement(BackupFile.serializer(), root) }.getOrNull() ?: return Read.Damaged
        return Read.Ok(
            Contents(
                // One that ends before it starts, or has more focus than time, isn't one FocusWright wrote.
                file.sessions.filter { it.startedAt > 0 && it.endedAt >= it.startedAt && it.focused in 0..it.endedAt - it.startedAt + 1000 }
                    .map { Session(0, it.startedAt, it.endedAt, it.focused, it.planned, it.tag, it.finished, it.note) },
                file.tags.filter(String::isNotBlank),
                file.timers.filter { it.name.isNotBlank() }.map { Kept(it.name.replace('\n', ' '), Lengths(it.focus, it.shortBreak, it.longBreak, it.rounds).checked()) },
            ),
        )
    }

    /** The sessions of a backup that aren't on the phone yet. */
    fun missing(phone: List<Session>, backup: List<Session>): List<Session> {
        val here = phone.map { it.startedAt to it.endedAt }.toHashSet()
        return backup.filter { here.add(it.startedAt to it.endedAt) }
    }

    /** Every session as a table, for a spreadsheet. */
    fun table(sessions: List<Session>, zone: ZoneId = ZoneId.systemDefault()): String {
        val time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zone)
        fun cell(text: String): String {
            // A cell that starts like this would be a formula to a spreadsheet.
            val safe = if (text.firstOrNull() in setOf('=', '+', '-', '@')) "'$text" else text
            return if (safe.any { it == ',' || it == '"' || it == '\n' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
        }
        return (listOf("Start,End,Minutes of focus,Tag,Name,Finished") + sessions.sortedBy { it.startedAt }.map {
            listOf(time.format(Instant.ofEpochMilli(it.startedAt)), time.format(Instant.ofEpochMilli(it.endedAt)), ((it.focused + 30_000) / 60_000).toString(), cell(it.tag), cell(it.note), if (it.finished) "yes" else "no").joinToString(",")
        }).joinToString("\r\n", postfix = "\r\n")
    }
}

@Serializable
private data class BackupFile(
    val format: String,
    val formatVersion: Int,
    val app: String,
    val appVersion: String = "",
    val exportedAt: String = "",
    val sessions: List<BackupSession> = emptyList(),
    val tags: List<String> = emptyList(),
    val timers: List<BackupTimer> = emptyList(),
)

/** Moments are milliseconds since 1970 (UTC), and lengths are milliseconds. [planned] is 0 for one that counted up. */
@Serializable
private data class BackupSession(
    val startedAt: Long = 0,
    val endedAt: Long = 0,
    val focused: Long = 0,
    val planned: Long = 0,
    val tag: String = "",
    val finished: Boolean = true,
    val note: String = "",
)

/** Lengths in minutes. */
@Serializable
private data class BackupTimer(val name: String = "", val focus: Int = 25, val shortBreak: Int = 5, val longBreak: Int = 15, val rounds: Int = 4)

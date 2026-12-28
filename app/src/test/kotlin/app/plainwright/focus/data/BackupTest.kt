package app.plainwright.focus.data

import app.plainwright.focus.model.Kept
import app.plainwright.focus.model.Lengths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class BackupTest {
    private val one = Session(4, 1_000_000, 2_500_000, 1_500_000, 1_500_000, "Work", true, "Say \"hi\", twice")
    private val two = Session(9, 3_000_000, 3_600_000, 600_000, 0, "", false, "=1+1")

    @Test fun `what is saved comes back`() {
        val timers = listOf(Kept("Deep work", Lengths(90, 20, 30, 2)))
        val text = Backup.write(Backup.Contents(listOf(one, two), listOf("Work", "Bücher"), timers), "0.2.0", 5)
        val read = (Backup.read(text) as Backup.Read.Ok).contents
        assertEquals(listOf(one, two).map { it.copy(id = 0) }, read.sessions)
        assertEquals(listOf("Work", "Bücher"), read.tags)
        assertEquals(timers, read.timers)
    }

    @Test fun `other files are refused, and nonsense is left out`() {
        assertEquals(Backup.Read.NotABackup, Backup.read("hello"))
        assertEquals(Backup.Read.NotABackup, Backup.read("{}"))
        assertEquals(Backup.Read.Damaged, Backup.read("""{"format":"plainwright-backup","app":"""))
        assertEquals(Backup.Read.OtherApp, Backup.read("""{"format":"plainwright-backup","app":"taskwright","formatVersion":1}"""))
        assertEquals(Backup.Read.Newer, Backup.read("""{"format":"plainwright-backup","app":"focuswright","formatVersion":2}"""))
        val odd = """{"format":"plainwright-backup","app":"focuswright","formatVersion":1,"new":1,"sessions":[{"startedAt":9,"endedAt":3},{"startedAt":5,"endedAt":9000,"focused":999999},{"startedAt":5,"endedAt":9000,"focused":8000}],"timers":[{"name":"x","focus":9999}]}"""
        val read = (Backup.read(odd) as Backup.Read.Ok).contents
        assertEquals(listOf(8000L), read.sessions.map { it.focused })
        assertEquals(180, read.timers.single().lengths.focus)
    }

    @Test fun `restoring twice adds nothing twice`() {
        assertEquals(listOf(two), Backup.missing(listOf(one), listOf(one, two, two)))
        assertTrue(Backup.missing(listOf(one, two), listOf(two, one)).isEmpty())
    }

    @Test fun `the table opens in a spreadsheet and holds no formulas`() {
        val lines = Backup.table(listOf(two, one), ZoneOffset.UTC).trim().lines()
        assertEquals("1970-01-01 00:16,1970-01-01 00:41,25,Work,\"Say \"\"hi\"\", twice\",yes", lines[1])
        assertEquals("1970-01-01 00:50,1970-01-01 01:00,10,,'=1+1,no", lines[2])
    }
}

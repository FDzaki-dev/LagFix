package com.lagfix.fstrim

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

/**
 * Batch 1.4.7: pemindai aliran logcat, aturan temuan dan penyaji `=== diagnosis ===`. Semua murni JVM; byte yang
 * diteruskan pemindai HARUS identik dgn masukan (dump mentah di berkas tak boleh berubah).
 */
class LogDiagnosisTest {
    private fun row(stamp: String, level: Char, tag: String, msg: String, pid: Int = 1234) =
        "$stamp  $pid  $pid $level $tag: $msg"

    private fun scan(text: String, events: Boolean = true, chunk: Int = 7): Pair<LogScan, String> {
        val sink = ByteArrayOutputStream()
        val scanner = LogEventScanner(sink, events)
        val bytes = text.toByteArray(Charsets.UTF_8)
        var i = 0
        while (i < bytes.size) {
            val n = minOf(chunk, bytes.size - i)
            scanner.write(bytes, i, n)
            i += n
        }
        return scanner.result() to sink.toString(Charsets.UTF_8.name())
    }

    private val crashLog = listOf(
        row("12-05 14:00:00.000", 'I', "ActivityManager", "Start proc 99:com.other/u0a1"),
        row("12-05 14:01:00.000", 'E', "AndroidRuntime", "FATAL EXCEPTION: main", 99),
        row("12-05 14:01:00.001", 'E', "AndroidRuntime", "Process: com.other, PID: 99", 99),
        row("12-05 14:02:00.000", 'E', "AndroidRuntime", "FATAL EXCEPTION: main", 321),
        row("12-05 14:02:00.001", 'E', "AndroidRuntime", "Process: com.lagfix.fstrim, PID: 321", 321),
        row("12-05 14:02:00.002", 'E', "AndroidRuntime", "java.lang.IllegalStateException: boom", 321),
        row("12-05 14:03:00.000", 'E', "LagFixSvc", "gagal tulis jurnal", 555),
        row("12-05 14:04:00.000", 'I', "ActivityManager", "ANR in com.lagfix.fstrim (.MainActivity)"),
        row("12-05 14:04:00.001", 'E', "ActivityManager", "Reason: Input dispatching timed out"),
        row("12-05 14:05:30.500", 'I', "x", "akhir")
    ).joinToString("\n") + "\n"

    @Test
    fun threadtime_parsesStampAndLevel() {
        val l = row("12-05 14:02:11.123", 'W', "Tag", "pesan")
        assertEquals("12-05 14:02:11.123", threadtimeStamp(l))
        assertEquals('W', threadtimeLevel(l))
        assertNull(threadtimeStamp("--------- beginning of main"))
        assertNull(threadtimeLevel("12-05 14:02:11.123"))
    }

    @Test
    fun scanner_forwardsEveryByteUnchanged_evenWithoutTrailingNewline() {
        val text = crashLog + "baris tanpa newline di ujung"
        val (_, out) = scan(text)
        assertEquals(text, out)
    }

    @Test
    fun scanner_keepsOnlyLagFixCrashAndAnrBlocks() {
        val (r, _) = scan(crashLog)
        assertEquals(1, r.fatal.size)
        assertTrue(r.fatal[0].contains("com.lagfix.fstrim"))
        assertTrue(!r.fatal[0].contains("com.other"))
        assertEquals(1, r.anr.size)
        assertTrue(r.anr[0].contains("Input dispatching"))
        assertEquals(1, r.errorCount)
        assertTrue(r.errors[0].contains("gagal tulis jurnal"))
    }

    @Test
    fun scanner_reportsWindowAndLineCount() {
        val (r, _) = scan(crashLog)
        assertEquals("12-05 14:00:00.000", r.first)
        assertEquals("12-05 14:05:30.500", r.last)
        assertEquals(10L, r.lines)
    }

    @Test
    fun probe_withoutEvents_onlyMeasuresWindow() {
        val (r, out) = scan(crashLog, events = false)
        assertTrue(r.fatal.isEmpty() && r.anr.isEmpty() && r.errors.isEmpty())
        assertEquals(0, r.errorCount)
        assertEquals("12-05 14:05:30.500", r.last)
        assertEquals(crashLog, out)
    }

    @Test
    fun scanner_ignoresInstallAndVendorChatter_butKeepsRealLagFixErrors() {
        val pkg = "com.lagfix.fstrim"
        val text = listOf(
            row("12-06 05:07:28.081", 'E', "dex2oat64", "hiddenapi: Accessing hidden method /$pkg-x/", 22384),
            row("12-06 05:07:28.347", 'E', "InputDispatcher", "'$pkg/.A' ~ Channel is unrecoverably broken", 2037),
            row("12-06 05:07:28.888", 'E', "TABE-TranTabeComponentImpl", "mPackageName='$pkg'", 2037),
            row("12-06 05:07:29.474", 'E', "phonemaster_log", "APP_UPDATE action packageName=$pkg", 22398),
            row("12-06 05:07:30.547", 'E', "m.lagfix.fstrim", "[perfctl] 22439 22439 FPSGO ver:7", 22439),
            row("12-06 05:07:34.554", 'E', "m.lagfix.fstrim", "legacy_receive_flag: 1", 22439),
            row("12-06 05:08:00.000", 'E', "LagFixSvc", "gagal tulis jurnal", 22439)
        ).joinToString("\n") + "\n"
        val (r, _) = scan(text)
        assertEquals(1, r.errorCount)
        assertTrue(r.errors.single().contains("gagal tulis jurnal"))
        assertTrue(isInstallChatter(row("12-06 05:07:28.081", 'E', "dex2oat64", "x")))
        assertTrue(!isInstallChatter(row("12-06 05:08:00.000", 'E', "LagFixSvc", "gagal")))
    }

    @Test
    fun scanner_unfinishedBlockAtEndOfStream_isStillKept() {
        val text = row("12-05 14:02:00.000", 'E', "AndroidRuntime", "FATAL EXCEPTION: main") + "\n" +
            row("12-05 14:02:00.001", 'E', "AndroidRuntime", "Process: com.lagfix.fstrim, PID: 1")
        val (r, _) = scan(text)
        assertEquals(1, r.fatal.size)
    }

    @Test
    fun windowSeconds_handlesYearWrapAndGarbage() {
        assertEquals(120L, windowSeconds("12-31 23:59:00.000", "01-01 00:01:00.000"))
        assertEquals(90L, windowSeconds("03-01 10:00:00.000", "03-01 10:01:30.000"))
        assertNull(windowSeconds(null, "03-01 10:00:00.000"))
        assertNull(stampSeconds("xx-yy zz:zz:zz.zzz"))
    }

    @Test
    fun stampSeconds_rejectsShortStampAndImpossibleMonth() {
        assertNull(stampSeconds("12-05"))
        assertNull(stampSeconds("13-01 00:00:00.000"))
        assertNull(stampSeconds("00-01 00:00:00.000"))
        assertEquals(32L * 86_400L + 3_661L, stampSeconds("02-01 01:01:01.000"))
    }

    @Test
    fun stampSeconds_combinesAllFiveFields() { // Batch 1.4.9: penjaga refactor tanpa destructuring 5 entri
        assertEquals((181L + 4L) * 86_400L + 5L * 3_600L + 6L * 60L + 7L, stampSeconds("07-04 05:06:07.890"))
        assertEquals(365L * 86_400L + 23L * 3_600L + 59L * 60L + 59L, stampSeconds("12-31 23:59:59.999"))
        assertEquals(86_400L, stampSeconds("01-01 00:00:00.000"))
    }

    @Test
    fun formatWindowSpan_picksReadableUnits() {
        assertEquals("42 dtk", formatWindowSpan(42))
        assertEquals("5 mnt 12 dtk", formatWindowSpan(312))
        assertEquals("1 j 29 mnt", formatWindowSpan(5_340))
    }

    @Test
    fun parseAppSide_readsLabelsAndKeepsFirstDuplicate() {
        val m = parseAppSide("A: 1\nB: dua: tiga\nbaris tanpa pemisah\nA: 9")
        assertEquals("1", m["A"])
        assertEquals("dua: tiga", m["B"])
        assertEquals(2, m.size)
    }

    private fun input(
        ready: Boolean = true,
        appSide: String = "",
        exits: List<ExitEntry> = emptyList(),
        dump: DumpFacts = DumpFacts(1_000_000L, 0L, false, null),
        whole: LogScan? = null,
        kept: LogScan? = null,
        fstrim: List<String> = listOf(row("12-05 03:00:00.000", 'I', "StorageManager", "Running fstrim idle")),
        events: List<String> = emptyList()
    ) = DiagnosisInput("2026-12-06 10:00:00", "X Y (SDK 34)", ready, appSide, exits, dump, whole, kept, fstrim, events)

    private fun sev(i: DiagnosisInput) = DiagnosisRules.diagnose(i).map { it.severity }

    @Test
    fun diagnose_cleanRun_saysNoAutomaticFindings() {
        val f = DiagnosisRules.diagnose(input())
        assertTrue(f.none { it.severity != Severity.CRITICAL && it.severity != Severity.INFO })
        assertTrue(f.any { it.title.startsWith("Jejak fstrim") })
        assertEquals("Temuan: tidak ada KRITIS/CEK", DiagnosisRender.verdict(f))
    }

    @Test
    fun diagnose_shizukuNotReady_isCheckWithAction() {
        val f = DiagnosisRules.diagnose(input(ready = false, dump = DumpFacts(0L, 0L, false, null)))
        val first = f.first()
        assertEquals(Severity.CHECK, first.severity)
        assertTrue(first.title.contains("Shizuku"))
        assertTrue(first.action.isNotBlank())
    }

    @Test
    fun diagnose_crashesAndAnr_areCriticalAndSortedFirst() {
        val exits = listOf(ExitEntry(1_000L, "ANR"), ExitEntry(900L, "CRASH"), ExitEntry(800L, "SIGNALED"))
        val s = sev(input(exits = exits))
        assertEquals(Severity.CRITICAL, s.first())
        assertEquals(2, s.count { it == Severity.CRITICAL })
        assertTrue(s.indexOf(Severity.CHECK) > s.lastIndexOf(Severity.CRITICAL))
        val (scanned, _) = scan(crashLog)
        val f = DiagnosisRules.diagnose(input(whole = scanned))
        assertTrue(f.any { it.severity == Severity.CRITICAL && it.title.startsWith("Crash LagFix") })
        assertTrue(f.any { it.severity == Severity.CRITICAL && it.title.startsWith("ANR LagFix") })
    }

    @Test
    fun diagnose_dumpProblems_areNeverHidden() {
        val dropped = DiagnosisRules.diagnose(input(dump = DumpFacts(30_000_000L, 5_000_000L, false, null)))
        assertTrue(dropped.any { it.title.contains("TIDAK utuh") })
        val failed = DiagnosisRules.diagnose(input(dump = DumpFacts(10L, 0L, false, "IOException: x")))
        assertTrue(failed.any { it.severity == Severity.CRITICAL && it.title.contains("IOException") })
        val empty = DiagnosisRules.diagnose(input(dump = DumpFacts(0L, 0L, false, null)))
        assertTrue(empty.any { it.severity == Severity.CRITICAL && it.title.contains("kosong") })
        val shortWin = LogScan(5L, "12-05 10:00:00.000", "12-05 10:02:00.000", emptyList(), emptyList(), 0, emptyList())
        assertTrue(DiagnosisRules.diagnose(input(kept = shortWin)).any { it.title.contains("pendek") })
    }

    @Test
    fun diagnose_appState_flagsRestrictionsWithActions() {
        val side = listOf(
            "${AppSideLabels.TOGGLE}: true",
            "${AppSideLabels.SERVICE}: tidak",
            "${AppSideLabels.BATTERY}: false",
            "${AppSideLabels.RESTRICTED}: true",
            "${AppSideLabels.NOTIF_ALLOWED}: false",
            "${AppSideLabels.BUCKET}: RESTRICTED (45)"
        ).joinToString("\n")
        val f = DiagnosisRules.diagnose(input(appSide = side)).filter { it.severity == Severity.CHECK }
        assertEquals(5, f.size)
        assertTrue(f.all { it.action.isNotBlank() })
        val ok = DiagnosisRules.diagnose(input(appSide = "${AppSideLabels.BUCKET}: ACTIVE (10)"))
        assertTrue(ok.none { it.title.startsWith("Standby bucket") })
    }

    @Test
    fun diagnose_installKillsAndDiedFields_areNotSystemKills() {
        val pkg = "com.lagfix.fstrim"
        val stop = "stop $pkg due to installPackageLI"
        val planned = listOf(
            row("12-06 05:07:19.826", 'I', "_T_AppBehavior", "APP_START_OCCURRED ($pkg, diedResults:[{}])"),
            row("12-06 05:07:28.308", 'I', "ActivityManager", "Killing 445:$pkg/u0a476 (adj 0): $stop"),
            row("12-06 05:07:28.309", 'I', "am_kill ", "[0,445,$pkg,0,$stop,362668]"),
            row("12-06 05:07:28.312", 'I', "tranpm_dfx_process_died", "process=$pkg reason=16 (PACKAGE UPDATED)"),
            row("12-06 05:07:28.335", 'W', "ActivityTaskManager", "Force removing $pkg/.MainActivity: app died"),
            row("12-06 05:07:28.369", 'I', "WindowManager", "WINDOW DIED Window{21b2a64 u0 $pkg/.MainActivity}")
        )
        assertTrue(DiagnosisRules.diagnose(input(events = planned)).none { it.title.contains("kill LagFix") })
        val swipe = row("12-06 06:00:00.000", 'I', "ActivityManager", "Killing 500:$pkg/u0a476 (adj 900): remove task")
        val died = row("12-06 06:01:00.000", 'I', "ActivityManager", "Process $pkg (pid 501) has died: fg SVC")
        val all = DiagnosisRules.diagnose(input(events = planned + swipe + died))
        val f = all.single { it.title.contains("kill LagFix") }
        assertEquals(Severity.CHECK, f.severity)
        assertTrue(f.title.startsWith("2 peristiwa"))
        assertTrue(f.title.contains("has died"))
    }

    @Test
    fun diagnose_packageUpdatedExits_areInfoWithNamedReason() {
        assertEquals("FREEZER", exitReasonName(14))
        assertEquals("PACKAGE_STATE_CHANGE", exitReasonName(15))
        assertEquals("PACKAGE_UPDATED", exitReasonName(16))
        assertEquals("reason#99", exitReasonName(99))
        val exits = List(3) { ExitEntry(1_000L + it, exitReasonName(16)) } + ExitEntry(900L, "EXIT_SELF")
        val f = DiagnosisRules.diagnose(input(exits = exits))
        assertTrue(f.none { it.severity == Severity.CHECK || it.severity == Severity.CRITICAL })
        assertTrue(f.any { it.severity == Severity.INFO && it.title.startsWith("4 catatan") })
        assertTrue(f.any { it.title.contains("PACKAGE_UPDATED 3") && it.title.contains("EXIT_SELF 1") })
    }

    @Test
    fun dumpFacts_usable_needsBytesNoErrorNotTruncated() {
        assertTrue(DumpFacts(1L, 0L, false, null).usable)
        assertTrue(!DumpFacts(0L, 0L, false, null).usable)
        assertTrue(!DumpFacts(1L, 0L, true, null).usable)
        assertTrue(!DumpFacts(1L, 0L, false, "x").usable)
    }

    @Test
    fun diagnose_lastFstrimTrace_prefersRunMarkersOverHourlyConfigLines() {
        val cfg = row("12-06 05:00:52.896", 'I', "StorageManagerService", "Set smart idle maintenance: latest write 96")
        val run = row("12-06 03:06:34.713", 'I', "vold    ", "idle maintenance completed")
        val f = DiagnosisRules.diagnose(input(fstrim = listOf(run, cfg)))
        assertTrue(f.any { it.title.startsWith("Jejak fstrim") && it.title.contains("idle maintenance completed") })
        assertEquals(listOf(run), DiagnosisRules.fstrimRuns(listOf(run, cfg)))
        assertEquals(listOf(cfg), DiagnosisRules.fstrimRuns(listOf(cfg)))
        val text = DiagnosisRender.build(input(fstrim = listOf(run, cfg))).text
        assertTrue(text.contains("idle maintenance completed") && !text.contains("Set smart idle"))
    }

    @Test
    fun diagnose_noFstrimTrace_isCheck_butNotWhenDumpIncomplete() {
        val none = DiagnosisRules.diagnose(input(fstrim = emptyList()))
        assertTrue(none.any { it.title.startsWith("Tak ada jejak fstrim") })
        val partial = input(fstrim = emptyList(), dump = DumpFacts(10L, 0L, true, null))
        assertTrue(DiagnosisRules.diagnose(partial).none { it.title.startsWith("Tak ada jejak fstrim") })
    }

    @Test
    fun render_startsWithDiagnosis_andListsActionsAndEvidence() {
        val (scanned, _) = scan(crashLog)
        val kept = LogScan(10L, "12-05 14:00:00.000", "12-05 15:30:00.000", emptyList(), emptyList(), 0, emptyList())
        val exits = listOf(ExitEntry(1_000L, "CRASH"))
        val side = "${AppSideLabels.VERSION}: 1.4.7 (147)"
        val report = DiagnosisRender.build(input(exits = exits, whole = scanned, kept = kept, appSide = side))
        assertTrue(report.text.startsWith("=== diagnosis ===\n"))
        assertTrue(report.text.contains("app 1.4.7 (147)"))
        assertTrue(report.text.contains("1 j 30 mnt"))
        assertTrue(report.text.contains("[KRITIS]"))
        assertTrue(report.text.contains("  aksi: "))
        assertTrue(report.text.contains("-- Bukti --"))
        assertTrue(report.text.contains("IllegalStateException"))
        assertTrue(report.verdict.startsWith("Temuan: "))
        assertTrue(report.verdict.contains("KRITIS"))
        assertTrue(report.text.length < 20_000)
    }

    @Test
    fun render_isBounded_evenWithManyBlocksAndErrors() {
        val big = StringBuilder()
        repeat(200) { n ->
            val sec = "%02d".format(n % 60)
            big.append(row("12-05 14:02:$sec.000", 'E', "AndroidRuntime", "FATAL EXCEPTION: main")).append('\n')
            big.append(row("12-05 14:02:$sec.001", 'E', "AndroidRuntime", "Process: com.lagfix.fstrim, PID: $n"))
            big.append('\n')
            big.append(row("12-05 14:03:$sec.000", 'E', "LagFix", "galat $n", 7)).append('\n')
        }
        val (scanned, _) = scan(big.toString())
        assertTrue(scanned.fatal.size <= 5)
        assertTrue(scanned.errors.size <= 10)
        val text = DiagnosisRender.build(input(whole = scanned)).text
        assertTrue(text.length < 20_000)
        assertNotNull(scanned.first)
    }

    @Test
    fun scanner_bytesAreIdenticalToInput_forLargeInput() {
        val sb = StringBuilder()
        repeat(5_000) { sb.append(row("12-05 14:02:11.123", 'I', "T", "baris $it")).append('\n') }
        val text = sb.toString()
        val sink = ByteArrayOutputStream()
        val scanner = LogEventScanner(sink, true)
        scanner.write(text.toByteArray(Charsets.UTF_8))
        assertArrayEquals(text.toByteArray(Charsets.UTF_8), sink.toByteArray())
        assertEquals(5_000L, scanner.result().lines)
    }
}

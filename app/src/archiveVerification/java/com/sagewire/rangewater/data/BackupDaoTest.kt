package com.sagewire.rangewater.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sagewire.rangewater.ui.map.DisplayPreferences
import com.sagewire.rangewater.ui.map.DisplayPreferencesRepository
import com.sagewire.rangewater.ui.map.SpatialCoverageScope
import com.sagewire.rangewater.ui.map.WaterCoverageMode
import com.google.gson.JsonParser
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupDaoTest {
    private lateinit var db: RangeWaterDatabase
    private lateinit var dao: BackupDao
    private lateinit var context: Context
    private lateinit var preferences: DisplayPreferencesRepository

    @Before
    fun createDb() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(DisplayPreferencesRepository.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        preferences = DisplayPreferencesRepository(context)
        db = Room.inMemoryDatabaseBuilder(context, RangeWaterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.backupDao()
    }

    @After
    fun closeDb() {
        db.close()
        context.getSharedPreferences(DisplayPreferencesRepository.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.filesDir.resolve("emergency_backups").deleteRecursively()
    }

    @Test
    fun replaceAll_roundTripPreservesIdsRelationshipsAndHistory() = runBlocking {
        val expected = completeData()
        dao.replaceAll(expected)
        val exported = dao.snapshot()
        dao.replaceAll(RangeWaterBackupData())
        dao.replaceAll(exported)

        assertEquals(expected, dao.snapshot())
    }

    @Test
    fun replaceAll_foreignKeyFailureRollsBackExistingDatabase() = runBlocking {
        val original = completeData()
        dao.replaceAll(original)
        val broken = RangeWaterBackupData(
            assignments = listOf(WaterPastureAssignmentEntity(999, 998, 100L))
        )

        try {
            dao.replaceAll(broken)
            fail("Expected foreign-key failure")
        } catch (_: Exception) {
            // The @Transaction boundary must restore all prior rows.
        }

        assertEquals(original, dao.snapshot())
    }

    @Test
    fun managerRestore_replacesRecordsPreferencesAndCreatesEmergencyRollback() = runBlocking {
        val manager = RangeWaterBackupManager(context, db, preferences)
        val original = completeData()
        dao.replaceAll(original)
        preferences.replacePreferences(
            DisplayPreferences(WaterCoverageMode.FULL, SpatialCoverageScope.PHYSICAL_RADIUS, true)
        )

        val replacement = original.copy(
            waterPoints = listOf(original.waterPoints.single().copy(name = "Restored Tank")),
            displayPreferences = DisplayPreferences(
                WaterCoverageMode.LINES_ONLY,
                SpatialCoverageScope.ACCESSIBLE_COVERAGE,
                pastureFillEnabled = false,
                pastureBoundariesEnabled = false,
                waterPointsEnabled = false,
                gatesEnabled = false,
                herdBadgesEnabled = false
            )
        )
        val archiveBytes = RangeWaterArchiveCodec.toByteArray(replacement, "0.12.0")
        val prepared = manager.prepareRestore(ByteArrayInputStream(archiveBytes))

        manager.restore(prepared)

        assertEquals("Restored Tank", dao.allWaterPoints().single().name)
        assertEquals(replacement.displayPreferences, preferences.getPreferences())
        assertEquals(true, manager.hasEmergencyBackup())

        manager.restore(manager.prepareLatestEmergencyRestore())
        assertEquals("Tank 1", dao.allWaterPoints().single().name)
        assertEquals(DisplayPreferences(), preferences.getPreferences())
    }

    @Test
    fun managerManualBackup_roundTripsCurrentDatabaseAndPreferences() = runBlocking {
        val manager = RangeWaterBackupManager(context, db, preferences)
        val original = completeData()
        dao.replaceAll(original)
        val expectedPreferences = DisplayPreferences(
            WaterCoverageMode.OFF,
            SpatialCoverageScope.ACCESSIBLE_COVERAGE,
            pastureFillEnabled = false,
            pastureBoundariesEnabled = false,
            waterPointsEnabled = false,
            gatesEnabled = false,
            herdBadgesEnabled = false
        )
        preferences.replacePreferences(expectedPreferences)
        val output = ByteArrayOutputStream()

        manager.writeManualBackup(output)
        val restored = manager.prepareRestore(ByteArrayInputStream(output.toByteArray()))

        assertEquals(original.copy(displayPreferences = expectedPreferences), restored.data)
    }

    // Literal wire names must remain stable even after R8 renames implementation code.
    @Test
    fun archiveWireContract_preservesLiteralFieldsAndEnums() = runBlocking {
        val original = completeData().copy(
            displayPreferences = DisplayPreferences(
                WaterCoverageMode.LINES_ONLY, SpatialCoverageScope.ACCESSIBLE_COVERAGE, false,
                fieldRecordsEnabled = false
            ),
            fieldRecords = listOf(FieldRecordEntity(
                id = 100, recordType = FieldRecordType.TASK, note = "Check fence",
                latitude = 40.001, longitude = -99.999, pastureId = 10,
                taskStatus = FieldTaskStatus.COMPLETED, observedAt = 100L,
                createdAt = 100L, updatedAt = 101L, completedAt = 101L
            ))
        )
        dao.replaceAll(original)
        preferences.replacePreferences(original.displayPreferences)
        val output = ByteArrayOutputStream()
        val manager = RangeWaterBackupManager(context, db, preferences)
        manager.writeManualBackup(output)
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(output.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
            }
        }
        val manifest = JsonParser.parseString(entries.getValue("manifest.json")).asJsonObject
        val data = JsonParser.parseString(entries.getValue("data.json")).asJsonObject
        assertEquals(setOf("formatId", "formatVersion", "databaseSchemaVersion", "appVersionName",
            "createdAt", "dataSha256", "recordCounts"), manifest.keySet())
        assertEquals(4, manifest.get("formatVersion").asInt)
        assertEquals(9, manifest.get("databaseSchemaVersion").asInt)
        assertEquals(setOf("waterPoints", "pastures", "junctions", "vertices", "assignments",
            "gates", "herds", "movements", "grazingCircuits", "circuitPastures",
            "circuitPastureRoles", "herdCircuitAssignments", "pastureForageObservations",
            "paddockSplitPlans", "paddockPlans", "paddockPlanNodes", "paddockDividers",
            "paddockDividerNodeRefs", "paddockRegionLabels", "fieldRecords", "displayPreferences"), data.keySet())
        assertEquals(data.keySet() - "displayPreferences", manifest.getAsJsonObject("recordCounts").keySet())
        fun first(collection: String) = data.getAsJsonArray(collection)[0].asJsonObject
        assertEquals("TANK", first("waterPoints").get("sourceType").asString)
        assertEquals("North", first("pastures").get("name").asString)
        assertEquals(20L, first("vertices").get("junctionId").asLong)
        assertEquals(1L, first("assignments").get("waterPointId").asLong)
        assertEquals("North Gate", first("gates").get("name").asString)
        assertEquals("PAIRS", first("herds").get("countUnit").asString)
        assertEquals("COW_CALF_PAIRS", first("herds").get("stockClass").asString)
        assertEquals("PASTURE", first("herds").get("locationKind").asString)
        assertEquals("COMPLETED", first("movements").get("status").asString)
        assertEquals("Cow Rotation", first("grazingCircuits").get("name").asString)
        assertEquals(70L, first("circuitPastures").get("circuitId").asLong)
        assertEquals(setOf("ROTATION", "STOCKPILED_WINTER"),
            data.getAsJsonArray("circuitPastureRoles").map { it.asJsonObject.get("role").asString }.toSet())
        assertEquals(50L, first("herdCircuitAssignments").get("herdId").asLong)
        assertEquals("TALL_FESCUE_CLOVER", first("pastureForageObservations").get("forageStandType").asString)
        assertEquals("GOOD", first("pastureForageObservations").get("standCondition").asString)
        assertEquals("OHIO_NRCS_GLCI_GRAZING_STICK", first("pastureForageObservations").get("calibrationSource").asString)
        assertEquals(0, data.getAsJsonArray("paddockSplitPlans").size())
        assertEquals("Triangle Split", first("paddockPlans").get("name").asString)
        assertEquals(90L, first("paddockPlanNodes").get("planId").asLong)
        assertEquals("BOUNDARY_ANCHOR", first("paddockPlanNodes").get("nodeKind").asString)
        assertEquals(90L, first("paddockDividers").get("planId").asLong)
        assertEquals(91L, first("paddockDividerNodeRefs").get("nodeId").asLong)
        assertEquals("legacy-side-a", first("paddockRegionLabels").get("regionKey").asString)
        assertEquals("TASK", first("fieldRecords").get("recordType").asString)
        assertEquals("COMPLETED", first("fieldRecords").get("taskStatus").asString)
        assertEquals(10L, first("fieldRecords").get("pastureId").asLong)
        val prefs = data.getAsJsonObject("displayPreferences")
        assertEquals("LINES_ONLY", prefs.get("coverageMode").asString)
        assertEquals("ACCESSIBLE_COVERAGE", prefs.get("coverageScope").asString)
        assertEquals(false, prefs.get("pastureFillEnabled").asBoolean)
        assertEquals(false, prefs.get("fieldRecordsEnabled").asBoolean)
        assertEquals(original, manager.prepareRestore(ByteArrayInputStream(output.toByteArray())).data)
    }

    // Fixtures intentionally use literal old JSON, not serializers from the candidate.
    // This detects an incompatible rename that a same-version round trip could hide.
    @Test
    fun literalLegacyBackups_restoreWithPriorFormatAndPreferences() = runBlocking {
        val manager = RangeWaterBackupManager(context, db, preferences)
        for (format in 1..4) {
            val collections = listOf("waterPoints", "pastures", "junctions", "vertices",
                "assignments", "gates", "herds", "movements") +
                (if (format >= 2) listOf("grazingCircuits", "circuitPastures", "circuitPastureRoles",
                    "herdCircuitAssignments", "pastureForageObservations") else emptyList()) +
                (if (format >= 3) listOf("paddockSplitPlans") else emptyList()) +
                (if (format >= 4) listOf("paddockPlans", "paddockPlanNodes", "paddockDividers",
                    "paddockDividerNodeRefs", "paddockRegionLabels", "fieldRecords") else emptyList())
            val water = """[{"id":7,"latitude":40.1,"longitude":-80.2,"name":"Old Tank","sourceType":"TANK","notes":"legacy","createdAt":100,"updatedAt":101}]"""
            val task = """[{"id":100,"recordType":"TASK","note":"Check fence","latitude":40.001,"longitude":-99.999,"taskStatus":"COMPLETED","observedAt":100,"createdAt":100,"updatedAt":101,"completedAt":101}]"""
            val legacyPrefs = """{"coverageMode":"OFF","coverageScope":"ACCESSIBLE_COVERAGE","pastureFillEnabled":false,"pastureBoundariesEnabled":true,"waterPointsEnabled":true,"gatesEnabled":true,"herdBadgesEnabled":true}"""
            val prefs = if (format == 4) legacyPrefs.dropLast(1) + ""","fieldRecordsEnabled":false}""" else legacyPrefs
            val data = (collections.joinToString(",", "{", ",") { name ->
                "\"$name\":" + when (name) {
                    "waterPoints" -> water
                    "fieldRecords" -> task
                    else -> "[]"
                }
            } + "\"displayPreferences\":$prefs}").toByteArray(Charsets.UTF_8)
            val counts = collections.joinToString(",", "{", "}") { name ->
                "\"$name\":" + if (name == "waterPoints" || name == "fieldRecords") "1" else "0"
            }
            val sha = MessageDigest.getInstance("SHA-256").digest(data)
                .joinToString("") { "%02x".format(it.toInt() and 255) }
            val manifest = """{"formatId":"com.sagewire.rangewater.backup","formatVersion":$format,"databaseSchemaVersion":${format + 5},"appVersionName":"legacy","createdAt":100,"dataSha256":"$sha","recordCounts":$counts}"""
            val archive = ByteArrayOutputStream()
            ZipOutputStream(archive).use { zip ->
                for ((name, bytes) in listOf("manifest.json" to manifest.toByteArray(Charsets.UTF_8), "data.json" to data)) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
            val prepared = manager.prepareRestore(ByteArrayInputStream(archive.toByteArray()))
            manager.restore(prepared)
            assertEquals(format, prepared.manifest.formatVersion)
            val expected = WaterPointEntity(7, 40.1, -80.2, "Old Tank", WaterSourceType.TANK, "legacy", 100, 101)
            assertEquals(listOf(expected), dao.allWaterPoints())
            assertEquals(DisplayPreferences(WaterCoverageMode.OFF, SpatialCoverageScope.ACCESSIBLE_COVERAGE, false,
                fieldRecordsEnabled = format != 4), preferences.getPreferences())
            if (format == 4) {
                assertEquals(listOf(FieldRecordEntity(
                    id = 100, recordType = FieldRecordType.TASK, note = "Check fence",
                    latitude = 40.001, longitude = -99.999, taskStatus = FieldTaskStatus.COMPLETED,
                    observedAt = 100L, createdAt = 100L, updatedAt = 101L, completedAt = 101L
                )), prepared.data.fieldRecords)
            } else {
                assertEquals(emptyList<FieldRecordEntity>(), prepared.data.fieldRecords)
            }
            assertEquals(prepared.data.copy(displayPreferences = DisplayPreferences()), dao.snapshot())
        }
    }

    private fun completeData(): RangeWaterBackupData {
        val now = 100L
        return RangeWaterBackupData(
            waterPoints = listOf(WaterPointEntity(1, 40.0, -100.0, "Tank 1", WaterSourceType.TANK, "", now, now)),
            pastures = listOf(PastureEntity(10, "North", "", now, now)),
            junctions = listOf(
                FenceJunctionEntity(20, 40.0, -100.0),
                FenceJunctionEntity(21, 40.0, -99.99),
                FenceJunctionEntity(22, 40.01, -99.99),
                FenceJunctionEntity(23, 40.01, -100.0)
            ),
            vertices = listOf(
                PastureVertexEntity(30, 10, 0, 20),
                PastureVertexEntity(31, 10, 1, 21),
                PastureVertexEntity(32, 10, 2, 22),
                PastureVertexEntity(33, 10, 3, 23)
            ),
            assignments = listOf(WaterPastureAssignmentEntity(1, 10, now)),
            gates = listOf(GateEntity(40, "North Gate", 20, 21, 0.5, createdAt = now, updatedAt = now)),
            herds = listOf(
                HerdEntity(
                    50, "Pairs", 30, CountUnit.PAIRS, StockClass.COW_CALF_PAIRS,
                    markerColorHex = "#FF9100", locationKind = HerdLocationKind.PASTURE,
                    currentPastureId = 10, createdAt = now, updatedAt = now
                )
            ),
            movements = listOf(
                CattleMovementEntity(
                    60, 50, HerdLocationKind.PASTURE, 10, "North", HerdLocationKind.PEN,
                    null, "PEN", 30, CountUnit.PAIRS, MovementStatus.COMPLETED,
                    completedAt = now, gateId = 40, gateSnapshot = "Gate #40 - North Gate",
                    createdAt = now, updatedAt = now
                )
            ),
            grazingCircuits = listOf(
                GrazingCircuitEntity(70, "Cow Rotation", "Seasonal circuit", now, now)
            ),
            circuitPastures = listOf(
                GrazingCircuitPastureEntity(70, 10, 0, now)
            ),
            circuitPastureRoles = listOf(
                GrazingCircuitPastureRoleEntity(70, 10, SeasonalPastureRole.ROTATION),
                GrazingCircuitPastureRoleEntity(70, 10, SeasonalPastureRole.STOCKPILED_WINTER)
            ),
            herdCircuitAssignments = listOf(
                HerdGrazingCircuitAssignmentEntity(50, 70, now)
            ),
            pastureForageObservations = listOf(
                PastureForageObservationEntity(
                    id = 80,
                    pastureId = 10,
                    observedAt = now,
                    averageHeightInches = 8.0,
                    sampleCount = 5,
                    forageStandType = ForageStandType.TALL_FESCUE_CLOVER,
                    standCondition = ForageStandCondition.GOOD,
                    dmPerAcreInchLow = 300.0,
                    dmPerAcreInchHigh = 350.0,
                    calibrationSource = ForageCalibrationSource.OHIO_NRCS_GLCI_GRAZING_STICK,
                    acreageSnapshot = 21.8,
                    createdAt = now,
                    updatedAt = now
                )
            ),
            paddockPlans = listOf(
                PaddockPlanEntity(
                    id = 90,
                    pastureId = 10,
                    name = "Triangle Split",
                    createdAt = now,
                    updatedAt = now
                )
            ),
            paddockPlanNodes = listOf(
                PaddockPlanNodeEntity(91, 90, PaddockPlanNodeKind.BOUNDARY_ANCHOR, 20, 21, 0.5, createdAt = now, updatedAt = now),
                PaddockPlanNodeEntity(92, 90, PaddockPlanNodeKind.BOUNDARY_ANCHOR, 22, 23, 0.5, createdAt = now, updatedAt = now)
            ),
            paddockDividers = listOf(PaddockDividerEntity(90, 90, "Triangle Split", 0, now, now)),
            paddockDividerNodeRefs = listOf(
                PaddockDividerNodeRefEntity(90, 0, 91),
                PaddockDividerNodeRefEntity(90, 1, 92)
            ),
            paddockRegionLabels = listOf(
                PaddockRegionLabelEntity(90, "legacy-side-a", "Upper"),
                PaddockRegionLabelEntity(90, "legacy-side-b", "Lower")
            ),
            fieldRecords = listOf(
                FieldRecordEntity(
                    id = 100,
                    recordType = FieldRecordType.NOTE,
                    note = "South fence checked",
                    latitude = 40.001,
                    longitude = -99.999,
                    pastureId = 10,
                    observedAt = now,
                    createdAt = now,
                    updatedAt = now
                )
            )
        )
    }
}

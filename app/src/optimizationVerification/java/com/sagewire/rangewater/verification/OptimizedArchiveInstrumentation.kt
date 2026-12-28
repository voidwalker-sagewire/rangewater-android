package com.sagewire.rangewater.verification

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.sagewire.rangewater.data.BackupDaoTest
import com.sagewire.rangewater.data.DatabaseMigrationTest

/**
 * Disposable Android verification with direct invocation of the shared fixtures.
 * Avoid reflective JUnit runner construction after R8. Each case has its own
 * fixture, setup and cleanup. Only included in the .verification package.
 */
class OptimizedArchiveInstrumentation : Instrumentation() {
    private val results = StringBuilder()
    private var passed = 0
    private var failed = 0

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        InstrumentationRegistry.registerInstance(this, arguments ?: Bundle())
        start()
    }

    override fun onStart() {
        try {
            check(targetContext.packageName == "com.sagewire.rangewater.verification") {
                "Verification must never run against the distributed app"
            }
            backup("replaceAll_roundTripPreservesIdsRelationshipsAndHistory") { it.replaceAll_roundTripPreservesIdsRelationshipsAndHistory() }
            backup("replaceAll_foreignKeyFailureRollsBackExistingDatabase") { it.replaceAll_foreignKeyFailureRollsBackExistingDatabase() }
            backup("managerRestore_replacesRecordsPreferencesAndCreatesEmergencyRollback") { it.managerRestore_replacesRecordsPreferencesAndCreatesEmergencyRollback() }
            backup("managerManualBackup_roundTripsCurrentDatabaseAndPreferences") { it.managerManualBackup_roundTripsCurrentDatabaseAndPreferences() }
            backup("archiveWireContract_preservesLiteralFieldsAndEnums") { it.archiveWireContract_preservesLiteralFieldsAndEnums() }
            backup("literalLegacyBackups_restoreWithPriorFormatAndPreferences") { it.literalLegacyBackups_restoreWithPriorFormatAndPreferences() }
            migration("migrationOneToThreePreservesWaterAndCreatesPastureAndAssignmentSchema") { it.migrationOneToThreePreservesWaterAndCreatesPastureAndAssignmentSchema() }
            migration("migrationTwoToThreePreservesExistingWaterPastureAndOrderedVertices") { it.migrationTwoToThreePreservesExistingWaterPastureAndOrderedVertices() }
            migration("migrationFourToFiveCreatesDurableGateSchema") { it.migrationFourToFiveCreatesDurableGateSchema() }
            migration("migrationFiveToSixCreatesHerdAndMovementSchemaAndPreservesData") { it.migrationFiveToSixCreatesHerdAndMovementSchemaAndPreservesData() }
            migration("migrationSixToSevenPreservesEveryExistingEntityAndCreatesWritableSeasonalTables") { it.migrationSixToSevenPreservesEveryExistingEntityAndCreatesWritableSeasonalTables() }
            migration("migrationSevenToEightPreservesEveryExistingEntityAndCreatesWritablePaddockPlans") { it.migrationSevenToEightPreservesEveryExistingEntityAndCreatesWritablePaddockPlans() }
            migration("migrationEightToNinePreservesLegacySplitAsPolystrandGraph") { it.migrationEightToNinePreservesLegacySplitAsPolystrandGraph() }
        } catch (error: Throwable) {
            failed++
            results.append("FAIL runner: ").append(Log.getStackTraceString(error)).append('\n')
        }

        val ok = passed == 13 && failed == 0
        results.append(if (ok) "OK (13 tests)\n" else "FAILURES!!! Passed: $passed, failures: $failed\n")
        finish(if (ok) Activity.RESULT_OK else Activity.RESULT_CANCELED, Bundle().apply {
            putString("stream", "\n" + results.toString())
            putInt("passed", passed)
            putInt("failed", failed)
        })
    }

    private fun backup(name: String, block: (BackupDaoTest) -> Unit) {
        val fixture = BackupDaoTest()
        runCase("BackupDaoTest.$name", fixture::createDb, { block(fixture) }, fixture::closeDb)
    }

    private fun migration(name: String, block: (DatabaseMigrationTest) -> Unit) {
        val fixture = DatabaseMigrationTest()
        runCase("DatabaseMigrationTest.$name", fixture::prepare, { block(fixture) }, fixture::cleanUp)
    }

    private fun runCase(name: String, setup: () -> Unit, test: () -> Unit, cleanup: () -> Unit) {
        var error: Throwable? = null
        try {
            setup()
            test()
        } catch (failure: Throwable) {
            error = failure
        } finally {
            try {
                cleanup()
            } catch (failure: Throwable) {
                val prior = error
                if (prior == null) error = failure else prior.addSuppressed(failure)
            }
        }

        val failure = error
        if (failure == null) {
            passed++
            results.append("PASS ").append(name).append('\n')
        } else {
            failed++
            results.append("FAIL ").append(name).append(": ")
                .append(Log.getStackTraceString(failure)).append('\n')
        }
    }
}

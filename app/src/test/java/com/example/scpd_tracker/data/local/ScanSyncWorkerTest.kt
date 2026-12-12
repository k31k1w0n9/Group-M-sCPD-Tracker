package com.example.scpd_tracker.data.local

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.scpd_tracker.ScpdApplication
import com.example.scpd_tracker.data.fake.FakeData
import com.example.scpd_tracker.model.AccountRole
import com.example.scpd_tracker.model.AttendanceClaim
import com.example.scpd_tracker.model.ClaimResult
import com.example.scpd_tracker.model.SignInResult
import com.example.scpd_tracker.model.Stage
import com.example.scpd_tracker.model.StageStatus
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31], application = ScanTestApplication::class)
class ScanSyncWorkerTest {

    private lateinit var app: ScpdApplication

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication() as ScpdApplication
        assertFalse(app.container.usesFirebase)
    }

    @After
    fun tearDown() {
        app.container.appScope.cancel()
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    private suspend fun signIn() {
        val result = app.container.auth.signIn(
            FakeData.STUDENT_1,
            FakeData.PASSWORD,
            AccountRole.Student
        )
        assertTrue("Sign-in result: $result", result is SignInResult.Success)
    }

    private suspend fun queueOfflineScan() {
        val container = app.container

        container.network.setForcedOffline(true)
        withTimeout(5000) {
            container.network.isOnline.first { !it }
        }

        val claim = AttendanceClaim(
            requestId = "offline-scan-1",
            eventId = FakeData.LIVE_EVENT,
            stage = Stage.Arrival,
            token = "test-token",
            deviceId = "test-device",
            capturedAt = container.clock.now(),
            viaBackupCode = false
        )

        assertEquals(
            ClaimResult.PendingSync,
            container.attendance.submitClaim(claim)
        )
        assertEquals(1, container.pendingScanCount())
    }


    @Test
    fun queuedScanIsVerifiedAfterReconnecting() = runBlocking {
        signIn()

        val container = app.container
        val eventId = FakeData.LIVE_EVENT

        container.backend.openCheckIn(eventId).getOrThrow()

        val code = requireNotNull(
            container.backend.currentCode(eventId, Stage.Arrival)
        )

        container.network.setForcedOffline(true)
        withTimeout(5000) {
            container.network.isOnline.first { !it }
        }

        val claim = AttendanceClaim(
            requestId = "valid-offline-scan",
            eventId = eventId,
            stage = Stage.Arrival,
            token = code.qrPayload,
            deviceId = "test-device",
            capturedAt = container.clock.now(),
            viaBackupCode = false
        )

        assertEquals(
            ClaimResult.PendingSync,
            container.attendance.submitClaim(claim)
        )
        assertEquals(1, container.pendingScanCount())
        // restore connectivity before attempting to sync
        container.network.setForcedOffline(false)
        withTimeout(5000) {
            container.network.isOnline.first { it }
        }

        val worker = TestListenableWorkerBuilder<ScanSyncWorker>(app)
            .build()

        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        assertEquals(0, container.pendingScanCount())

        val record = container.attendance.myAttendance()
            .first().first { it.eventId == eventId }

        assertEquals(StageStatus.VERIFIED, record.arrival)
    }

    @Test
    fun succeedsWhenQueueIsEmpty() = runBlocking {
        signIn()

        val worker = TestListenableWorkerBuilder<ScanSyncWorker>(app)
            .build()

        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        assertEquals(0, app.container.pendingScanCount())
    }

    @Test
    fun retriesWhenScanRemainsOffline() = runBlocking {
        signIn()
        queueOfflineScan()

        val worker = TestListenableWorkerBuilder<ScanSyncWorker>(app)
            .build()

        assertEquals(ListenableWorker.Result.retry(), worker.doWork())
        assertEquals(1, app.container.pendingScanCount())
    }

    @Test
    fun stopsRetryingAtAttemptLimit() = runBlocking {
        signIn()
        queueOfflineScan()

        val worker = TestListenableWorkerBuilder<ScanSyncWorker>(app)
            .setRunAttemptCount(20)
            .build()
        // stop retrying without deleting the pending scan
        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        assertEquals(1, app.container.pendingScanCount())
    }

    @Test
    fun schedulesOnlyOnePendingSyncJob() {
        ScanSyncWorker.schedule(app)
        ScanSyncWorker.schedule(app)

        val jobs = WorkManager.getInstance(app)
            .getWorkInfosForUniqueWork("scan-sync")
            .get(5, TimeUnit.SECONDS)

        assertEquals(1, jobs.size)
        assertEquals(WorkInfo.State.ENQUEUED, jobs.single().state)
    }
}

class ScanTestApplication : ScpdApplication() {
    override fun onCreate() {
        // simulates an available internet connection
        val manager = getSystemService(ConnectivityManager::class.java)
        val capabilities = ShadowNetworkCapabilities.newInstance()

        shadowOf(capabilities)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)

        shadowOf(manager).setNetworkCapabilities(
            requireNotNull(manager.activeNetwork),
            capabilities
        )
        // initialises workmanager before the notification monitor starts
        WorkManagerTestInitHelper.initializeTestWorkManager(this)
        super.onCreate()
    }
}

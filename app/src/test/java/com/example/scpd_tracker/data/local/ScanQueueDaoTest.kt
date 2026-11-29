
package com.example.scpd_tracker.data.local

import android.app.Application
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31], application = Application::class)
class ScanQueueDaoTest {

    private lateinit var database: ScpdDatabase
    private lateinit var dao: ScanQueueDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            ScpdDatabase::class.java
        ).build()

        dao = database.scanQueue()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun scan(
        requestId: String = "scan-1",
        userId: String = "student-1",
        capturedAtMillis: Long = 1000L
    ) = PendingScan(
        requestId = requestId,
        userId = userId,
        eventId = "event-1",
        stage = "Arrival",
        token = "test-token",
        deviceId = "device-1",
        capturedAtMillis = capturedAtMillis,
        viaBackupCode = false
    )

    @Test
    fun addsScanToQueue() = runBlocking {
        val pending = scan()

        dao.add(pending)

        assertEquals(listOf(pending), dao.pendingNow("student-1"))
    }

    @Test
    fun duplicateRequestIdKeepsFirstScan() = runBlocking {
        val original = scan()
        val duplicate = original.copy(token = "different-token")

        dao.add(original)
        dao.add(duplicate)

        assertEquals(listOf(original), dao.pendingNow("student-1"))
    }

    @Test
    fun pendingScansAreOrderedByCaptureTime() = runBlocking {
        val first = scan("scan-1", capturedAtMillis = 1000L)
        val second = scan("scan-2", capturedAtMillis = 2000L)

        dao.add(second)
        dao.add(first)

        assertEquals(listOf(first, second), dao.pendingNow("student-1"))
    }

    @Test
    fun removesSyncedScan() = runBlocking {
        dao.add(scan("scan-1"))
        dao.add(scan("scan-2"))

        dao.remove("scan-1")

        assertEquals(listOf(scan("scan-2")), dao.pendingNow("student-1"))
    }

    @Test
    fun clearsPendingScansForSignedOutUserOnly() = runBlocking {
        dao.add(scan("scan-1", "student-1"))
        dao.add(scan("scan-2", "student-2"))

        dao.clearPending("student-1")

        assertTrue(dao.pendingNow("student-1").isEmpty())
        assertEquals(
            listOf(scan("scan-2", "student-2")),
            dao.pendingNow("student-2")
        )
    }

    @Test
    fun clearsRejectedUploadsForSignedOutUserOnly() = runBlocking {
        val first = RejectedUpload(
            "student-1|event-1|Arrival",
            "student-1",
            "event-1",
            "Arrival",
            "Expired scan"
        )

        val second = first.copy(
            key = "student-2|event-1|Arrival",
            userId = "student-2"
        )

        dao.addRejected(first)
        dao.addRejected(second)

        dao.clearRejected("student-1")

        assertTrue(dao.rejected("student-1").first().isEmpty())
        assertEquals(listOf(second), dao.rejected("student-2").first())
    }
}

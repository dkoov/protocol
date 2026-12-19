package ru.protokol.app.feature.recorder

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecorderUiStateTest {
    @Test
    fun idleRecorderHasNothingToFinish() {
        val state = RecorderUiState()
        assertTrue(state.isIdle)
        assertFalse(state.hasRecording)
        assertFalse(state.canFinish)
    }

    @Test
    fun pausedRecordingCanBeFinishedOnlyOnce() {
        val paused = RecorderUiState(isRecording = true, isPaused = true, elapsedMs = 16_000)
        assertTrue(paused.canFinish)
        assertFalse(paused.isStopped)
        assertFalse(paused.copy(isFinishing = true).canFinish)
    }

    @Test
    fun savedAudioCanBeRetried() {
        val stopped = RecorderUiState(elapsedMs = 16_000, canRetry = true)
        assertTrue(stopped.isStopped)
        assertTrue(stopped.canFinish)
        assertFalse(stopped.isIdle)
    }
}

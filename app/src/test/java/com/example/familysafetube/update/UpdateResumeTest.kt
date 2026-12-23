package com.example.familysafetube.update

import com.example.familysafetube.update.UpdatePolicy.Resume
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateResumeTest {
    @Test fun continuesOnlyWhenTheServerStartsWhereThePartialFileEnds() {
        assertEquals(Resume.APPEND, UpdatePolicy.resume(206, "bytes 100-999/1000", 100, 1000))
        assertEquals(Resume.RESTART, UpdatePolicy.resume(206, "bytes 0-999/1000", 100, 1000))
        assertEquals(Resume.RESTART, UpdatePolicy.resume(206, null, 100, 1000))
    }

    @Test fun fullAnswerStartsAgain() {
        assertEquals(Resume.RESTART, UpdatePolicy.resume(200, null, 100, 1000))
    }

    @Test fun nothingLeftMeansCompleteOnlyAtTheExpectedSize() {
        assertEquals(Resume.COMPLETE, UpdatePolicy.resume(416, null, 1000, 1000))
        assertEquals(Resume.RESTART, UpdatePolicy.resume(416, null, 1200, 1000))
    }

    @Test fun errorsFail() {
        assertEquals(Resume.FAIL, UpdatePolicy.resume(404, null, 0, 1000))
        assertEquals(Resume.FAIL, UpdatePolicy.resume(503, null, 100, 1000))
    }
}

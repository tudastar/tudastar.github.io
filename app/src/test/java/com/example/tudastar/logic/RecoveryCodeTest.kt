package com.example.tudastar.logic

import com.example.tudastar.logic.parent.ParentSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class RecoveryCodeTest {

    @Test
    fun `a helyreallito kod beirasa kotojel es kisbetu fuggetlen`() {
        assertEquals("ABCD2345", ParentSettings.normalizeRecoveryCode("abcd-2345"))
        assertEquals("ABCD2345", ParentSettings.normalizeRecoveryCode(" AB CD 23 45 "))
    }
}

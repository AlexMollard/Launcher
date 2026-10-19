package com.alexmollard.launcher.proton
import org.junit.Assert.*
import org.junit.Test
class ProtonAlertTest {
    @Test fun onlyIndividualProtonMailAlertsAreAccepted() {
        assertTrue(acceptsProtonAlert("ch.protonmail.android", false))
        assertFalse(acceptsProtonAlert("ch.protonmail.android", true))
        assertFalse(acceptsProtonAlert("com.android.shell", false))
        assertFalse(acceptsProtonAlert("ch.protonmail.android.fake", false))
    }
}

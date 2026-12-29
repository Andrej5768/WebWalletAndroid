package org.andrewdev.webwallet.core.ui

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GoogleIdTokenResultTest {

    @Test
    fun `a refusal after the account was chosen is not taken for a cancel`() {
        assertTrue(isGoogleRefusal("[16] Account reauth failed."))
        assertTrue(isGoogleRefusal("16: Account Reauth failed"))
    }

    @Test
    fun `closing the screen stays a cancel`() {
        assertFalse(isGoogleRefusal("activity is cancelled by the user."))
        assertFalse(isGoogleRefusal("[16] Cancelled by user."))
        assertFalse(isGoogleRefusal(null))
    }
}

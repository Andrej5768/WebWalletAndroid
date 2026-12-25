package org.andrewdev.webwallet.core.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ScreenNameTest {

    @Test
    fun `a screen is named by the type of its key`() {
        assertEquals("Overview", OverviewKey.screenName())
        assertEquals("SignIn", SignInKey.screenName())
    }

    @Test
    fun `the arguments of a key never reach the name`() {
        assertEquals("ResetPassword", ResetPasswordKey(token = "secret-token").screenName())
        assertEquals("Unsubscribe", UnsubscribeKey(user = "42", token = "t0ken").screenName())
    }

    @Test
    fun `a key that prints something else has no name`() {
        val plain = object : NavKey {}
        assertNull(plain.screenName())
    }
}

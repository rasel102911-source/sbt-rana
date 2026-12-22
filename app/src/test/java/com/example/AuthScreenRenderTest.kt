package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.RiyaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthScreenRenderTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun authScreenRendersWithoutCrashAndShowsGoogleSignInButton() {
        composeTestRule.setContent {
            RiyaTheme {
                AuthScreen(onSignedIn = {})
            }
        }
        composeTestRule
            .onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
    }
}

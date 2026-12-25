package org.strawberryfoundations.wear.reply

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.strawberryfoundations.wear.reply.ui.composable.StatCard
import org.strawberryfoundations.wear.reply.ui.theme.AppTheme

@RunWith(RobolectricTestRunner::class)
class WearUiComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(sdk = [34], qualifiers = "w192dp-h192dp-round-xhdpi")
    fun statCardRendersOnSmallRoundWatch() {
        composeRule.setContent {
            AppTheme {
                StatCard(
                    label = "Best",
                    value = "100 kg",
                    icon = "🏆",
                    iconColor = Color(0xFF4CAF50)
                )
            }
        }

        composeRule.onNodeWithText("Best").assertIsDisplayed()
        composeRule.onNodeWithText("100 kg").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w227dp-h227dp-round-xhdpi")
    fun statCardRendersOnLargeRoundWatch() {
        composeRule.setContent {
            AppTheme {
                StatCard(
                    label = "Est. 1RM",
                    value = "112.5 kg",
                    icon = "💪",
                    iconColor = Color(0xFF2196F3)
                )
            }
        }

        composeRule.onNodeWithText("Est. 1RM").assertIsDisplayed()
        composeRule.onNodeWithText("112.5 kg").assertIsDisplayed()
    }
}

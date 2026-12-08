package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AppLanguage
import com.example.ui.FinanceUiState
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class HomeSearchRegressionTest {
  @get:Rule val compose=createComposeRule()
  @Test fun dashboardSearchCanBeEnteredAndCleared() {
    var changed="unchanged"
    compose.setContent {
      MyApplicationTheme {
        HomeScreen(FinanceUiState(appLanguage=AppLanguage.ENGLISH),{},{},{},{},
          onFilterSelected={},onSearchQueryChanged={changed=it},onTransactionClick={},onAddNewClick={})
      }
    }
    compose.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_search_transactions"))
    val field=compose.onNodeWithTag("home_search_transactions")
    field.assertExists().performTextInput("Ali Traders")
    assertEquals("Ali Traders",changed)
    compose.onNodeWithContentDescription("Clear search").performClick()
    assertEquals("",changed)
  }
}

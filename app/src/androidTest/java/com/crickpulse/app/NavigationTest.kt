package com.crickpulse.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int) = rule.activity.getString(id)
    private fun button(id: Int) = hasText(text(id)) and hasClickAction()
    private fun tap(id: Int) = rule.onNode(button(id)).performClick()
    private fun shows(id: Int) = rule.onAllNodesWithText(text(id)).onFirst().assertIsDisplayed()

    @Before fun waitForData() {
        rule.waitUntil(15_000) { rule.onAllNodes(button(R.string.nav_more)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun bottomNavigationOpensEverySection() {
        tap(R.string.nav_matches); shows(R.string.schedule)
        tap(R.string.nav_series); shows(R.string.icc)
        tap(R.string.nav_news); shows(R.string.news_featured)
        tap(R.string.nav_more); shows(R.string.settings)
        tap(R.string.nav_home)
        rule.onNodeWithContentDescription(text(R.string.search)).assertIsDisplayed()
    }

    @Test fun settingsAndRankingsOpen() {
        tap(R.string.nav_more); tap(R.string.settings); shows(R.string.theme)
        rule.onNodeWithContentDescription(text(R.string.back)).performClick()
        tap(R.string.rankings); shows(R.string.sample_note)
    }

    @Test fun matchDetailsTabsOpen() {
        tap(R.string.nav_series)
        rule.onNodeWithText("Delta", substring = true).performClick()
        tap(R.string.series_matches)
        rule.onAllNodes(hasText("Hill View", substring = true) and hasClickAction()).onFirst().performClick()
        tap(R.string.tab_scorecard)
        tap(R.string.tab_commentary)
        tap(R.string.tab_squads)
        tap(R.string.tab_info); shows(R.string.venue)
    }
}

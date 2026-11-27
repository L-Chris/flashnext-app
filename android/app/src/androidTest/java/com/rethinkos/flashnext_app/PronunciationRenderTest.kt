package com.rethinkos.flashnext_app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Rendering only: no real queue, ratings, settings or network requests. */
class PronunciationRenderTest {
    @get:Rule val rule = createComposeRule()
    @Test fun todayWordsDoNotRenderStandalonePosOrInternalNotes() {
        val json=InstrumentationRegistry.getInstrumentation().context.assets.open("today-pronunciations.json").bufferedReader().use { it.readText() }
        val cards=JSONArray(json).objects().map(StudyCard::parse)
        val selected=mutableStateOf(cards.first())
        rule.setContent { MaterialTheme { Surface { PlainFace(selected.value,true) } } }
        for(card in cards) {
            rule.runOnUiThread { selected.value=card };rule.waitForIdle()
            rule.onNodeWithText(card.front).assertExists()
            listOf("n.","v.","adj.","adv.").forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
            listOf("已核对","保留原英音","标准英音动词读法").forEach { rule.onAllNodesWithText(it,substring=true).assertCountEquals(0) }
        }
    }
    @Test fun laureateKeepsMeaningsWithTheirSoundsAndPreservesUncoveredVerb() {
        val word=Word("en","","a.","a","a. 荣誉的\nn. 桂冠诗人\nvt. 使戴桂冠",listOf(
            Pronunciation("a","UK","adj","accepted","形容词读法"),Pronunciation("a","UK","noun","accepted","名词读法"),Pronunciation("b","UK","adj","accepted","形容词读法")),emptyList())
        val card=StudyCard(1,"laureate","/a/\n${word.translation}",word=word)
        rule.setContent { MaterialTheme { Surface { PlainFace(card,true) } } }
        rule.onAllNodesWithText("n. 桂冠诗人",substring=true).assertCountEquals(1)
        rule.onNodeWithText("vt. 使戴桂冠").assertExists()
        rule.onNodeWithText(word.translation).assertDoesNotExist()
    }
}

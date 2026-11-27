package com.rethinkos.flashnext_app

import org.junit.Assert.*
import org.junit.Test

class PronunciationPresentationTest {
    private fun p(ipa: String, pos: String, usage: String, source: String = "reviewed") = Pronunciation(ipa,"UK",pos,"accepted",usage,source)
    @Test fun `today's ordinary variants never repeat bare POS or process notes`() {
        for(usage in listOf("名词读法","已核对默认英音","标准英音动词读法","保留原英音变体")) {
            val result=presentPronunciations(listOf(p("a","noun",usage),p("b","noun","名词读法")),"a","n. 葫芦")
            assertEquals(listOf("/a/","/b/"),result.groups.single().ipas)
            assertFalse(result.showLabels);assertTrue(result.groups.single().posHints.isEmpty())
            assertEquals("n. 葫芦",remainingMeanings("n. 葫芦",result))
        }
    }
    @Test fun `noun and adjective hints use card definitions and retain uncovered verb`() {
        val text="a. 戴桂冠的, 荣誉的\nn. 桂冠诗人\nvt. 使戴桂冠"
        val result=presentPronunciations(listOf(p("a","adj","形容词读法"),p("a","noun","名词读法"),p("b","adj","形容词读法")),"a",text)
        assertTrue(result.groups.first().labels.contains("n. 桂冠诗人"))
        assertTrue(result.groups.last().labels.contains("adj. 戴桂冠的, 荣誉的"))
        assertEquals("vt. 使戴桂冠",remainingMeanings(text,result))
    }
    @Test fun `read tenses and same POS homographs retain their corresponding notes`() {
        val result=presentPronunciations(listOf(p("riːd","verb","原形／现在时：读"),p("red","verb","过去式／过去分词：读")),"riːd","v. 读, 阅读, 理解")
        assertEquals(listOf("v. 原形／现在时：读"),result.groups.first().labels)
        assertEquals(listOf("v. 过去式／过去分词：读"),result.groups.last().labels)
        assertEquals("v. 读, 阅读, 理解",remainingMeanings("v. 读, 阅读, 理解",result))
        val primate=presentPronunciations(listOf(p("a","noun","灵长目动物"),p("b","noun","首席主教、大主教")),"a")
        assertEquals(2,primate.groups.size);assertTrue(notesCoverMeanings("n. 大主教, 灵长目动物",listOf(p("a","noun","灵长目动物"),p("b","noun","首席主教、大主教"))))
    }
    @Test fun `source blanks do not add a noun meaning to always`() {
        val result=presentPronunciations(listOf(p("a","adv","词源 1 · At all times.","kaikki"),p("b","adv","词源 1 · At all times.","kaikki"),p("a","noun","词源 2 · ","kaikki")),"a")
        assertEquals(1,result.groups.size);assertFalse(result.showLabels)
    }
    @Test fun `combined verb POS and domain notes preserve their meanings`() {
        val text="vt.vi. 再分, 细分\n[计] 细分"
        val result=presentPronunciations(listOf(p("a","verb","再分、细分"),p("b","noun","分区")),"a")
        assertEquals("[计] 细分",remainingMeanings(text,result))
    }
}

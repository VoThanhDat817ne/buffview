package com.zaka.tiktokview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmmApiParserTest {

    @Test
    fun parseBalanceVndAndUsd() {
        val usd = SmmApiClient.parseBalance("""{"balance":"68.6868","currency":"USD"}""")
        assertEquals(68.6868, usd.balance, 0.0001)
        assertEquals("USD", usd.currency)

        val vnd = SmmApiClient.parseBalance("""{"balance":"87183","currency":"VND"}""")
        assertEquals(87183.0, vnd.balance, 0.01)
        assertEquals("VND", vnd.currency)
    }

    @Test
    fun parseServicesList() {
        val raw = """
            [
              {
                "service": 1,
                "name": "TikTok Views",
                "type": "Default",
                "category": "TikTok",
                "rate": "2.5",
                "min": "200",
                "max": "10000",
                "refill": true
              },
              {
                "service": 2,
                "name": "Facebook comments",
                "type": "Custom Comments",
                "category": "Facebook",
                "rate": "4",
                "min": "10",
                "max": "1500",
                "refill": false
              }
            ]
        """.trimIndent()
        val list = SmmApiClient.parseServices(raw)
        assertEquals(2, list.size)
        assertEquals(1, list[0].id)
        assertTrue(list[0].refill)
        assertFalse(list[0].requiresComments())
        assertTrue(list[1].requiresComments())
    }

    @Test
    fun parseOrderAndStatus() {
        assertEquals(99999L, SmmApiClient.parseAddOrder("""{"order": 99999}"""))
        val st = SmmApiClient.parseOrderStatus(
            99999L,
            """{"charge":"2.5","start_count":"168","status":"Completed","remains":"-2"}"""
        )
        assertEquals("Completed", st.status)
        assertEquals("168", st.startCount)
        assertEquals("-2", st.remains)
    }

    @Test
    fun extractTikTokLinksFromShareText() {
        val text = "Xem video này nhé https://vt.tiktok.com/ZSGa5HhFF/ hay lắm!"
        val links = SmmApiClient.extractLinks(text, true)
        assertEquals(listOf("https://vt.tiktok.com/ZSGa5HhFF/"), links)
    }
}

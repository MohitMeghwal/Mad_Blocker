package com.madblocker

import com.madblocker.dns.DnsPacketParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DnsPacketParserTest {
    @Test
    fun parsesQueryAndBuildsBlockedAResponse() {
        // Minimal DNS query for "ads.example.com" Type A, Class IN, TXID=0x1234
        val query = byteArrayOf(
            0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            3, 'a'.code.toByte(), 'd'.code.toByte(), 's'.code.toByte(),
            7, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(),
            'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
            3, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0,
            0x00, 0x01, // QTYPE = A
            0x00, 0x01  // QCLASS = IN
        )
        val question = DnsPacketParser.parseQuery(query)
        assertNotNull(question)
        assertEquals(0x1234, question!!.transactionId)
        assertEquals("ads.example.com", question.domain)
        assertEquals(DnsPacketParser.TYPE_A, question.qType)

        val response = DnsPacketParser.buildBlockedResponse(query, question)
        assertEquals(0x12, response[0].toInt() and 0xFF)
        assertEquals(0x34, response[1].toInt() and 0xFF)
        // QR bit must be 1
        assertEquals(0x80, response[2].toInt() and 0x80)
        // ANCOUNT = 1
        assertEquals(1, response[7].toInt() and 0xFF)
        // Last 4 bytes = 0.0.0.0
        assertEquals(0, response[response.size - 1].toInt())
        assertEquals(0, response[response.size - 2].toInt())
        assertEquals(0, response[response.size - 3].toInt())
        assertEquals(0, response[response.size - 4].toInt())
    }
}

package com.madblocker.dns

import java.io.ByteArrayOutputStream
import java.util.Locale

data class DnsQuestion(
    val transactionId: Int,
    val domain: String,
    val qType: Int,
    val qClass: Int,
    val questionEndOffset: Int
)

object DnsPacketParser {
    const val TYPE_A = 1
    const val TYPE_AAAA = 28
    const val CLASS_IN = 1

    fun parseQuery(packet: ByteArray, length: Int = packet.size): DnsQuestion? {
        if (length < 12) return null
        val txId = ((packet[0].toInt() and 0xFF) shl 8) or (packet[1].toInt() and 0xFF)
        val flags = ((packet[2].toInt() and 0xFF) shl 8) or (packet[3].toInt() and 0xFF)
        val isResponse = (flags and 0x8000) != 0
        if (isResponse) return null

        val qdCount = ((packet[4].toInt() and 0xFF) shl 8) or (packet[5].toInt() and 0xFF)
        if (qdCount < 1) return null

        val parsed = readDomainName(packet, 12, length) ?: return null
        val offset = parsed.second
        if (offset + 4 > length) return null

        val qType = ((packet[offset].toInt() and 0xFF) shl 8) or (packet[offset + 1].toInt() and 0xFF)
        val qClass = ((packet[offset + 2].toInt() and 0xFF) shl 8) or (packet[offset + 3].toInt() and 0xFF)

        return DnsQuestion(
            transactionId = txId,
            domain = parsed.first.lowercase(Locale.ROOT).trimEnd('.'),
            qType = qType,
            qClass = qClass,
            questionEndOffset = offset + 4
        )
    }

    /**
     * Builds a safe blocked DNS response (0.0.0.0 for A, :: for AAAA, NXDOMAIN otherwise).
     */
    fun buildBlockedResponse(query: ByteArray, question: DnsQuestion): ByteArray {
        val out = ByteArrayOutputStream(question.questionEndOffset + 28)

        // Transaction ID
        out.write((question.transactionId shr 8) and 0xFF)
        out.write(question.transactionId and 0xFF)

        // Flags: QR=1, Opcode=0, AA=0, TC=0, RD=1, RA=1
        val rcode = if (question.qType == TYPE_A || question.qType == TYPE_AAAA) 0 else 3 // NOERROR or NXDOMAIN
        out.write(0x81)
        out.write(0x80 or rcode)

        // QDCOUNT = 1
        out.write(0x00)
        out.write(0x01)

        // ANCOUNT
        val answerCount = if (question.qType == TYPE_A || question.qType == TYPE_AAAA) 1 else 0
        out.write(0x00)
        out.write(answerCount)

        // NSCOUNT = 0, ARCOUNT = 0
        out.write(byteArrayOf(0, 0, 0, 0))

        // Copy original Question section
        out.write(query, 12, question.questionEndOffset - 12)

        if (answerCount == 1) {
            // Pointer to QNAME at offset 12 (0xC00C)
            out.write(0xC0)
            out.write(0x0C)
            // TYPE
            out.write((question.qType shr 8) and 0xFF)
            out.write(question.qType and 0xFF)
            // CLASS IN
            out.write(0x00)
            out.write(0x01)
            // TTL = 60s
            out.write(byteArrayOf(0, 0, 0, 60))

            if (question.qType == TYPE_A) {
                // RDLENGTH = 4, RDATA = 0.0.0.0
                out.write(byteArrayOf(0, 4, 0, 0, 0, 0))
            } else {
                // RDLENGTH = 16, RDATA = ::
                out.write(byteArrayOf(0, 16))
                out.write(ByteArray(16))
            }
        }

        return out.toByteArray()
    }

    fun extractMinTtlSeconds(response: ByteArray, length: Int = response.size): Int {
        if (length < 12) return 60
        val anCount = ((response[6].toInt() and 0xFF) shl 8) or (response[7].toInt() and 0xFF)
        if (anCount == 0) return 30
        val parsed = readDomainName(response, 12, length) ?: return 60
        var offset = parsed.second + 4 // skip QTYPE & QCLASS
        var minTtl = 300
        repeat(minOf(anCount, 8)) {
            val name = readDomainName(response, offset, length) ?: return minTtl
            offset = name.second
            if (offset + 10 > length) return minTtl
            val ttl = ((response[offset + 4].toInt() and 0xFF) shl 24) or
                ((response[offset + 5].toInt() and 0xFF) shl 16) or
                ((response[offset + 6].toInt() and 0xFF) shl 8) or
                (response[offset + 7].toInt() and 0xFF)
            val rdLen = ((response[offset + 8].toInt() and 0xFF) shl 8) or
                (response[offset + 9].toInt() and 0xFF)
            if (ttl in 5 until minTtl) minTtl = ttl
            offset += 10 + rdLen
        }
        return minTtl.coerceIn(10, 3600)
    }

    private fun readDomainName(packet: ByteArray, startOffset: Int, length: Int): Pair<String, Int>? {
        val labels = ArrayList<String>()
        var offset = startOffset
        var jumped = false
        var endOffset = startOffset
        var hops = 0

        while (offset < length && hops < 64) {
            hops++
            val len = packet[offset].toInt() and 0xFF
            if (len == 0) {
                if (!jumped) endOffset = offset + 1
                break
            }
            // Compression pointer
            if ((len and 0xC0) == 0xC0) {
                if (offset + 1 >= length) return null
                val ptr = ((len and 0x3F) shl 8) or (packet[offset + 1].toInt() and 0xFF)
                if (!jumped) endOffset = offset + 2
                offset = ptr
                jumped = true
                continue
            }
            offset++
            if (offset + len > length) return null
            labels.add(String(packet, offset, len, Charsets.US_ASCII))
            offset += len
        }
        if (labels.isEmpty()) return null
        return Pair(labels.joinToString("."), if (jumped) endOffset else offset + 1)
    }
}

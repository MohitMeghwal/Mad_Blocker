package com.madblocker.vpn

data class UdpIpv4Packet(
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val payload: ByteArray
)

object Ipv4PacketUtils {
    private const val PROTO_UDP = 17

    fun parseUdpIpv4(packet: ByteArray, length: Int): UdpIpv4Packet? {
        if (length < 28) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null

        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != PROTO_UDP) return null

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val srcPort = ((packet[ihl].toInt() and 0xFF) shl 8) or (packet[ihl + 1].toInt() and 0xFF)
        val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
        val udpLen = ((packet[ihl + 4].toInt() and 0xFF) shl 8) or (packet[ihl + 5].toInt() and 0xFF)

        if (udpLen < 8 || ihl + udpLen > length) return null
        val payload = packet.copyOfRange(ihl + 8, ihl + udpLen)

        return UdpIpv4Packet(srcIp, dstIp, srcPort, dstPort, payload)
    }

    fun buildUdpIpv4Response(request: UdpIpv4Packet, responsePayload: ByteArray): ByteArray {
        val ipHeaderLen = 20
        val udpLen = 8 + responsePayload.size
        val totalLen = ipHeaderLen + udpLen
        val out = ByteArray(totalLen)

        // IPv4 Header
        out[0] = 0x45.toByte() // Version 4, IHL 5 (20 bytes)
        out[1] = 0x00
        out[2] = ((totalLen shr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[4] = 0x00
        out[5] = 0x00
        out[6] = 0x40.toByte() // Don't fragment
        out[7] = 0x00
        out[8] = 64.toByte() // TTL
        out[9] = PROTO_UDP.toByte()
        out[10] = 0x00
        out[11] = 0x00

        // Swap source and destination IPs
        System.arraycopy(request.dstIp, 0, out, 12, 4)
        System.arraycopy(request.srcIp, 0, out, 16, 4)

        val ipChecksum = computeIpChecksum(out, 0, ipHeaderLen)
        out[10] = ((ipChecksum shr 8) and 0xFF).toByte()
        out[11] = (ipChecksum and 0xFF).toByte()

        // UDP Header (swap ports)
        out[20] = ((request.dstPort shr 8) and 0xFF).toByte()
        out[21] = (request.dstPort and 0xFF).toByte()
        out[22] = ((request.srcPort shr 8) and 0xFF).toByte()
        out[23] = (request.srcPort and 0xFF).toByte()
        out[24] = ((udpLen shr 8) and 0xFF).toByte()
        out[25] = (udpLen and 0xFF).toByte()
        out[26] = 0x00 // Checksum optional for IPv4 UDP (set below)
        out[27] = 0x00

        System.arraycopy(responsePayload, 0, out, 28, responsePayload.size)

        val udpChecksum = computeUdpChecksum(out, ipHeaderLen, udpLen)
        out[26] = ((udpChecksum shr 8) and 0xFF).toByte()
        out[27] = (udpChecksum and 0xFF).toByte()

        return out
    }

    private fun computeIpChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        while (i < offset + length) {
            val word = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        while ((sum shr 16) > 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun computeUdpChecksum(packet: ByteArray, ipHeaderLen: Int, udpLen: Int): Int {
        var sum = 0L
        // Pseudo-header: src IP + dst IP + protocol + UDP length
        for (i in 12 until 20 step 2) {
            sum += ((packet[i].toInt() and 0xFF) shl 8) or (packet[i + 1].toInt() and 0xFF)
        }
        sum += PROTO_UDP
        sum += udpLen

        var i = ipHeaderLen
        val end = ipHeaderLen + udpLen
        while (i < end) {
            val high = packet[i].toInt() and 0xFF
            val low = if (i + 1 < end) packet[i + 1].toInt() and 0xFF else 0
            sum += (high shl 8) or low
            i += 2
        }
        while ((sum shr 16) > 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        val result = (sum.inv() and 0xFFFF).toInt()
        return if (result == 0) 0xFFFF else result
    }
}

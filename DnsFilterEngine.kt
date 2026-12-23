package com.madblocker.dns

import com.madblocker.repository.BlocklistRepository
import com.madblocker.utils.DomainValidator
import com.madblocker.vpn.VpnStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

class DnsFilterEngine(
    private val blocklistRepository: BlocklistRepository
) {
    private val cache = DnsCache(maxEntries = 512)
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var upstreamDns: String = "1.1.1.1"

    fun setUpstreamDns(ip: String) {
        upstreamDns = ip.ifBlank { "1.1.1.1" }
        cache.clear()
    }

    fun clearCache() {
        cache.clear()
    }

    fun shouldBlock(domain: String): Boolean {
        val normalized = DomainValidator.normalize(domain)
        if (normalized.isEmpty()) return false
        return blocklistRepository.shouldBlockDomain(normalized)
    }

    /**
     * Handles a raw DNS query payload and returns a raw DNS response payload,
     * or null if upstream DNS cannot be reached.
     */
    fun processQuery(
        queryBytes: ByteArray,
        protectSocket: (DatagramSocket) -> Boolean,
        protectTcpSocket: (Socket) -> Boolean
    ): ByteArray? {
        val question = DnsPacketParser.parseQuery(queryBytes) ?: return null
        val domain = question.domain

        // 1. Filtering decision (Allowlist -> Custom blocklist -> Default blocklist)
        if (shouldBlock(domain)) {
            val blockedResp = DnsPacketParser.buildBlockedResponse(queryBytes, question)
            recordEvent(domain, blocked = true)
            return blockedResp
        }

        // 2. Check local bounded LRU DNS cache
        val cached = cache.get(domain, question.qType, question.transactionId)
        if (cached != null) {
            recordEvent(domain, blocked = false)
            return cached
        }

        // 3. Forward allowed query to upstream DNS (UDP first, TCP fallback if truncated)
        val upstreamResp = forwardUdp(queryBytes, protectSocket)
            ?: forwardTcp(queryBytes, protectTcpSocket)
            ?: return null

        val ttl = DnsPacketParser.extractMinTtlSeconds(upstreamResp)
        cache.put(domain, question.qType, upstreamResp, ttl)
        recordEvent(domain, blocked = false)
        return upstreamResp
    }

    private fun forwardUdp(
        queryBytes: ByteArray,
        protectSocket: (DatagramSocket) -> Boolean
    ): ByteArray? {
        return runCatching {
            DatagramSocket().use { socket ->
                if (!protectSocket(socket)) return null
                socket.soTimeout = 3000
                val address = InetAddress.getByName(upstreamDns)
                val outPacket = DatagramPacket(queryBytes, queryBytes.size, address, 53)
                socket.send(outPacket)

                val recvBuf = ByteArray(1500)
                val inPacket = DatagramPacket(recvBuf, recvBuf.size)
                socket.receive(inPacket)

                val result = recvBuf.copyOf(inPacket.length)
                // If TC (truncated) bit is set, fallback to TCP
                val truncated = result.size >= 3 && ((result[2].toInt() and 0x02) != 0)
                if (truncated) return null
                result
            }
        }.getOrNull()
    }

    private fun forwardTcp(
        queryBytes: ByteArray,
        protectTcpSocket: (Socket) -> Boolean
    ): ByteArray? {
        return runCatching {
            Socket().use { socket ->
                if (!protectTcpSocket(socket)) return null
                socket.soTimeout = 4000
                socket.connect(InetSocketAddress(upstreamDns, 53), 3000)

                val out = DataOutputStream(socket.getOutputStream())
                out.writeShort(queryBytes.size)
                out.write(queryBytes)
                out.flush()

                val input = DataInputStream(socket.getInputStream())
                val respLen = input.readUnsignedShort()
                if (respLen <= 0 || respLen > 65535) return null
                val resp = ByteArray(respLen)
                input.readFully(resp)
                resp
            }
        }.getOrNull()
    }

    private fun recordEvent(domain: String, blocked: Boolean) {
        if (blocked) {
            VpnStateHolder.incrementBlocked()
        } else {
            VpnStateHolder.incrementAllowed()
        }
        engineScope.launch {
            blocklistRepository.recordActivity(domain, blocked)
        }
    }
}

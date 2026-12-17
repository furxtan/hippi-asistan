package com.hippi.bagla

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.CopyOnWriteArrayList
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * TCP satır-JSON taşıyıcı. LAN'da doğrudan, dışarıda Tailscale IP'si ile çalışır.
 * El sıkışma: sunucu rastgele nonce yollar, istemci HMAC-SHA256(parola, nonce) döner.
 */
class LanTransport(private val secret: String, peers: List<String>) : Transport {
    private val dialing = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val initial = peers
    companion object { const val PORT = 47800
        fun hmac(key: String, data: String): String {
            val m = Mac.getInstance("HmacSHA256"); m.init(SecretKeySpec(key.toByteArray(), "HmacSHA256"))
            return m.doFinal(data.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }
    private inner class Conn(val s: Socket) {
        val out = PrintWriter(s.getOutputStream(), true)
        @Synchronized fun write(line: String) = out.println(line)
        fun close() = runCatching { s.close() }
    }
    private val conns = CopyOnWriteArrayList<Conn>()
    @Volatile private var running = true
    private var server: ServerSocket? = null

    fun start() {
        Thread({
            runCatching {
                server = ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(PORT)) }
                while (running) { val s = server!!.accept(); Thread { serve(s) }.start() }
            }
        }, "lan-server").start()
        initial.forEach { addPeer(it) }
    }

    /** Kendi adresleri hariç yeni eşi aramaya başla. */
    fun addPeer(raw: String) {
        val host = raw.trim(); if (host.isEmpty() || host in myAddrs() || !dialing.add(host)) return
        Thread({ dialLoop(host) }, "lan-$host").start()
    }
    private fun myAddrs(): Set<String> = runCatching {
        java.net.NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }.map { it.hostAddress ?: "" }.toSet()
    }.getOrDefault(emptySet())

    private fun serve(s: Socket) {
        runCatching {
            s.tcpNoDelay = true; s.soTimeout = 15000
            val r = BufferedReader(InputStreamReader(s.getInputStream()))
            val c = Conn(s)
            val nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
            c.write(nonce)
            if (r.readLine() != hmac(secret, nonce)) { c.close(); return }
            s.soTimeout = 0
            pump(c, r)
        }
    }

    private fun dialLoop(host: String) {
        while (running) {
            runCatching {
                val s = Socket(); s.connect(InetSocketAddress(host, PORT), 5000); s.tcpNoDelay = true
                val r = BufferedReader(InputStreamReader(s.getInputStream()))
                val c = Conn(s)
                c.write(hmac(secret, r.readLine() ?: error("kapalı")))
                pump(c, r)
            }
            if (running) Thread.sleep(if (conns.isEmpty()) 60_000 else 300_000)
        }
    }

    private fun pump(c: Conn, r: BufferedReader) {
        conns.add(c); Hub.notifyUi(); Hub.onPeerJoined()
        try {
            while (running) {
                val line = r.readLine() ?: break
                if (line == "ping") continue
                runCatching { Hub.incoming(JSONObject(line), this) }
            }
        } catch (_: Exception) {}
        conns.remove(c); c.close(); Hub.notifyUi()
    }

    private val ex = java.util.concurrent.Executors.newSingleThreadExecutor()
    override fun send(msg: JSONObject) { val l = msg.toString(); ex.execute { conns.forEach { runCatching { it.write(l) } } } }
    override fun stop() { running = false; runCatching { server?.close() }; conns.forEach { it.close() } }
    override fun peerCount() = conns.size
}

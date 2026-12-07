package com.opennxt.net.login

import com.google.gson.JsonParser
import com.rs.network.protocol.modern950.Native950Packets
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket
import java.nio.file.Files
import java.nio.file.Paths

/** Pure packet-policy regression using the independently extracted current cache slot table. */
fun main() {
    val data = JsonParser.parseString(String(Files.readAllBytes(Paths.get("tools/layout-pass/slots.json")))).asJsonObject
    val slots = data.entrySet().associate { (key, value) ->
        val p = value.asJsonObject.getAsJsonObject("params")
        key.toInt() to Native950InterfaceBootstrap.Slot(p["3505"]?.asInt ?: -1, p["3503"]?.asInt ?: -1)
    }
    var checks = 0
    fun ok(value: Boolean, why: String) { check(value) { why }; checks++ }
    fun same(a: Native950Packets.Packet, b: Native950Packets.Packet) = a.type() == b.type() && a.payload().contentEquals(b.payload())
    fun has(packets: List<Native950Packets.Packet>, p: Native950Packets.Packet) = packets.any { same(it, p) }
    fun script(p: Native950Packets.Packet): Int? {
        if (p.type() != ServerPacket.RUNCLIENTSCRIPT) return null
        val b = p.payload(); val n = b.size
        return ((b[n-4].toInt() and 255) shl 24) or ((b[n-3].toInt() and 255) shl 16) or
            ((b[n-2].toInt() and 255) shl 8) or (b[n-1].toInt() and 255)
    }
    val baseline = Native950InterfaceBootstrap.packets(slots, assertModernMode = false, ribbonEnabled = true)
    val changed = Native950InterfaceBootstrap.packets(slots, assertModernMode = false, ribbonEnabled = true,
        savedVisibility = mapOf(2 to false, 3 to true, 18 to false, 1002 to false, 1031 to true))
    for ((key, visible) in mapOf(2 to false, 3 to true, 18 to false, 1002 to false)) {
        val wrapper = slots.getValue(key).wrapper and 65535
        ok(has(changed, Native950Packets.hideInterface(1477, wrapper, !visible)), "saved visibility $key")
        ok(!has(changed, Native950Packets.hideInterface(1477, wrapper, visible)), "no later inverse for $key")
        ok(has(baseline, Native950Packets.hideInterface(1477, wrapper, false)), "new player baseline $key")
    }
    ok(has(changed, Native950Packets.hideInterface(1477, slots.getValue(1031).wrapper and 65535, true)),
        "saved map cannot claim the transient Slayer service")
    val before = baseline.filter { it.type() == ServerPacket.IF_OPENSUB }
    val after = changed.filter { it.type() == ServerPacket.IF_OPENSUB }
    ok(before.size == after.size && before.indices.all { same(before[it], after[it]) }, "mount ownership remains identical")
    val firstRibbon = Native950Ribbon.initialization()
    val savedRibbon = Native950Ribbon.initialization(preserveLayout = true)
    for (id in listOf(11145,13268,2330,8361,8707,8708)) {
        ok(firstRibbon.any { script(it) == id }, "new character initialization $id")
        ok(savedRibbon.none { script(it) == id }, "saved geometry/docking not rewritten by $id")
    }
    ok(savedRibbon.any { script(it) == 13833 }, "ribbon actor initialization retained")
    ok(savedRibbon.any { it.type() == ServerPacket.IF_SETEVENTS }, "ribbon click events retained")
    println("PASS LayoutLoginProbe $checks checks: saved visibility, unchanged ownership, no saved geometry/docking clobber")
}

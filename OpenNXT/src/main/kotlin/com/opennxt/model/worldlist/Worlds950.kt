package com.opennxt.model.worldlist

import com.opennxt.OpenNXT
import java.nio.file.Files
import java.nio.file.Paths

/**
 * World 2 is Leagues II: Equilibrium on 31.214.141.202. World 1 is the normal game on 87.237.52.10.
 * The client connects to the host named here, on the same game port, so the two worlds are two processes.
 * Each world has its own address: one address cannot serve both worlds on these ports.
 */
object Worlds950 {
    const val STANDARD_HOST = "87.237.52.10"
    const val LEAGUES_HOST = "31.214.141.202"

    fun create(): WorldList = WorldList(arrayOf(
        WorldListEntry(
            id = 1,
            location = WorldListLocation(161, "Local"),
            flag = WorldFlag.createFlag(),
            activity = "All content",
            host = STANDARD_HOST,
            playercount = 0
        ),
        WorldListEntry(
            id = 2,
            location = WorldListLocation(161, "Local"),
            flag = WorldFlag.createFlag(),
            activity = "Leagues II: Equilibrium",
            host = LEAGUES_HOST,
            playercount = 0
        )
    ))

    /** This process publishes its own population and reads the other world's last published count. */
    fun refresh(list: WorldList) {
        val localHost = OpenNXT.config.gameHostname
        val localCount = try {
            com.rs.game.World.getPlayers().size
        } catch (_: Throwable) {
            0
        }
        val localId = if (localHost == LEAGUES_HOST) 2 else 1
        writeCount(localId, localCount)
        for (entry in list.entries) {
            entry.playercount = if (entry.host == localHost) localCount else readCount(entry.id)
        }
    }

    private fun countFile(id: Int): java.nio.file.Path {
        val configured = System.getProperty("opennxt.worldPopulationDir")?.trim()?.takeIf { it.isNotEmpty() }
        val directory = if (configured != null) Paths.get(configured) else Paths.get("..", "logs")
        return directory.resolve("world-$id.count")
    }

    private fun writeCount(id: Int, count: Int) {
        try {
            val path = countFile(id)
            Files.createDirectories(path.parent)
            Files.write(path, count.toString().toByteArray())
        } catch (_: Throwable) {
        }
    }

    private fun readCount(id: Int): Int = try {
        Files.readAllLines(countFile(id)).firstOrNull()?.trim()?.toIntOrNull() ?: 0
    } catch (_: Throwable) {
        0
    }
}

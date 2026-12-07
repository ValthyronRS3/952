package com.opennxt.net.login

import com.opennxt.model.Build
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.SocketAddress
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap

object LoginHandoffStore {
    data class LobbySnapshot(
        val build: Build,
        val username: String,
        val password: String,
        val remaining: ByteArray
    )

    private const val TTL_MS = 120_000L
    private val latestByHost = ConcurrentHashMap<String, LobbySnapshot>()

    fun remember(remoteAddress: SocketAddress?, request: LoginPacket.LobbyLoginRequest) {
        val key = hostKey(remoteAddress) ?: return

        request.remaining.markReaderIndex()
        val remaining = ByteArray(request.remaining.readableBytes())
        request.remaining.readBytes(remaining)
        request.remaining.resetReaderIndex()

        val snapshot = LobbySnapshot(
            build = request.build,
            username = request.username,
            password = request.password,
            remaining = remaining
        )
        latestByHost[key] = snapshot
        // World 1 accepts the lobby. Play Now opens a new connection on world 2, a different
        // process, so the in-memory map there is empty unless this snapshot is on disk.
        try {
            val path = snapshotFile(key)
            Files.createDirectories(path.parent)
            val temporary = path.resolveSibling(path.fileName.toString() + ".tmp")
            DataOutputStream(Files.newOutputStream(temporary)).use { out ->
                out.writeLong(System.currentTimeMillis())
                out.writeInt(snapshot.build.major)
                out.writeInt(snapshot.build.minor)
                out.writeUTF(snapshot.username)
                out.writeUTF(snapshot.password)
                out.writeInt(snapshot.remaining.size)
                out.write(snapshot.remaining)
            }
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (_: Exception) {
            // The lobby login itself still stands. Play Now needs this file; a failed write means the hop is rejected.
        }
    }

    /**
     * Drop any stored lobby credentials for this client. Called after a successful game attach
     * and again on every game logout/disconnect so a reconnect-style login cannot silently
     * resurrect another account (the snapshot is keyed by client IP only and the disk file is
     * shared across the two world JVMs).
     */
    fun forget(remoteAddress: SocketAddress?) {
        val key = hostKey(remoteAddress) ?: return
        latestByHost.remove(key)
        try {
            Files.deleteIfExists(snapshotFile(key))
        } catch (_: Exception) {
        }
    }

    /**
     * Disk is authoritative across the two world processes. If another JVM already deleted the
     * handoff file (logout / attach on the other world), in-memory copies on this JVM must not
     * keep handing out that username.
     */
    fun recall(remoteAddress: SocketAddress?): LobbySnapshot? {
        val key = hostKey(remoteAddress) ?: return null
        val loaded = load(key)
        if (loaded == null) {
            latestByHost.remove(key)
            return null
        }
        latestByHost[key] = loaded
        return loaded
    }

    private fun load(key: String): LobbySnapshot? {
        return try {
            val path = snapshotFile(key)
            if (!Files.isRegularFile(path)) return null
            DataInputStream(Files.newInputStream(path)).use { input ->
                val writtenAt = input.readLong()
                if (System.currentTimeMillis() - writtenAt > TTL_MS) return null
                val build = Build(input.readInt(), input.readInt())
                val username = input.readUTF()
                val password = input.readUTF()
                val size = input.readInt()
                if (username.isEmpty() || size < 0 || size > 1_048_576) return null
                val remaining = ByteArray(size)
                input.readFully(remaining)
                LobbySnapshot(build, username, password, remaining)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun snapshotFile(key: String): Path {
        val configured = System.getProperty("opennxt.worldPopulationDir")?.trim()?.takeIf { it.isNotEmpty() }
        val directory = if (configured != null) Paths.get(configured) else Paths.get("..", "logs")
        val safe = key.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return directory.resolve("login-handoff-$safe.dat")
    }

    private fun hostKey(remoteAddress: SocketAddress?): String? {
        val address = remoteAddress as? InetSocketAddress ?: return remoteAddress?.toString()
        return address.address?.hostAddress ?: address.hostString
    }
}

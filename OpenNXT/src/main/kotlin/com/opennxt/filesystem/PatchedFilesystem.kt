package com.opennxt.filesystem

import com.opennxt.ext.toByteArray
import com.opennxt.ext.toFilesystemHash
import com.opennxt.util.Whirlpool
import java.nio.ByteBuffer
import java.util.zip.CRC32

/**
 * Serves replacement single-file groups over a read-only cache. Each touched reference table is
 * rebuilt in memory with the new group's CRC, uncompressed CRC, sizes and a bumped version, so the
 * generated checksum table changes and the client downloads exactly the replaced groups again.
 * The cache on disk is never written.
 */
class PatchedFilesystem(
    private val base: Filesystem,
    replacements: Map<Int, Map<Int, ByteArray>>
) : Filesystem(base.path) {

    private val groups = HashMap<Long, ByteArray>()
    private val tables = HashMap<Int, ByteArray>()

    init {
        replacements.forEach { (index, files) ->
            val rawTable = base.readReferenceTable(index)
                ?: throw IllegalStateException("index $index has no reference table")
            val tableContainer = Container.decode(rawTable.duplicate())
            val table = ReferenceTable(base, index)
            table.decode(ByteBuffer.wrap(tableContainer.data))
            files.forEach { (group, data) ->
                val archive = table.archives[group]
                    ?: throw IllegalStateException("group $index:$group is not in the cache")
                check(archive.files.size == 1) { "group $index:$group holds ${archive.files.size} files" }
                val original = Container.decode(
                    base.read(index, group) ?: throw IllegalStateException("group $index:$group is missing")
                )
                archive.version++
                val raw = Container(data, original.compression, archive.version and 0xffff).compress().toByteArray()
                val packed = CRC32().apply { update(raw, 0, raw.size - 2) }
                archive.crc = packed.value.toInt()
                archive.hash = CRC32().apply { update(data) }.value.toInt()
                archive.compressedSize = raw.size - 2
                archive.uncompressedSize = data.size
                if (table.mask and 0x2 != 0) archive.whirlpool = Whirlpool.getHash(raw, 0, raw.size - 2)
                groups[key(index, group)] = raw
            }
            table.version++
            tables[index] = Container(table.encode().toByteArray(), tableContainer.compression, tableContainer.version)
                .compress().toByteArray()
        }
    }

    private fun key(index: Int, archive: Int): Long = (index.toLong() shl 32) or (archive.toLong() and 0xffffffffL)

    override fun exists(index: Int, archive: Int): Boolean =
        groups.containsKey(key(index, archive)) || base.exists(index, archive)

    override fun read(index: Int, archive: Int): ByteBuffer? =
        groups[key(index, archive)]?.let { ByteBuffer.wrap(it) } ?: base.read(index, archive)

    override fun read(index: Int, name: String): ByteBuffer? {
        val hash = name.toFilesystemHash()
        val table = getReferenceTable(index) ?: return null
        val archive = table.archives.entries.firstOrNull { it.value.name == hash }?.key ?: return null
        return read(index, archive)
    }

    override fun readReferenceTable(index: Int): ByteBuffer? =
        tables[index]?.let { ByteBuffer.wrap(it) } ?: base.readReferenceTable(index)

    override fun createIndex(id: Int) = base.createIndex(id)

    override fun write(index: Int, archive: Int, data: Container) = base.write(index, archive, data)

    override fun write(index: Int, archive: Int, compressed: ByteArray, version: Int, crc: Int) =
        base.write(index, archive, compressed, version, crc)

    override fun writeReferenceTable(index: Int, data: Container) = base.writeReferenceTable(index, data)

    override fun writeReferenceTable(index: Int, compressed: ByteArray, version: Int, crc: Int) =
        base.writeReferenceTable(index, compressed, version, crc)

    override fun numIndices(): Int = base.numIndices()
}

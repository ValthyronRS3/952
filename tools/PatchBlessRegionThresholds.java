package com.rs.cache.modern;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.GZIPOutputStream;

public class PatchBlessRegionThresholds {
  static final int[] BLESS_ROWS = {19580, 19581, 19582, 19583, 19584, 19585, 19586, 19587};
  static final int[] BLESS_OLD = {1, 3, 5, 9, 12, 16, 20, 26};
  static final int[] BLESS_NEW = {1, 2, 3, 4, 5, 6, 7, 8};
  static final int[] REGION_OLD = {50, 150, 275, 400};
  static final int[] REGION_NEW = {5, 15, 30, 50};

  public static void main(String[] a) throws Exception {
    Path root = Paths.get(a[0]);
    FlatCacheRepository repo = new FlatCacheRepository(root);

    byte[] data41 = repo.readDecodedContainer(2, 41);
    Map<Integer, byte[]> files41 = repo.readGroup(2, 41);
    for (int i = 0; i < BLESS_ROWS.length; i++) {
      if (BLESS_OLD[i] == BLESS_NEW[i]) { System.out.println("bless "+BLESS_ROWS[i]+": unchanged"); continue; }
      byte[] file = files41.get(BLESS_ROWS[i]);
      if (file == null) throw new IllegalStateException("missing bless row "+BLESS_ROWS[i]);
      int at = indexOf(data41, file);
      if (at < 0) throw new IllegalStateException("Cannot locate bless "+BLESS_ROWS[i]);
      int hits = replaceIntInRange(data41, at, file.length, BLESS_OLD[i], BLESS_NEW[i]);
      if (hits != 1) throw new IllegalStateException("bless "+BLESS_ROWS[i]+" hits="+hits+" for "+BLESS_OLD[i]);
      replaceIntInRange(file, 0, file.length, BLESS_OLD[i], BLESS_NEW[i]);
      System.out.println("bless "+BLESS_ROWS[i]+": "+BLESS_OLD[i]+" -> "+BLESS_NEW[i]+" at "+at);
    }
    byte[] league = files41.get(19883);
    if (league != null) {
      int at = indexOf(data41, league);
      if (at >= 0) {
        int hits = replaceIntInRange(data41, at, league.length, 26, 8);
        System.out.println("row 19883 blessing-max 26->8 hits="+hits);
      }
    }
    writeGroup(root, 2, 41, data41);

    byte[] data17 = repo.readDecodedContainer(17, 36);
    Map<Integer, byte[]> files17 = repo.readGroup(17, 36);
    byte[] enumFile = files17.get(71);
    if (enumFile == null) throw new IllegalStateException("enum 9287 file missing");
    int enumAt = indexOf(data17, enumFile);
    if (enumAt < 0) throw new IllegalStateException("Cannot locate enum 9287");
    byte[] working = enumFile.clone();
    for (int i = 0; i < REGION_OLD.length; i++) {
      int hits = replaceIntInRange(working, 0, working.length, REGION_OLD[i], REGION_NEW[i]);
      if (hits != 1) throw new IllegalStateException("enum val "+REGION_OLD[i]+" hits="+hits);
      System.out.println("enum 9287: "+REGION_OLD[i]+" -> "+REGION_NEW[i]);
    }
    System.arraycopy(working, 0, data17, enumAt, working.length);
    writeGroup(root, 17, 36, data17);

    FlatCacheRepository check = new FlatCacheRepository(root);
    Map<Integer, byte[]> again = check.readGroup(2, 41);
    for (int i = 0; i < BLESS_ROWS.length; i++)
      System.out.println("verify bless "+BLESS_ROWS[i]+" has "+BLESS_NEW[i]+": "+containsInt(again.get(BLESS_ROWS[i]), BLESS_NEW[i]));
    byte[] e = check.readGroup(17, 36).get(71);
    for (int v : REGION_NEW) System.out.println("verify enum has "+v+": "+containsInt(e, v));
    for (int v : REGION_OLD) System.out.println("verify enum lacks retail "+v+": "+!containsInt(e, v));
  }

  static boolean containsInt(byte[] b, int v) {
    if (b == null) return false;
    for (int i = 0; i + 4 <= b.length; i++) if (ByteBuffer.wrap(b).getInt(i) == v) return true;
    return false;
  }
  static int indexOf(byte[] hay, byte[] needle) {
    outer: for (int i = 0; i + needle.length <= hay.length; i++) {
      for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
      return i;
    }
    return -1;
  }
  static int replaceIntInRange(byte[] data, int offset, int length, int from, int to) {
    byte[] needle = ByteBuffer.allocate(4).putInt(from).array();
    byte[] nextVal = ByteBuffer.allocate(4).putInt(to).array();
    int hits = 0, end = offset + length;
    for (int i = offset; i + 4 <= end; i++) {
      if (data[i]==needle[0]&&data[i+1]==needle[1]&&data[i+2]==needle[2]&&data[i+3]==needle[3]) {
        System.arraycopy(nextVal, 0, data, i, 4); hits++;
      }
    }
    return hits;
  }
  static void writeGroup(Path root, int indexId, int groupId, byte[] payload) throws Exception {
    byte[] container = gzipContainer(payload);
    int crcVal = crc(container, container.length);
    Path target = root.resolve(String.valueOf(indexId)).resolve(groupId + ".dat");
    Path backup = root.resolve(String.valueOf(indexId)).resolve(groupId + ".dat.bak-thresholds");
    if (!Files.exists(backup)) Files.copy(target, backup);
    byte[] previous = Files.readAllBytes(target);
    int prevLen = FlatCacheRepository.containerLength(previous);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    out.write(container);
    if (previous.length == prevLen + 2) { out.write(previous[prevLen]); out.write(previous[prevLen + 1]); }
    Files.write(target, out.toByteArray());
    patchIndexCrc(root, indexId, groupId, crcVal);
    System.out.println("Wrote "+target);
  }
  static byte[] gzipContainer(byte[] payload) throws Exception {
    ByteArrayOutputStream gz = new ByteArrayOutputStream();
    try (GZIPOutputStream stream = new GZIPOutputStream(gz)) { stream.write(payload); }
    byte[] compressed = gz.toByteArray();
    ByteBuffer buf = ByteBuffer.allocate(9 + compressed.length);
    buf.put((byte) 2); buf.putInt(compressed.length); buf.putInt(payload.length); buf.put(compressed);
    return buf.array();
  }
  static int crc(byte[] data, int length) { CRC32 c = new CRC32(); c.update(data, 0, length); return (int) c.getValue(); }
  static void patchIndexCrc(Path root, int indexId, int groupId, int newCrc) throws Exception {
    Path refPath = root.resolve("255").resolve(indexId + ".dat");
    Path refBackup = root.resolve("255").resolve(indexId + ".dat.bak-thresholds");
    if (!Files.exists(refBackup)) Files.copy(refPath, refBackup);
    byte[] raw = Files.readAllBytes(refPath);
    int end = FlatCacheRepository.containerLength(raw);
    byte[] decoded = FlatCacheRepository.decodeContainer(raw);
    ByteBuffer buffer = ByteBuffer.wrap(decoded.clone());
    int format = buffer.get() & 255;
    if (format >= 6) buffer.getInt();
    int flags = buffer.get() & 255;
    int count = readCount(buffer, format);
    int[] groupIds = new int[count];
    int gid = 0;
    for (int i = 0; i < count; i++) { gid += readCount(buffer, format); groupIds[i] = gid; }
    if ((flags & 1) != 0) buffer.position(buffer.position() + 4 * count);
    int crcStart = buffer.position();
    int slot = -1;
    for (int i = 0; i < count; i++) if (groupIds[i] == groupId) slot = i;
    if (slot < 0) throw new IllegalStateException("group missing in "+indexId);
    buffer.putInt(crcStart + 4 * slot, newCrc);
    byte[] newContainer = gzipContainer(buffer.array());
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    out.write(newContainer);
    if (raw.length == end + 2) { out.write(raw[end]); out.write(raw[end + 1]); }
    Files.write(refPath, out.toByteArray());
    System.out.println("Updated CRC index="+indexId+" group="+groupId);
  }
  static int readCount(ByteBuffer buffer, int format) {
    return format >= 7 && buffer.get(buffer.position()) < 0 ? buffer.getInt() & 0x7fffffff : buffer.getShort() & 65535;
  }
}

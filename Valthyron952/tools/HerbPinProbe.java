package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
public class HerbPinProbe {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Properties pins = new Properties();
    try (java.io.InputStream in = HerbPinProbe.class.getResourceAsStream("/native950/herblore-fourthpass-950.properties")) { pins.load(in); }
    Set<String> need = new TreeSet<>();
    for (Native950HerbloreAssets.Row row : Native950HerbloreAssets.rows()) {
      if (!row.group.equals("mix")) continue;
      for (String k : Native950HerbloreAssets.identities(row)) if (pins.getProperty(k) == null) need.add(k);
    }
    for (String key : need) {
      int dot = key.indexOf('.'); String kind = key.substring(0, dot); int id = Integer.parseInt(key.substring(dot + 1));
      int idx = Native950HerbloreAssets.index(kind), sh = Native950HerbloreAssets.shift(kind);
      byte[] b = Cache.STORE.getIndexes()[idx].getFile(id >>> sh, id & ((1 << sh) - 1));
      StringBuilder hex = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) hex.append(String.format("%02x", x & 255));
      System.out.println("PIN " + key + "=" + hex);
    }
    Native950Production.Recipe r = null;
    for (Native950HerbloreAssets.Row row : Native950HerbloreAssets.rows()) if (row.group.equals("mix")) {
      List<String> p = new ArrayList<>(); Native950Production.Recipe rec = Native950HerbloreAssets.build(row, false, p);
      System.out.println("ROW " + row.record + " " + (rec == null ? "REJECT " + p : rec.label + " L" + rec.level + " xp" + rec.xp));
    }
  }
}

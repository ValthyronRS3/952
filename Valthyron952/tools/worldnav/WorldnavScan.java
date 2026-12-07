import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.utils.Utils;

import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.*;

/**
 * Round-6 worldnav read-only cache/map probe. Modes:
 *   scan out.tsv name1|name2|...      every placement (all map squares) whose definition name - or a transform
 *                                      child's name - is one of the names; prints id, child ids, options, type,
 *                                      rotation, footprint and tile
 *   near x,y,plane,rad ...            every object near a tile with name/options/type/rot/size and the tile's
 *                                      floor-free flag on each plane
 *   free x,y,plane x2,y2 ...          floor-free and cardinal walk steps of tiles; route between two tiles
 *   route fx,fy,plane tx,ty           walking route length between two tiles (alternative flag)
 *   reach x,y,plane id,ox,oy          zero-length route from tile to the placed object
 */
public class WorldnavScan {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        switch (a[1]) {
            case "scan": scan(a[2], a[3]); return;
            case "near": for (int i = 2; i < a.length; i++) near(a[i]); return;
            case "free": for (int i = 2; i < a.length; i++) free(a[i]); return;
            case "route": route(a[2], a[3]); return;
            case "reach": reach(a[2], a[3]); return;
            case "pin": for (int i = 2; i < a.length; i++) pin(a[i]); return;
            case "varbit": for (int i = 2; i < a.length; i++) varbit(Integer.parseInt(a[i])); return;
            case "stack": for (int i = 2; i < a.length; i++) stack(a[i]); return;
            case "partners": partners(a[2]); return;
            default: throw new IllegalArgumentException(a[1]);
        }
    }

    static ObjectDefinitions def(int id) { try { return ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { return null; } }
    static String opts(ObjectDefinitions d) {
        if (d == null || d.options == null) return "";
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < d.options.length; i++) { if (i > 0) s.append('|'); s.append(d.options[i] == null ? "" : d.options[i]); }
        return s.toString();
    }

    static void scan(String out, String names) throws Exception {
        Set<String> wanted = new HashSet<String>();
        for (String n : names.split("\\|")) wanted.add(n.toLowerCase());
        PrintWriter w = new PrintWriter(out, "UTF-8");
        w.println("# id\tname\tx\ty\tplane\ttype\trot\tsizeX\tsizeY\toptions\tvarp\tvarbit\tchildren");
        int regions = 0, hits = 0;
        for (int rx = 0; rx < 110; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive == -1 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            int rid = (rx << 8) | ry;
            List<WorldObject> objs;
            try { objs = World.getRegion(rid, true).getAllObjects(); } catch (Throwable broken) { continue; }
            regions++;
            if (objs != null) for (WorldObject o : objs) {
                ObjectDefinitions d = def(o.getId());
                if (d == null) continue;
                boolean match = d.name != null && wanted.contains(d.name.toLowerCase());
                StringBuilder kids = new StringBuilder();
                if (d.transforms != null) for (int c : d.transforms) {
                    ObjectDefinitions cd = c < 0 ? null : def(c);
                    if (cd != null && cd.name != null && wanted.contains(cd.name.toLowerCase())) match = true;
                    kids.append(c).append(':').append(cd == null ? "-" : cd.name).append(':').append(opts(cd)).append(' ');
                }
                if (!match) continue;
                hits++;
                w.println(o.getId() + "\t" + d.name + "\t" + o.getX() + "\t" + o.getY() + "\t" + o.getPlane() + "\t" + o.getType() + "\t" + o.getRotation()
                        + "\t" + d.sizeX + "\t" + d.sizeY + "\t" + opts(d) + "\t" + d.configId + "\t" + d.configFileId + "\t" + kids.toString().trim());
            }
            World.getRegions().remove(rid);
        }
        w.close();
        System.out.println("DONE regions=" + regions + " hits=" + hits);
    }

    static void near(String spec) {
        String[] p = spec.split(",");
        int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), plane = Integer.parseInt(p[2]), rad = Integer.parseInt(p[3]);
        System.out.println("NEAR " + spec);
        for (int pl = 0; pl < 4; pl++) {
            if (plane >= 0 && pl != plane) continue;
            for (int dx = -rad; dx <= rad; dx++) for (int dy = -rad; dy <= rad; dy++) {
                int tx = x + dx, ty = y + dy;
                Region r = World.getRegion(new WorldTile(tx, ty, pl).getRegionId(), true);
                WorldObject[] all = r.getAllObjects(pl, tx & 63, ty & 63);
                if (all == null) continue;
                for (WorldObject o : all) {
                    ObjectDefinitions d = def(o.getId());
                    String kids = "";
                    if (d != null && d.transforms != null) {
                        StringBuilder k = new StringBuilder(" varp=" + d.configId + " varbit=" + d.configFileId + " kids=");
                        for (int c : d.transforms) { ObjectDefinitions cd = c < 0 ? null : def(c); k.append(c).append(':').append(cd == null ? "-" : cd.name + "[" + opts(cd) + "]").append(' '); }
                        kids = k.toString();
                    }
                    System.out.println("  " + o.getId() + " '" + (d == null ? "?" : d.name) + "' [" + opts(d) + "] @" + o.getX() + "," + o.getY() + "," + o.getPlane()
                            + " type=" + o.getType() + " rot=" + o.getRotation() + " size=" + (d == null ? "?" : d.sizeX + "x" + d.sizeY) + " clip=" + (d == null ? "?" : d.clipType) + kids);
                }
            }
        }
    }

    static void free(String spec) {
        String[] p = spec.split(",");
        int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), plane = Integer.parseInt(p[2]);
        World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        StringBuilder steps = new StringBuilder();
        int[][] d = {{0,1},{0,-1},{1,0},{-1,0}}; String[] n = {"N","S","E","W"};
        for (int i = 0; i < 4; i++) if (World.checkWalkStep(plane, x, y, d[i][0], d[i][1], 1)) steps.append(n[i]);
        System.out.println("FREE " + spec + " floorFree=" + World.isFloorFree(plane, x, y, 1) + " tileFree=" + World.isTileFree(plane, x, y, 1)
                + " mask=0x" + Integer.toHexString(World.getMask(plane, x, y)) + " steps=" + steps);
    }

    static void route(String from, String to) {
        String[] f = from.split(","), t = to.split(",");
        int fx = Integer.parseInt(f[0]), fy = Integer.parseInt(f[1]), plane = Integer.parseInt(f[2]);
        int tx = Integer.parseInt(t[0]), ty = Integer.parseInt(t[1]);
        World.getRegion(new WorldTile(fx, fy, plane).getRegionId(), true);
        World.getRegion(new WorldTile(tx, ty, plane).getRegionId(), true);
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, fx, fy, plane, 1, new FixedTileStrategy(tx, ty), true);
        System.out.println("ROUTE " + from + " -> " + to + " steps=" + steps + " alternative=" + RouteFinder.lastIsAlternative());
    }

    static void reach(String from, String obj) {
        String[] f = from.split(","), o = obj.split(",");
        int fx = Integer.parseInt(f[0]), fy = Integer.parseInt(f[1]), plane = Integer.parseInt(f[2]);
        int id = Integer.parseInt(o[0]), ox = Integer.parseInt(o[1]), oy = Integer.parseInt(o[2]);
        Region r = World.getRegion(new WorldTile(ox, oy, plane).getRegionId(), true);
        WorldObject found = null;
        for (int slot = 0; slot < 4; slot++) { WorldObject c = r.getObjectWithSlot(plane, ox & 63, oy & 63, slot); if (c != null && c.getId() == id) found = c; }
        if (found == null) { System.out.println("REACH " + obj + " NOT PLACED"); return; }
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, fx, fy, plane, 1, new ObjectStrategy(found), false);
        System.out.println("REACH " + from + " -> " + obj + " steps=" + steps + " alternative=" + RouteFinder.lastIsAlternative());
    }

    static byte[] raw(String kind, int id) {
        if (kind.equals("varbit")) return Cache.STORE.getIndexes()[2].getFile(69, id);
        int index = kind.equals("object") ? 16 : kind.equals("item") ? 19 : kind.equals("npc") ? 18 : 20;
        int shift = index == 16 || index == 19 ? 8 : 7;
        return Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
    }
    static String sha(byte[] raw) throws Exception {
        StringBuilder s = new StringBuilder();
        for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(raw)) s.append(String.format("%02x", b & 255));
        return s.toString();
    }
    /** kind:id -> kind.id=sha256 of the raw definition bytes (object/item/npc/seq/varbit). */
    static void pin(String spec) throws Exception {
        String[] p = spec.split(":");
        if (p[0].equals("iface")) {
            String[] g = p[1].split("[.]");
            byte[] raw = Cache.STORE.getIndexes()[3].getFile(Integer.parseInt(g[0]), Integer.parseInt(g[1]));
            System.out.println(raw == null ? "PIN " + spec + " MISSING" : "iface." + p[1] + "=" + sha(raw) + "    # (" + raw.length + " bytes)");
            return;
        }
        if (p[0].equals("map")) {
            // fairy-ring convention: 5.<map archive>.<file> for files 0 and 3 of the tile's map square
            String[] t = p[1].split(",");
            int rx = Integer.parseInt(t[0]) >> 6, ry = Integer.parseInt(t[1]) >> 6, archive = Utils.getMapArchiveId(rx, ry);
            for (int file : new int[] { 0, 3 }) {
                byte[] raw = Cache.STORE.getIndexes()[5].getFile(archive, file);
                System.out.println(raw == null ? "PIN 5." + archive + "." + file + " MISSING" : "5." + archive + "." + file + "=" + sha(raw));
            }
            return;
        }
        if (p[0].equals("def16")) {
            int id = Integer.parseInt(p[1]);
            System.out.println("16." + (id >>> 8) + "." + (id & 255) + "=" + sha(raw("object", id)));
            return;
        }
        byte[] raw = raw(p[0], Integer.parseInt(p[1]));
        String name = "";
        if (p[0].equals("object")) name = String.valueOf(def(Integer.parseInt(p[1])).name);
        if (p[0].equals("item")) name = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(Integer.parseInt(p[1])).getName();
        if (p[0].equals("seq") && raw != null) name = "frames=" + com.rs.cache.loaders.AnimationDefinitions.getAnimationDefinitions(Integer.parseInt(p[1])).getEmoteClientCycles();
        System.out.println(raw == null ? "PIN " + spec + " MISSING" : p[0] + "." + p[1] + "=" + sha(raw) + "    # " + name + " (" + raw.length + " bytes)");
    }
    static void varbit(int id) {
        com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(id);
        System.out.println("VARBIT " + id + " baseVar=" + d.baseVar + " bits=" + d.startBit + ".." + d.endBit + " domain=" + d.varDomain);
    }
    static final List<String> UP = Arrays.asList("climb-up", "climb up", "ascend", "climb");
    static final List<String> DOWN = Arrays.asList("climb-down", "climb down", "descend", "climb");
    static String climbAt(int x, int y, int plane, List<String> wanted) {
        Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        WorldObject[] all = r.getAllObjects(plane, x & 63, y & 63);
        if (all == null) return null;
        for (WorldObject o : all) {
            ObjectDefinitions d = def(o.getId());
            if (d == null || d.options == null) continue;
            for (String opt : d.options) if (opt != null && wanted.contains(opt.toLowerCase())) return o.getId() + "'" + d.name + "'[" + opts(d) + "]";
        }
        return null;
    }
    static void stack(String spec) {
        String[] p = spec.split(",");
        int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]);
        for (int pl = 0; pl < 4; pl++) System.out.println("STACK " + x + "," + y + "," + pl + " up=" + climbAt(x, y, pl, UP) + " down=" + climbAt(x, y, pl, DOWN));
    }
    /** For every listed underground up-climb: does the same tile one plane up carry a climb object leading down? */
    static void partners(String path) throws Exception {
        int total = 0, partner = 0, nearby = 0, none = 0;
        for (String line : java.nio.file.Files.readAllLines(Paths.get(path))) {
            String[] f = line.split("	");
            if (f.length < 5) continue;
            int id = Integer.parseInt(f[0]), x = Integer.parseInt(f[1]), y = Integer.parseInt(f[2]), plane = Integer.parseInt(f[3]);
            if (plane >= 3) continue;
            total++;
            String back = climbAt(x, y, plane + 1, DOWN);
            String near = null;
            if (back == null) for (int r = 1; r <= 4 && near == null; r++) for (int dx = -r; dx <= r && near == null; dx++) for (int dy = -r; dy <= r && near == null; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                String c = climbAt(x + dx, y + dy, plane + 1, DOWN);
                if (c != null) near = (x + dx) + "," + (y + dy) + " " + c;
            }
            if (back != null) partner++; else if (near != null) nearby++; else none++;
            System.out.println("PARTNER id=" + id + " " + x + "," + y + "," + plane + " '" + f[4] + "' area=" + (f.length > 5 ? f[5] : "?") + " upperSameTile=" + back + " upperWithin4=" + near);
        }
        System.out.println("SUMMARY underground up-climbs=" + total + " sameTilePartner=" + partner + " offsetPartnerWithin4=" + nearby + " noPartner=" + none);
    }
}

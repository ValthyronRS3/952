import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;

/**
 * SKILLS15 thieving: read-only cache probe. Args after the cache path: obj=ids npc=ids item=ids varbit=ids seq=ids
 * spot=ids, scan=x,y,plane,radius (map placements; plane -1 = all) and find=<regex> (object names, whole map scan of the
 * given scan box). Ranges a-b are accepted in id lists.
 */
public final class ThievingSkills15Probe950 {
    static List<Integer> ids(String s) {
        List<Integer> out = new ArrayList<>();
        for (String p : s.split(",")) { p = p.trim(); if (p.isEmpty()) continue;
            if (p.indexOf('-', 1) > 0) { String[] r = p.split("-"); for (int i = Integer.parseInt(r[0]); i <= Integer.parseInt(r[1]); i++) out.add(i); }
            else out.add(Integer.parseInt(p)); }
        return out;
    }
    static void obj(int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null) { System.out.println("OBJ\t" + id + "\tMISSING"); return; }
        System.out.println("OBJ\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\tsize=" + d.sizeX + "x" + d.sizeY
            + "\ttransform=" + (d.transforms == null ? "-" : Arrays.toString(d.transforms)) + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId
            + "\tanim=" + (d.objectAnimation == null ? "-" : Arrays.toString(d.objectAnimation)));
    }
    static void npc(int id) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null) { System.out.println("NPC\t" + id + "\tMISSING"); return; }
        System.out.println("NPC\t" + id + "\t" + d.name + "\tcb=" + d.combatLevel + "\tsize=" + d.size + "\topts=" + Arrays.toString(d.menuOptions)
            + "\ttransform=" + (d.transformTo == null ? "-" : Arrays.toString(d.transformTo)) + "\tvarbit=" + d.varbitId + "\tvarp=" + d.varId
            + "\tparams=" + (d.clientScriptData == null ? "-" : new TreeMap<Integer, Object>(d.clientScriptData)));
    }
    static void item(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null) { System.out.println("ITEM\t" + id + "\tMISSING"); return; }
        System.out.println("ITEM\t" + id + "\t" + d.name + "\tstack=" + d.isStackable() + "\tnoted=" + d.isNoted() + "\tnote=" + d.getCertId()
            + "\topts=" + Arrays.toString(d.inventoryOptions) + "\tground=" + Arrays.toString(d.groundOptions)
            + "\tparams=" + (d.clientScriptData == null ? "-" : new TreeMap<Integer, Object>(d.clientScriptData)));
    }
    static void varbit(int id) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
        System.out.println("VARBIT\t" + id + "\tdomain=" + d.varDomain + "\tbase=" + d.baseVar + "\tbits=" + d.startBit + "-" + d.endBit);
    }
    static void seq(int id) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127);
        if (raw == null) { System.out.println("SEQ\t" + id + "\tABSENT"); return; }
        AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(id);
        StringBuilder sb = new StringBuilder();
        if (d.handledSounds != null) for (int f = 0; f < d.handledSounds.length; f++) {
            int[] v = d.handledSounds[f]; if (v == null || v.length == 0) continue;
            for (int x : v) { int sound = x >>> 8; sb.append(" f").append(f).append(":").append(sound).append(Cache.STORE.getIndexes()[14].archiveExists(sound) ? "" : "(NOARCH)"); }
        }
        TreeSet<Integer> sets = new TreeSet<>(); if (d.anIntArray2139 != null) for (int f : d.anIntArray2139) sets.add(f >>> 16);
        System.out.println("SEQ\t" + id + "\tframes=" + (d.anIntArray2139 == null ? -1 : d.anIntArray2139.length) + "\tms=" + d.getEmoteTime() + "\tsets=" + sets
            + "\thands=" + d.leftHandItem + "/" + d.rightHandItem
            + "\tsounds:" + (sb.length() == 0 ? " none" : sb.toString()));
    }
    static void spot(int id) {
        byte[] raw = Cache.STORE.getIndexes()[21].getFile(id >>> 8, id & 255);
        if (raw == null) { System.out.println("SPOT\t" + id + "\tABSENT"); return; }
        GraphicDefinitions d = GraphicDefinitions.getGraphicDefinitions(id);
        System.out.println("SPOT\t" + id + "\tmodel=" + d.modelId + "\tseq=" + d.emoteId);
    }
    static void scan(int cx, int cy, int plane, int radius, String regex) {
        java.util.regex.Pattern rx = regex == null ? null : java.util.regex.Pattern.compile(regex, java.util.regex.Pattern.CASE_INSENSITIVE);
        Set<String> seen = new TreeSet<>();
        for (int p = plane < 0 ? 0 : plane; p <= (plane < 0 ? 3 : plane); p++)
            for (int x = cx - radius; x <= cx + radius; x++)
                for (int y = cy - radius; y <= cy + radius; y++) {
                    int regionId = ((x >> 6) << 8) + (y >> 6);
                    Region region;
                    try { region = World.getRegion(regionId, true); } catch (Throwable t) { continue; }
                    WorldObject[] objects;
                    try { objects = region.getAllObjects(p, x & 63, y & 63); } catch (Throwable t) { continue; }
                    if (objects == null) continue;
                    for (WorldObject o : objects) {
                        if (o == null) continue;
                        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                        String name = d == null ? "?" : d.name;
                        String tnames = "";
                        if (d != null && d.transforms != null) { StringBuilder b = new StringBuilder(); for (int t : d.transforms) if (t > 0) { ObjectDefinitions td = ObjectDefinitions.getObjectDefinitions(t); b.append(t).append(":").append(td == null ? "?" : td.name).append(Arrays.toString(td == null ? null : td.options)).append(' '); } tnames = b.toString(); }
                        if (rx != null && !rx.matcher(name + " " + tnames).find()) continue;
                        seen.add(String.format("%d,%d,%d\t%d\t%s\ttype=%d rot=%d\topts=%s\tvarbit=%d varp=%d\t%s", x, y, p, o.getId(), name, o.getType(), o.getRotation(),
                            d == null ? "-" : Arrays.toString(d.options), d == null ? -1 : d.configFileId, d == null ? -1 : d.configId, tnames));
                    }
                }
        for (String s : seen) System.out.println("MAP\t" + s);
        World.getRegions().clear();
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String find = null;
        for (int i = 1; i < args.length; i++) if (args[i].startsWith("find=")) find = args[i].substring(5);
        for (int i = 1; i < args.length; i++) {
            String[] kv = args[i].split("=", 2); if (kv.length != 2) continue;
            switch (kv[0]) {
                case "obj": for (int id : ids(kv[1])) obj(id); break;
                case "npc": for (int id : ids(kv[1])) npc(id); break;
                case "item": for (int id : ids(kv[1])) item(id); break;
                case "varbit": for (int id : ids(kv[1])) varbit(id); break;
                case "seq": for (int id : ids(kv[1])) seq(id); break;
                case "spot": for (int id : ids(kv[1])) spot(id); break;
                case "npcopt": { java.util.regex.Pattern rx = java.util.regex.Pattern.compile(kv[1], java.util.regex.Pattern.CASE_INSENSITIVE);
                    for (int id = 0; id < 40000; id++) { NPCDefinitions d; try { d = NPCDefinitions.getNPCDefinitions(id); } catch (Throwable t) { continue; }
                        if (d == null || d.menuOptions == null) continue; for (String o : d.menuOptions) if (o != null && rx.matcher(o).matches()) { npc(id); break; } } break; }
                case "objopt": { java.util.regex.Pattern rx = java.util.regex.Pattern.compile(kv[1], java.util.regex.Pattern.CASE_INSENSITIVE);
                    for (int id = 0; id < 140000; id++) { ObjectDefinitions d; try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
                        if (d == null || d.options == null) continue; for (String o : d.options) if (o != null && rx.matcher(o).matches()) { obj(id); break; } } break; }
                case "structs": { java.util.regex.Pattern rx = java.util.regex.Pattern.compile(kv[1], java.util.regex.Pattern.CASE_INSENSITIVE);
                    for (int id = 0; id < 80000; id++) { com.rs.cache.loaders.rs3.RS3GeneralRequirementMap m;
                        try { m = com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(id); } catch (Throwable t) { continue; }
                        if (m == null || m.getValues() == null) continue; boolean hit = false;
                        for (Object v : m.getValues().values()) if (v instanceof String && rx.matcher((String) v).find()) hit = true;
                        if (hit) System.out.println("STRUCT\t" + id + "\t" + new TreeMap<Long, Object>(m.getValues())); } break; }
                case "struct": for (int id : ids(kv[1])) { com.rs.cache.loaders.rs3.RS3GeneralRequirementMap m = com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(id);
                        System.out.println("STRUCT\t" + id + "\t" + (m == null || m.getValues() == null ? "-" : new TreeMap<Long, Object>(m.getValues()))); } break;
                case "clip": { String[] s = kv[1].split(","); int cx = Integer.parseInt(s[0]), cy = Integer.parseInt(s[1]), pl = Integer.parseInt(s[2]), r = Integer.parseInt(s[3]);
                    for (int x = cx - r; x <= cx + r; x++) World.getRegion(((x >> 6) << 8) + (cy >> 6), true);
                    for (int y = cy + r; y >= cy - r; y--) { StringBuilder b = new StringBuilder(String.format("%5d ", y));
                        for (int x = cx - r; x <= cx + r; x++) { World.getRegion(((x >> 6) << 8) + (y >> 6), true);
                            boolean free = World.isFloorFree(pl, x, y); boolean n = World.checkWalkStep(pl, x, y, 0, 1, 1), e = World.checkWalkStep(pl, x, y, 1, 0, 1);
                            b.append(free ? (n && e ? '.' : n ? '|' : e ? '_' : '+') : '#'); }
                        System.out.println("CLIP " + b); }
                    StringBuilder h = new StringBuilder("CLIP x0=" + (cx - r)); System.out.println(h); World.getRegions().clear(); break; }
                case "free": { // free=x,y,plane;x,y,plane...: is the tile floor-free in the 950 map (loads the region)
                    for (String t : kv[1].split(";")) { String[] c = t.split(","); int x = Integer.parseInt(c[0]), y = Integer.parseInt(c[1]), pl = Integer.parseInt(c[2]);
                        try { World.getRegion(((x >> 6) << 8) + (y >> 6), true); System.out.println("FREE	" + x + "," + y + "," + pl + "	" + World.isFloorFree(pl, x, y)); }
                        catch (Throwable e) { System.out.println("FREE	" + x + "," + y + "," + pl + "	ERROR " + e); } }
                    World.getRegions().clear(); break; }
                case "scan": { String[] s = kv[1].split(","); scan(Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3]), find); break; }
                default: break;
            }
        }
        System.out.println("DONE");
    }
}

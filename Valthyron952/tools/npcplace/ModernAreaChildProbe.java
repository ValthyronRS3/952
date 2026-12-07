import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.Native950MeleeReach;

import java.nio.file.Paths;
import java.security.MessageDigest;

/**
 * Checks the transform children the 20 Anachronia varbit shells resolve to: are they concrete,
 * named, model-bearing definitions the authored channel can actually create, and does the shell's
 * published tile still take the child's own footprint? Also prints the varbit index at which each
 * child appears, read from the shell's own transform array, so the "set the varbit instead" option
 * can be assessed from cache evidence rather than assumed.
 *
 * <p>Usage: {@code ModernAreaChildProbe <cache-dir> <shellId:childId:x:y:plane> ...}
 */
public final class ModernAreaChildProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] cell = args[i].split(":");
            int shell = Integer.parseInt(cell[0]), child = Integer.parseInt(cell[1]);
            int x = Integer.parseInt(cell[2]), y = Integer.parseInt(cell[3]), plane = Integer.parseInt(cell[4]);
            NPCDefinitions shellDef = NPCDefinitions.getNPCDefinitions(shell);
            StringBuilder indices = new StringBuilder();
            if (shellDef != null && shellDef.transformTo != null)
                for (int slot = 0; slot < shellDef.transformTo.length; slot++)
                    if (shellDef.transformTo[slot] == child) {
                        if (indices.length() > 0) indices.append(',');
                        indices.append(slot == shellDef.transformTo.length - 1 ? "default" : String.valueOf(slot));
                    }
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(child >>> 7, child & 127);
            String name = "-", options = "-", transform = "-";
            int size = -1, models = -1, level = -1;
            boolean diagnostic = false; String reason = "";
            if (raw != null) {
                NPCDefinitions def = NPCDefinitions.decodeStrict947(child, raw, null);
                name = String.valueOf(def.name); size = def.size; level = def.combatLevel;
                models = def.models == null ? 0 : def.models.length;
                transform = def.transformTo == null ? "-" : "PRESENT";
                StringBuilder opt = new StringBuilder();
                if (def.menuOptions != null) for (String o : def.menuOptions) if (o != null) {
                    if (opt.length() > 0) opt.append('|'); opt.append(o);
                }
                options = opt.length() == 0 ? "<none>" : opt.toString();
            }
            try { NPC probe = NPC.createNative950Diagnostic(child, new WorldTile(3222, 3218, 0)); diagnostic = probe != null; }
            catch (RuntimeException refused) { reason = refused.getMessage(); }
            WorldTile tile = new WorldTile(x, y, plane);
            World.getRegion(tile.getRegionId(), true);
            int footprint = size < 1 ? 1 : size;
            World.getRegion(new WorldTile(x + footprint, y + footprint, plane).getRegionId(), true);
            boolean standable = Native950MeleeReach.clearFootprint(tile, footprint);
            String nearest = standable ? "-" : nearestClear(tile, footprint);
            System.out.println("CHILD\tshell=" + shell + "\tchild=" + child + "\tname=" + name
                    + "\tvarbitIndex=" + (indices.length() == 0 ? "<none>" : indices.toString())
                    + "\tshellVarbit=" + (shellDef == null ? -1 : shellDef.varbitId)
                    + "\tsize=" + size + "\tlevel=" + level + "\tmodels=" + models
                    + "\ttransform=" + transform + "\tdiagnostic=" + diagnostic + "\treason=" + reason
                    + "\toptions=" + options + "\ttile=" + x + "," + y + "," + plane
                    + "\tstandable=" + standable + "\tnearest=" + nearest
                    + "\tsha256=" + (raw == null ? "-" : sha256(raw)));
        }
    }

    static String nearestClear(WorldTile tile, int size) {
        for (int radius = 1; radius <= 8; radius++)
            for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
                WorldTile candidate = new WorldTile(tile.getX() + dx, tile.getY() + dy, tile.getPlane());
                World.getRegion(candidate.getRegionId(), true);
                if (Native950MeleeReach.clearFootprint(candidate, size))
                    return candidate.getX() + "," + candidate.getY() + "(d=" + radius + ")";
            }
        return "none<=8";
    }

    static String sha256(byte[] data) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", v & 255));
        return hex.toString();
    }
}

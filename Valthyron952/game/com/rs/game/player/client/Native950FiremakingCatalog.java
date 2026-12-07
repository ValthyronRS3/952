package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.player.actions.firemaking.defs.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Fourth-pass Firemaking table (resources/native950/firemaking-logs-950.tsv) and the additive
 * fourth-pass cache pins (firemaking-fourthpass-950.properties). The {@link Log} enum stays the
 * source used by the original actions; every row here is cross-checked against it at verification
 * time so the two tables cannot drift apart.
 */
public final class Native950FiremakingCatalog {
    /** Firemaking level cap in this revision (Skills caps index 11 at 110). */
    public static final int LEVEL_CAP=110;
    /** Permanent bonfires (wiki: Bonfire (Yeti Town), Bonfire (Tower of Voices), Bonfire (Max Guild), Fire pit (Menaphos), Fire (Mazcab), Bonfire (Hollow Hill)). */
    private static final int[] PERMANENT_BONFIRES={43897,43898,110269,110270,110271,110272,110273,110274,110279,110280,136974,136975};
    private static final int[] EXCLUDED_ITEMS={3239,42297,2511,53457};
    private static final Properties PINS=new Properties();
    private static final Map<Integer,Row> ROWS;
    private static Object store;
    private static final Map<String,Boolean> checked=new HashMap<String,Boolean>();

    public static final class Row {
        public final int itemId,level,bonfireTicks,fireObjectId,burnSeconds,boostMinutes,bonfireGfx,lightOption;
        public final double lightXp,bonfireXp,bonfireXp99;
        public final String name,notes;
        public final boolean members;
        Row(String[] r) {
            if (r.length < 13) throw new IllegalArgumentException("Short firemaking row: "+String.join("|",r));
            itemId=Integer.parseInt(r[0]);name=r[1];level=Integer.parseInt(r[2]);lightXp=Double.parseDouble(r[3]);
            bonfireXp=Double.parseDouble(r[4]);bonfireXp99=Double.parseDouble(r[5]);bonfireTicks=Integer.parseInt(r[6]);
            fireObjectId=Integer.parseInt(r[7]);burnSeconds=Integer.parseInt(r[8]);boostMinutes=Integer.parseInt(r[9]);
            bonfireGfx=Integer.parseInt(r[10]);lightOption=Integer.parseInt(r[11]);members="yes".equalsIgnoreCase(r[12]);
            notes=r.length > 13 ? r[13] : "";
            if (itemId < 1 || level < 1 || level > LEVEL_CAP || lightXp <= 0 || bonfireXp <= 0 || bonfireXp99 < 0
                    || bonfireTicks < 1 || fireObjectId < 1 || burnSeconds < 1 || boostMinutes < 1 || boostMinutes > 90
                    || lightOption < 1 || lightOption > 5)
                throw new IllegalArgumentException("Invalid firemaking row "+itemId);
        }
        /** Burn time in engine ticks, matching {@link Log#getLife()} / 600. */
        public int burnTicks() { return (int)Math.round(burnSeconds/0.6); }
    }

    static {
        try (InputStream in=Native950FiremakingCatalog.class.getResourceAsStream("/native950/firemaking-fourthpass-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing firemaking fourth-pass bindings");
            PINS.load(in);
        } catch (IOException e) { throw new ExceptionInInitializerError(e); }
        Map<Integer,Row> rows=new LinkedHashMap<Integer,Row>();
        for (String[] r : rows("firemaking-logs-950.tsv")) {
            Row row=new Row(r);
            if (rows.put(row.itemId,row) != null) throw new IllegalStateException("Duplicate firemaking row "+row.itemId);
            for (int excluded : EXCLUDED_ITEMS) if (excluded == row.itemId) throw new IllegalStateException("Excluded log admitted: "+excluded);
        }
        ROWS=Collections.unmodifiableMap(rows);
    }
    private Native950FiremakingCatalog() { }

    static List<String[]> rows(String resource) {
        List<String[]> rows=new ArrayList<String[]>();
        try (InputStream in=Native950FiremakingCatalog.class.getResourceAsStream("/native950/"+resource)) {
            if (in == null) throw new IllegalStateException("Missing "+resource);
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
            String line;
            while ((line=reader.readLine()) != null) if (!line.isEmpty() && !line.startsWith("#")) rows.add(line.split("\t",-1));
        } catch (IOException e) { throw new IllegalStateException(e); }
        return rows;
    }

    public static Row row(int itemId) { return ROWS.get(itemId); }
    public static Row row(Log log) { return log == null ? null : ROWS.get(log.getLogId()); }
    public static List<Row> rows() { return Collections.unmodifiableList(new ArrayList<Row>(ROWS.values())); }
    public static int[] permanentBonfireIds() { return PERMANENT_BONFIRES.clone(); }

    /** True for a pin listed in the fourth-pass file whose raw 950 definition bytes still match. */
    static synchronized boolean pinned(String kind,int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (store != Cache.STORE) { store=Cache.STORE;checked.clear(); }
        String key=kind+"."+id;
        if (!checked.containsKey(key)) {
            boolean valid=false;String expected=PINS.getProperty(key);
            if (expected != null) try {
                int index="object".equals(kind)?16:"item".equals(kind)?19:"npc".equals(kind)?18:"sequence".equals(kind)?20:-1;
                int shift=index==18||index==20?7:8;
                byte[] raw=index < 0 ? null : Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                if (raw != null) {
                    StringBuilder hash=new StringBuilder();
                    for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x",b&255));
                    valid=expected.equals(hash.toString());
                }
            } catch (Exception absent) { valid=false; }
            checked.put(key,valid);
        }
        return checked.get(key);
    }
    static boolean hasPin(String kind,int id) { return PINS.containsKey(kind+"."+id); }

    /** A pinned permanent bonfire scenery object ("Add logs to" / "Cook on|at" / "Configure"), never expiring. */
    public static boolean isPermanentBonfire(WorldObject object) {
        if (object == null) return false;
        boolean listed=false;
        for (int id : PERMANENT_BONFIRES) listed|=id == object.getId();
        if (!listed || !pinned("object",object.getId())) return false;
        ObjectDefinitions definition=object.getDefinitions();
        if (definition == null || definition.transforms != null || definition.options == null) return false;
        for (String option : definition.options) if ("Add logs to".equalsIgnoreCase(option)) return true;
        return false;
    }
    /** Option index (1-based) of "Add logs to" on a permanent bonfire, or 0. */
    public static int addLogsOption(WorldObject object) {
        if (!isPermanentBonfire(object)) return 0;
        String[] options=object.getDefinitions().options;
        for (int i=0;i<options.length;i++) if ("Add logs to".equalsIgnoreCase(options[i])) return i+1;
        return 0;
    }
    /** True when this object option is the permanent bonfires' cached "Add logs to" or a portable brazier's "Add logs". */
    public static boolean addsLogs(WorldObject object,int option) {
        return option>0 && (addLogsOption(object)==option || Native950PortableBrazier.addLogsOption(object)==option);
    }

    /**
     * Gnomish firelighters: one firelighter turns one set of ordinary Logs into the matching coloured
     * logs and is consumed (wiki: Gnomish firelighters). Ids verified by probe and pinned in this
     * skill's file; the coloured logs then light for 50 XP with their own fire object.
     */
    private static final int[][] FIRELIGHTERS={{7329,7404},{7330,7405},{7331,7406},{10326,10329},{10327,10328}};

    /** The coloured log this pair of items makes, or 0 when they are not a firelighter and Logs. */
    public static int firelighterProduct(int first,int second) {
        int firelighter=first==1511?second:second==1511?first:0;
        if (firelighter==0||!pinned("item",firelighter)||!Native950Firemaking.isSupportedLog(1511)) return 0;
        for (int[] pair:FIRELIGHTERS)
            if (pair[0]==firelighter&&Native950Firemaking.isSupportedLog(pair[1])) return pair[1];
        return 0;
    }

    /** Atomic exchange: one Logs and one firelighter out, one coloured log in. */
    public static boolean applyFirelighter(com.rs.game.player.Player player,int first,int second) {
        int product=firelighterProduct(first,second);
        int firelighter=first==1511?second:first;
        if (product==0||player==null||!player.isNative950()) return false;
        if (!Native950Skilling.exchange(player,new com.rs.game.item.Item[]{new com.rs.game.item.Item(1511,1),
                new com.rs.game.item.Item(firelighter,1)},new com.rs.game.item.Item[]{new com.rs.game.item.Item(product,1)})) {
            player.getPackets().sendGameMessage("You need a set of logs and a firelighter with room for the result.");
            return false;
        }
        player.getPackets().sendGameMessage("You treat the logs with the firelighter.");
        return true;
    }

    /**
     * The summoned familiar that helps with Firemaking, or 0. A Pyrelord (NPC 7377, 46 Summoning) and
     * a Forge regent (NPC 7335, 76 Summoning) both act as a tinderbox and add flat experience to a log
     * lit on the ground (wiki: Pyrelord, Forge regent). Both ids are pinned in this skill's file.
     */
    public static int assistingFamiliar(com.rs.game.player.Player player) {
        if (player==null||!player.isNative950()) return 0;
        int pouch;
        try { pouch=Native950Familiars.snapshot(player)[0]; } catch (RuntimeException unavailable) { return 0; }
        Native950Familiars.Profile profile=pouch==0?null:Native950Familiars.profile(pouch);
        if (profile==null) return 0;
        return (profile.npcId==7377||profile.npcId==7335)&&pinned("npc",profile.npcId)?profile.npcId:0;
    }

    /**
     * Standing next to a fire. A player-lit fire is 1x1, so this is the original "distance 1"; the
     * permanent bonfires are up to 7x7 and their WorldObject tile is the south-west corner, so the
     * allowance grows with the cached footprint instead of forcing the player onto that one corner.
     */
    public static boolean withinReach(com.rs.game.player.Player player,WorldObject object) {
        if (player==null||object==null) return false;
        ObjectDefinitions definition=object.getDefinitions();
        int size=definition==null?1:Math.max(1,Math.max(definition.sizeX,definition.sizeY));
        return player.withinDistance(object,size);
    }

    /** Fails loudly when a pin, a row or the Log enum disagree with the paired 950 cache. */
    public static void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Firemaking catalog requires the current950 cache");
        for (String key : PINS.stringPropertyNames()) {
            int dot=key.indexOf('.');
            if (!pinned(key.substring(0,dot),Integer.parseInt(key.substring(dot+1)))) throw new IllegalStateException("Changed firemaking cache asset "+key);
        }
        for (Row row : ROWS.values()) {
            Log log=Log.forId(row.itemId);
            if (log == null) throw new IllegalStateException("Firemaking row without Log enum entry: "+row.itemId);
            if (log.getLevel() != row.level || Math.abs(log.getExperience()-row.lightXp) > 1e-9 || log.getFireId() != row.fireObjectId
                    || log.getLife() != row.burnTicks()*600 || log.getBoostTime() != row.boostMinutes || log.getBonfireGFX() != row.bonfireGfx)
                throw new IllegalStateException("Log enum and firemaking-logs-950.tsv disagree for "+row.name);
            if (!Native950Firemaking.supports(log)) throw new IllegalStateException("Unsupported firemaking row in this cache: "+row.name);
            Native950ItemCatalog.Entry entry=Native950Firemaking.itemEntry(row.itemId);
            if (entry == null || !row.name.equals(entry.name) || !"Light".equalsIgnoreCase(entry.option(row.lightOption)))
                throw new IllegalStateException("Light option mismatch for "+row.name);
            if (!Native950Firemaking.isFireObject(new WorldObject(row.fireObjectId,10,0,3217,3257,0)))
                throw new IllegalStateException("Fire object not verified for "+row.name+": "+row.fireObjectId);
            if (!Native950PlayerEffects.isVerifiedGraphic(row.bonfireGfx)) throw new IllegalStateException("Bonfire graphic not verified: "+row.bonfireGfx);
        }
        for (int id : PERMANENT_BONFIRES) if (!isPermanentBonfire(new WorldObject(id,10,0,3217,3257,0)))
            throw new IllegalStateException("Permanent bonfire not verified: "+id);
        for (int id : new int[]{590,592}) if (Native950Firemaking.itemEntry(id) == null) throw new IllegalStateException("Tinderbox/ashes identity missing");
        // 26 Sep 2026 wiki pass identities (all SHA-pinned above): brazier options, protean Light, the spirit table.
        if (Native950PortableBrazier.addLogsOption(new WorldObject(Native950PortableBrazier.OBJECT,10,0,3217,3257,0)) != 0
                || !"Add logs".equalsIgnoreCase(ObjectDefinitions.getObjectDefinitions(Native950PortableBrazier.OBJECT).options[0]))
            throw new IllegalStateException("Portable brazier scenery changed");
        if (!Native950Firemaking.supports(Log.PROTEAN) || !Native950Firemaking.isFireObject(new WorldObject(Native950ProteanLogs.FIRE,10,0,3217,3257,0)))
            throw new IllegalStateException("Protean logs or their fire changed");
        for (int[] row : Native950FireSpirit.MAIN) if (!pinned("item",row[0])) throw new IllegalStateException("Fire-spirit reward unpinned: "+row[0]);
        for (int[] row : Native950FireSpirit.CHARMS) if (!pinned("item",row[0])) throw new IllegalStateException("Fire-spirit charm unpinned: "+row[0]);
        Native950FiremakingProduction.verifyCacheBindings();
    }
}

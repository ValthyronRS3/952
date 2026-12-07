package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.util.*;

/** Wiki-authored boss profiles. Only profiles created here override cache accuracy (H45). */
final class Native950BossProfiles {
    private static final Map<String, Map<Integer, Row>> ROWS = new HashMap<String, Map<Integer, Row>>();
    private static final Map<String, Native950NpcCombatProfile> PROFILES = new HashMap<String, Native950NpcCombatProfile>();
    private static final Map<Native950NpcCombatProfile, int[]> ACCURACY = new WeakHashMap<Native950NpcCombatProfile, int[]>();
    private Native950BossProfiles() { }

    static synchronized Native950NpcCombatProfile profile(String key, int npcId) {
        String id = key + ":" + npcId;
        Native950NpcCombatProfile p = PROFILES.get(id);
        if (p == null) { p = build(row(key,npcId), new Scale()); PROFILES.put(id,p); }
        return p;
    }
    static synchronized Row row(String key, int npcId) {
        Row r = rows(key).get(npcId);
        if (r == null) throw new IllegalArgumentException("Missing boss profile " + key + ":" + npcId);
        return r;
    }
    /** All authored combat rows, including adds; identity forms may also name non-combat actors. */
    static synchronized Map<Integer,Row> rows(String key) {
        Map<Integer,Row> rows = ROWS.get(key);
        if (rows == null) {
            rows = new LinkedHashMap<Integer,Row>();
            for (Map<String,String> data : Native950BossDataTable.load(key,"profiles.tsv")) {
                Row r = parse(data);
                if (rows.put(r.npcId,r) != null) throw new IllegalArgumentException("Duplicate boss profile " + key + ":" + r.npcId);
            }
            rows = Collections.unmodifiableMap(rows);
            ROWS.put(key, rows);
        }
        return rows;
    }
    static Native950NpcCombatProfile derive(String key, int npcId, Scale scale) {
        if (scale == null) throw new IllegalArgumentException("Null profile scale");
        return build(row(key,npcId),scale);
    }
    static synchronized int accuracy(Native950NpcCombatProfile profile, int damageType) {
        int[] a = ACCURACY.get(profile);
        return a == null || damageType < 0 || damageType > 3 ? -1 : a[damageType];
    }
    static Native950BossDefences defences(String key, int npcId) {
        Row r = row(key,npcId);
        Native950BossDefences.Builder b = Native950BossDefences.builder().stunImmune(r.immuneStun).bindImmune(r.immuneBind)
                .poisonImmune(r.immunePoison).drainImmune(r.immuneDrain).deflectImmune(r.immuneDeflect).prayer(r.headIconPrayer);
        // A published zero affinity is style immunity (Dagannoth Kings); never replace it with a default.
        for (int style = 0; style < 3; style++) if (r.affinity[style+1] == 0) b.immune(style);
        return b.build();
    }
    static synchronized void verify(String key) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Boss profiles require the 950 cache");
        List<Map<String,String>> source = Native950BossDataTable.load(key,"profiles.tsv");
        Native950QuestPinFile.verify(Native950BossDataTable.path(key,"pins.properties"));
        for (Map<String,String> data : source) {
            Row r = row(key,Native950BossDataTable.integer(data,"npcId"));
            byte[] raw = Native950QuestPinFile.raw(Native950QuestPinFile.npcKey(r.npcId));
            if (raw == null) throw new IllegalStateException("Missing boss definition " + r.npcId);
            NPCDefinitions d = NPCDefinitions.decodeStrict947(r.npcId,raw,null);
            if (d.size != r.size) throw new IllegalStateException("Boss size disagrees with cache " + r.npcId);
            int[] params={29,4,3,2865,14}; int[] values={r.accuracy[0],r.accuracy[1],r.accuracy[2],r.armour,r.speedTicks};
            for (int i=0;i<params.length;i++) {
                Object value=d.clientScriptData==null?null:d.clientScriptData.get(params[i]);
                if (!(value instanceof Integer) || values[i] < 0) continue;
                int cache=((Integer)value).intValue();
                if(cache != values[i] && !acknowledged(r.cacheDisagreement,params[i],cache))
                    throw new IllegalStateException("Unacknowledged cache disagreement " + r.npcId + " p" + params[i] + "=" + cache + ", wiki=" + values[i]);
            }
            profile(key,r.npcId);
        }
    }
    private static boolean acknowledged(String text,int param,int value) {
        String token="p"+param+"="+value;
        return Arrays.asList(text.split(";",-1)).contains(token)
                || (param==29 && Arrays.asList(text.split(";",-1)).contains("acc29="+value));
    }
    static boolean hasData(String key) { return key != null && Native950BossProfiles.class.getResource(Native950BossDataTable.path(key,"profiles.tsv")) != null; }

    private static synchronized Native950NpcCombatProfile build(Row r, Scale s) {
        int lp=s.lifePoints()>0?s.lifePoints():r.lifePoints, style=s.primaryStyle()>=0?s.primaryStyle():r.primaryStyle;
        // HP storage has ten-LP precision; preserve exact source LP in Row and round only at this boundary.
        int[] max=r.maxLifePoints.clone(), acc=r.accuracy.clone(), aff=r.affinity.clone();
        for(int i=0;i<4;i++) { if(s.maxHit(i)>=0)max[i]=s.maxHit(i); if(s.accuracy(i)>=0)acc[i]=s.accuracy(i); if(s.affinity(i)>=0)aff[i]=s.affinity(i); }
        int armour=s.armour()>=0?s.armour():r.armour, level=s.level()>0?s.level():r.level;
        int cls=style+1;
        int weakStyle=Native950MeleeFormulas.beats(cls)-1, strongStyle=Native950MeleeFormulas.beatenBy(cls)-1;
        int[] roles;
        if (style == 3) {
            int[] neutral = {aff[1], aff[2], aff[3]}; Arrays.sort(neutral);
            roles = new int[]{aff[0], neutral[2], neutral[1], neutral[0]};
        } else roles = new int[]{aff[0],aff[weakStyle+1],aff[style+1],aff[strongStyle+1]};
        int maximum=Math.max(0,max[style]);
        Native950NpcCombatProfile p=new Native950NpcCombatProfile(r.npcId,r.size,level,Math.max(1,(int)Math.round(lp/10.0D)),s.attackLevel()>0?s.attackLevel():r.attackLevel,s.defenceLevel()>0?s.defenceLevel():r.defenceLevel,
                maximum/10,Math.max(1,r.speedTicks),r.deathTicks,r.respawnTicks,r.attackAnim,r.blockAnim,r.deathAnim,0,0,r.form,
                false,false,false,r.deathTicks,armour,Math.max(0,acc[style]),cls,r.weakness,roles,style,style==0?1:7,
                r.aggressive,true,style,0,maximum);
        ACCURACY.put(p,acc); return p;
    }
    static Row parse(Map<String,String> m) {
        int[] max=ints(m,"maxMelee","maxRanged","maxMagic","maxNecro"),acc=ints(m,"accMelee","accRanged","accMagic","accNecro"),aff=ints(m,"affWeakness","affMelee","affRanged","affMagic");
        int id=i(m,"npcId"),size=i(m,"size"),level=i(m,"level"),lp=i(m,"lifePoints"),speed=i(m,"speedTicks"),style=i(m,"primaryStyle");
        if(id<0||size<1||size>64||level<0||lp<=0||speed<0||style<0||style>3||i(m,"armour")<0||i(m,"attackLevel")<1||i(m,"defenceLevel")<1)
            throw new IllegalArgumentException("Invalid boss profile " + id);
        for(int n:max)if(n< -1||n>1000000)throw new IllegalArgumentException("Invalid boss maximum");
        for(int n:acc)if(n< -1)throw new IllegalArgumentException("Invalid boss accuracy");
        for(int n:aff)if(n<0||n>100)throw new IllegalArgumentException("Invalid boss affinity");
        boolean passive=speed==0&&!b(m,"aggressive")&&acc[0]==0&&acc[1]==0&&acc[2]==0&&acc[3]==0;
        if(!passive&&(speed==0||acc[style]<=0)||max[style]<0)throw new IllegalArgumentException("Boss primary attack needs accuracy and maximum");
        if(i(m,"deathTicks")<0||i(m,"respawnTicks")< -1)throw new IllegalArgumentException("Invalid boss timing");
        String icon=v(m,"headIcon"); int[] icons={-1,-1,-1};
        if(!"-".equals(icon)) { String[] parts=icon.split(":",-1); if(parts.length!=3)throw new IllegalArgumentException("headIcon needs archive:file:prayer"); for(int n=0;n<3;n++)icons[n]=Integer.parseInt(parts[n]); if(icons[0]<0||icons[1]<0||icons[2]<0||icons[2]>3)throw new IllegalArgumentException("Invalid headIcon"); }
        long rev=Long.parseLong(v(m,"revid")); if(rev<=0)throw new IllegalArgumentException("Profile needs source revision");
        return new Row(id,size,level,lp,speed,i(m,"attackLevel"),i(m,"defenceLevel"),i(m,"armour"),style,max,acc,aff,i(m,"weakness"),i(m,"maxSpecial"),i(m,"poisonStart"),b(m,"aggressive"),b(m,"immuneStun"),b(m,"immunePoison"),b(m,"immuneDeflect"),b(m,"immuneDrain"),b(m,"immuneReflect"),icons[0],icons[1],icons[2],i(m,"attackAnim"),i(m,"blockAnim"),i(m,"deathAnim"),i(m,"deathTicks"),i(m,"respawnTicks"),v(m,"form"),v(m,"wikiPage"),v(m,"versionAnchor"),v(m,"bucketDate"),v(m,"cacheDisagreement"),rev);
    }
    private static String v(Map<String,String> m,String k){return Native950BossDataTable.required(m,k);}
    private static int i(Map<String,String> m,String k){return Native950BossDataTable.integer(m,k);}
    private static boolean b(Map<String,String> m,String k){return Native950BossDataTable.bool(m,k);}
    private static int[] ints(Map<String,String> m,String... names){int[] a=new int[names.length];for(int j=0;j<a.length;j++)a[j]=i(m,names[j]);return a;}

    /** A derivation of a boss profile (Telos enrage LP, Vorago armour drop, stone clones). Fluent value object. */
    static final class Scale {
        private int lifePoints = -1, armour = -1, level = -1, primaryStyle = -1, attackLevel = -1, defenceLevel = -1;
        private final int[] maxHit = {-1, -1, -1, -1}, accuracy = {-1, -1, -1, -1}, affinity = {-1, -1, -1, -1};

        Scale lifePoints(int lp) { if (lp <= 0) throw new IllegalArgumentException("lifePoints must be positive"); this.lifePoints = lp; return this; }
        Scale maxHit(int style, int lp) { checkStyle(style); if (lp < 0) throw new IllegalArgumentException("maxHit must be >= 0"); maxHit[style] = lp; return this; }
        Scale accuracy(int style, int a) { checkStyle(style); if (a <= 0) throw new IllegalArgumentException("accuracy must be positive"); accuracy[style] = a; return this; }
        Scale armour(int a) { if (a < 0) throw new IllegalArgumentException("armour must be >= 0"); this.armour = a; return this; }
        /** slot: 0 weakness, 1 melee, 2 ranged, 3 magic. */
        Scale affinity(int slot, int a) { checkStyle(slot); if (a < 0) throw new IllegalArgumentException("affinity must be >= 0"); affinity[slot] = a; return this; }
        Scale level(int level) { if (level < 1) throw new IllegalArgumentException("level must be >= 1"); this.level = level; return this; }
        Scale primaryStyle(int style) { if (style < 0 || style > 3) throw new IllegalArgumentException("primary style must be 0..3"); this.primaryStyle = style; return this; }

        Scale attackLevel(int value) { if(value<1)throw new IllegalArgumentException("attack level"); attackLevel=value; return this; }
        Scale defenceLevel(int value) { if(value<1)throw new IllegalArgumentException("defence level"); defenceLevel=value; return this; }
        int attackLevel() { return attackLevel; }
        int defenceLevel() { return defenceLevel; }
        int lifePoints() { return lifePoints; }
        int maxHit(int style) { return maxHit[style]; }
        int accuracy(int style) { return accuracy[style]; }
        int armour() { return armour; }
        int affinity(int slot) { return affinity[slot]; }
        int level() { return level; }
        int primaryStyle() { return primaryStyle; }
        private static void checkStyle(int style) { if (style < 0 || style > 3) throw new IllegalArgumentException("style/slot must be 0..3: " + style); }
    }

    /** One profiles.tsv row (FOUNDATION 2.6 columns). Arrays are copied. */
    static final class Row {
        final int npcId, size, level, lifePoints, speedTicks, attackLevel, defenceLevel, armour, primaryStyle;
        /** melee, ranged, magic, necromancy; -1 none. */
        final int[] maxLifePoints, accuracy;
        /** weakness, melee, ranged, magic. */
        final int[] affinity;
        final int weakness;
        final int specialMaxLifePoints, poisonStart;
        final boolean aggressive;
        /** immuneBind = immuneStun (wiki "Bind"). */
        final boolean immuneStun, immuneBind, immunePoison, immuneDeflect, immuneDrain, immuneReflect;
        /** headIconPrayer = the style the icon protects, -1 none. */
        final int headIconArchive, headIconFile, headIconPrayer;
        /** respawnTicks -1 = MODULE-owned. */
        final int attackAnim, blockAnim, deathAnim, deathTicks, respawnTicks;
        final String form, wikiPage, versionAnchor, bucketRowDate, cacheDisagreement;
        final long revid;

        Row(int npcId, int size, int level, int lifePoints, int speedTicks, int attackLevel, int defenceLevel, int armour, int primaryStyle,
            int[] maxLifePoints, int[] accuracy, int[] affinity, int weakness, int specialMaxLifePoints, int poisonStart, boolean aggressive,
            boolean immuneStun, boolean immunePoison, boolean immuneDeflect, boolean immuneDrain, boolean immuneReflect,
            int headIconArchive, int headIconFile, int headIconPrayer, int attackAnim, int blockAnim, int deathAnim, int deathTicks,
            int respawnTicks, String form, String wikiPage, String versionAnchor, String bucketRowDate, String cacheDisagreement, long revid) {
            if (maxLifePoints == null || maxLifePoints.length != 4 || accuracy == null || accuracy.length != 4 || affinity == null || affinity.length != 4)
                throw new IllegalArgumentException("maxLifePoints, accuracy and affinity need four entries each");
            this.npcId = npcId; this.size = size; this.level = level; this.lifePoints = lifePoints; this.speedTicks = speedTicks;
            this.attackLevel = attackLevel; this.defenceLevel = defenceLevel; this.armour = armour; this.primaryStyle = primaryStyle;
            this.maxLifePoints = maxLifePoints.clone(); this.accuracy = accuracy.clone(); this.affinity = affinity.clone(); this.weakness = weakness;
            this.specialMaxLifePoints = specialMaxLifePoints; this.poisonStart = poisonStart; this.aggressive = aggressive;
            this.immuneStun = immuneStun; this.immuneBind = immuneStun; this.immunePoison = immunePoison; this.immuneDeflect = immuneDeflect;
            this.immuneDrain = immuneDrain; this.immuneReflect = immuneReflect;
            this.headIconArchive = headIconArchive; this.headIconFile = headIconFile; this.headIconPrayer = headIconPrayer;
            this.attackAnim = attackAnim; this.blockAnim = blockAnim; this.deathAnim = deathAnim; this.deathTicks = deathTicks; this.respawnTicks = respawnTicks;
            this.form = form; this.wikiPage = wikiPage; this.versionAnchor = versionAnchor; this.bucketRowDate = bucketRowDate;
            this.cacheDisagreement = cacheDisagreement; this.revid = revid;
        }
    }
}

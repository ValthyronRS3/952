package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Store;
import com.rs.game.Entity;
import com.rs.game.Hit;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bounded ordinary melee display in native life points; see melee-rendering-950.md. */
public final class Native950Hits {
    public static final int LIFE_POINTS_PER_ENGINE_HP=10;
    private static final int[] ZERO_SPRITES={23354,23355,23356,23357,23358,23359};
    private static final String[] ZERO_SPRITE_HASHES={
        "d01f7b914dc73f7a3c8f8232772703d4c35f4ba84c0d4ffc48f2f818d849e713",
        "48473739f04cacbf0ed3f5b1edfee11faf93b1aadd732bea3d019f6e27e14327",
        "234cfbafbb1ddd25a8abc633983367f03bafa18c985a1a03518f11df397b55ab",
        "8b30ecbe157012c0de26e6668f13a91901839598310dcd61b2cf9d5108509bab",
        "3918f4cbae927ccb9c21e26d7198aed4e0598ecbd081385ff212bc1c63748bea",
        "616a746bbdabcb22ea96b17db4e92817a0f090275fab31200051e7102bbc050a"};
    private static final int[] DURATION_SPRITES={31328,31329,31330};
    private static final String[] DURATION_SPRITE_HASHES={
        "ffd41affe88dbdb75ff9f73ba3622dfeea58ab78db12b3a87db6e6a61c911dd3",
        "c04766ffb997a7f86d096f7b8a35387fe09998da149432c385065733a2b57157",
        "6f309f94d1c30f243dcf7d904cb3864f1f77eb8dd6fbf7ae78af82cbfd34e283"};
    private static Store verifiedStore;
    private Native950Hits() { }
    public static synchronized boolean verifyCache() {
        if(Cache.STORE==null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 melee hitmarks require the paired flat cache");
        if(verifiedStore==Cache.STORE)return true;
        boolean valid=true;
        java.util.Properties pins=new java.util.Properties();
        try(java.io.InputStream in=Native950Hits.class.getResourceAsStream("/native950/combat-hitmarks-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing native hitmark bindings");pins.load(in);
        } catch(java.io.IOException broken){throw new IllegalStateException(broken);}
        if(pins.size()!=144)throw new IllegalStateException("Incomplete native hitmark bindings");
        for(String key:pins.stringPropertyNames()) {
            int id=Integer.parseInt(key);
            valid &= NativeCacheVerification.requireBinding("950 native hitmark","2/46/"+id,
                    pins.getProperty(key),hash(Cache.STORE.getIndexes()[2].getFile(46,id)));
        }
        for(int i=0;i<ZERO_SPRITES.length;i++)
            valid &= NativeCacheVerification.requireBinding("950 numeric zero sprite","8/"+ZERO_SPRITES[i]+"/0",
                    ZERO_SPRITE_HASHES[i],hash(Cache.STORE.getIndexes()[8].getFile(ZERO_SPRITES[i],0)));
        for(int i=0;i<DURATION_SPRITES.length;i++)
            valid &= NativeCacheVerification.requireBinding("950 conjure duration sprite","8/"+DURATION_SPRITES[i]+"/0",
                    DURATION_SPRITE_HASHES[i],hash(Cache.STORE.getIndexes()[8].getFile(DURATION_SPRITES[i],0)));
        if(valid)verifiedStore=Cache.STORE;
        return valid;
    }
    private static String hash(byte[] data) {
        if(data==null)return "missing";
        try {
            StringBuilder out=new StringBuilder();
            for(byte b:MessageDigest.getInstance("SHA-256").digest(data))out.append(String.format("%02x",b&255));
            return out.toString();
        } catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
    }
    public static Snapshot fromRunningCache(Entity victim) {
        List<Hit> hits=victim==null?null:victim.getNextHits();
        if(hits==null || hits.isEmpty())return from(victim);
        if(Cache.STORE!=null && verifyCache())return from(victim);
        return new Snapshot(Collections.<Entry>emptyList(),hits.size());
    }
    /** Pure immutable snapshot; live callers must use fromRunningCache. */
    public static Snapshot from(Entity victim) {
        List<Entry> entries=new ArrayList<>();int refused=0;
        List<Hit> hits=victim==null?null:victim.getNextHits();
        if(hits!=null)for(Hit hit:hits) {
            if(hit==null){refused++;continue;}
            Native950BossHitDisplay.Kind kind=Native950BossHitDisplay.kind(hit);
            long damage=(long)hit.getDamage()*(kind==Native950BossHitDisplay.Kind.CONJURE_DURATION||kind==Native950BossHitDisplay.Kind.MINING_ROCKERTUNITY||kind==Native950BossHitDisplay.Kind.MINING_CRITICAL?1:LIFE_POINTS_PER_ENGINE_HP); // SKILLS15 mining: skilling hitmarks carry raw values
            // Delays in arbitrary legacy content have not been assigned a native clock unit.
            // The basic loop applies damage and queues its display on the same world tick.
            if(entries.size()==255 || damage<0 || damage>32767 || hit.getDelay()!=0
                    || hit.isSpecialHit() || hit.getSoaking()!=null
                    || (kind==null && hit.getLook()!=Hit.HitLook.MELEE_DAMAGE && hit.getLook()!=Hit.HitLook.RANGE_DAMAGE && hit.getLook()!=Hit.HitLook.MAGIC_DAMAGE && hit.getLook()!=Hit.HitLook.REFLECTED_DAMAGE
                        && !(hit.getLook()==Hit.HitLook.MISSED && damage==0))) {
                refused++;continue;
            }
            entries.add(new Entry(playerIndex(hit.getSource()),playerIndex(victim),(int)damage,kind,hit.getLook(),hit.isCriticalHit()));
        }
        return new Snapshot(entries,refused);
    }
    private static int playerIndex(Entity entity) {
        return entity instanceof Player && entity.getIndex()>0 ? entity.getIndex() : -1;
    }
    private static final class Entry {
        final int source,victim,damage;final Native950BossHitDisplay.Kind kind;final boolean critical;
        Entry(int source,int victim,int damage,Native950BossHitDisplay.Kind kind,Hit.HitLook look,boolean critical){
            this.source=source;this.victim=victim;this.damage=damage;this.critical=critical;
            this.kind=kind!=null?kind:critical?(look==Hit.HitLook.RANGE_DAMAGE?Native950BossHitDisplay.Kind.RANGED:
                    look==Hit.HitLook.MAGIC_DAMAGE?Native950BossHitDisplay.Kind.MAGIC:Native950BossHitDisplay.Kind.MELEE):null;
        }
        int type(int viewer) {
            boolean own=viewer>0 && (viewer==source || viewer==victim);
            if(kind==Native950BossHitDisplay.Kind.DODGED)return own?141:158;
            if(kind==Native950BossHitDisplay.Kind.IMMUNE)return 324; // BOSSAUTH citadel: hitmark 324 = "Immune" text, no symbol (wiki Hitsplat), FR/DE/PT 325-327
            if(kind==Native950BossHitDisplay.Kind.CONJURE_DURATION)return 496;
            if(kind==Native950BossHitDisplay.Kind.MINING_CRITICAL||kind==Native950BossHitDisplay.Kind.MINING_ROCKERTUNITY)return Native950MiningHitsplats.type(kind); // SKILLS15 mining
            if(damage==0||kind==Native950BossHitDisplay.Kind.BLOCKED)return own?458:464;
            // Unmarked legacy shapes keep their previous direct display. Native producers mark
            // hits explicitly; wrappers preserve the client's style/numeric preferences.
            if(kind==null)return own?0:14;
            switch(kind) {
                case MELEE:return critical?(own?134:151):(own?133:150);
                case RANGED:return critical?(own?137:154):(own?136:153);
                case MAGIC:return critical?(own?140:157):(own?139:156);
                case NECROMANCY:return critical?478:477;
                case CONJURE:return 480;
                case POISON:return own?142:159;
                case HEAL:return own?143:160;
                case CRITICAL:return own?134:151;
                default:return own?144:161;
            }
        }
    }
    public static final class Snapshot {
        private final List<Entry> entries;
        private final int refused;
        private Snapshot(List<Entry> entries,int refused){this.entries=Collections.unmodifiableList(new ArrayList<>(entries));this.refused=refused;}
        public int refusals(){return refused;}
        public int size(){return entries.size();}
        public List<Native950PlayerMasks.Hit> playerHits(int viewerIndex) {
            List<Native950PlayerMasks.Hit> result=new ArrayList<>(entries.size());
            for(Entry e:entries)result.add(Native950PlayerMasks.Hit.of(e.type(viewerIndex),e.damage,0));
            return Collections.unmodifiableList(result);
        }
        public List<Native950NpcMasks.Hit> npcHits(int viewerIndex) {
            List<Native950NpcMasks.Hit> result=new ArrayList<>(entries.size());
            for(Entry e:entries)result.add(Native950NpcMasks.Hit.of(e.type(viewerIndex),e.damage,0));
            return Collections.unmodifiableList(result);
        }
    }
}

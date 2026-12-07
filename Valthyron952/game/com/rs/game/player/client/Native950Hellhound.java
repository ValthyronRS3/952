package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Entity;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Current Wiki Hellhound37157915 / Soul Food36965344, with independently pinned950 identities. */
final class Native950Hellhound {
    static final int POUCH=49411, SCROLL=49413, NPC_ID=26875;
    private static final Properties PINS=load();
    private Native950Hellhound(){}

    static Native950Familiars.Profile profile(){
        for(String key:PINS.stringPropertyNames()){
            String[] at=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(at[0])].getFile(Integer.parseInt(at[1]),Integer.parseInt(at[2]));
            if(raw==null||!sha(raw).equals(PINS.getProperty(key)))throw new IllegalStateException("Changed950 Hellhound asset "+key);
        }
        ItemDefinitions pouch=Native950CacheItems.definition(POUCH),scroll=Native950CacheItems.definition(SCROLL);
        NPCDefinitions npc=NPCDefinitions.decodeStrict947(NPC_ID,Cache.STORE.getIndexes()[18].getFile(NPC_ID>>7,NPC_ID&127),null);
        if(pouch.getCSOpcode(74,-1)!=NPC_ID||pouch.getCSOpcode(394,-1)!=45||pouch.getCSOpcode(396,-1)!=1000
                ||!"Summon".equals(pouch.inventoryOptions[0])||pouch.certTemplateId!=-1||pouch.lendTemplateId!=-1
                ||!"Hellhound".equals(npc.name)||npc.hasOption("Attack")||npc.transformTo!=null||npc.size<1||npc.size>4
                ||!Integer.valueOf(POUCH).equals(npc.clientScriptData.get(75))||scroll.getCSOpcode(2655,-1)!=POUCH
                ||scroll.getCSOpcode(2653,-1)!=20||scroll.getCSOpcode(396,-1)!=20||scroll.getCSOpcode(2697,-1)!=10)
            throw new IllegalStateException("Invalid950 Hellhound binding");
        // The Ancient pouch's summoning XP is independent of its one-XP scroll conversion.
        return new Native950Familiars.Profile(POUCH,NPC_ID,npc.size,45,10,6400,"Hellhound",4.9,0,npc.menuOptions.clone());
    }

    /** Final 20% transfer, before the player's remaining-HP cap. A dying familiar still absorbs the full share. */
    static int absorb(Player player,Entity source,int requested,Native950MeleeCombat.Rolls rolls){
        if(requested<=0||player==null||!player.isNative950()||source instanceof Player&&source!=player)return Math.max(0,requested);
        Native950Familiars.Profile active=Native950Familiars.active(player);
        NPC familiar=Native950Familiars.activeNpc(player);
        if(active==null||active.pouchId!=POUCH||familiar==null||Native950Familiars.owner(familiar)!=player
                ||!World.containsNPC(familiar)||familiar.hasFinished()||familiar.isDead()
                ||familiar.getPlane()!=player.getPlane()||Math.max(Math.abs(familiar.getX()-player.getX()),Math.abs(familiar.getY()-player.getY()))>16)return requested;
        int transferred=Native950CombatUnits.engine(requested*2.0,rolls.round());
        int actual=Math.min(familiar.getHitpoints(),transferred);
        if(actual>0){
            familiar.setHitpoints(familiar.getHitpoints()-actual);
            Hit hit=new Hit(source,actual,Hit.HitLook.REGULAR_DAMAGE,0);familiar.getNextHits().add(hit);
            Native950BossHitDisplay.mark(hit,Native950BossHitDisplay.Kind.TYPELESS);familiar.addHitBars();
        }
        return Math.max(0,requested-transferred);
    }

    static final class SoulFood implements Native950FamiliarSpecials.Move {
        public String refusal(Player p){NPC n=Native950Familiars.activeNpc(p);return n==null||n.getHitpoints()>=n.getMaxHitpoints()?"Your familiar is already at full life points.":null;}
        public String apply(Player p){
            NPC n=Native950Familiars.activeNpc(p);int healed=Math.min(n.getMaxHitpoints()-n.getHitpoints(),n.getMaxHitpoints()/10);
            n.setHitpoints(n.getHitpoints()+healed);Hit hit=new Hit(p,healed,Hit.HitLook.HEALED_DAMAGE,0);n.getNextHits().add(hit);
            Native950BossHitDisplay.mark(hit,Native950BossHitDisplay.Kind.HEAL);n.addHitBars();
            return "Soul Food restores your hellhound's life points.";
        }
    }
    private static Properties load(){Properties p=new Properties();try(InputStream in=Native950Hellhound.class.getResourceAsStream("/native950/hellhound-950.properties")){p.load(in);return p;}catch(Exception e){throw new ExceptionInInitializerError(e);}}
    private static String sha(byte[] raw){try{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))s.append(String.format("%02x",b&255));return s.toString();}catch(Exception e){throw new IllegalStateException(e);}}
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Entity;
import com.rs.game.Graphics;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/** A paired-cache combat effect is approved for one queued instance on one entity.
 * Graphics has value equality, so a WeakHashMap would accidentally approve equal legacy objects.
 * Weak identity marks also expire as soon as the owner no longer holds the queued mask. */
public final class Native950CombatGraphics {
    static final String HEX_PINS="/native950/hex-presentation-950.properties";
    static final String CONJURE_PINS="/native950/conjure-effects-950.properties";
    private static final String MELEE_SPECIAL_PINS="/native950/melee-special-presentation-950.properties";
    private static final String SHARDS_PINS="/native950/storm-shards-presentation-950.properties";
    private static final String ONSLAUGHT_PINS="/native950/onslaught-presentation-950.properties";
    private static final String ABILITY_PINS="/native950/ability-presentation-950.properties";
    private static final List<Mark> MARKS=new ArrayList<>();
    private static final Set<Integer> PINNED=new HashSet<>();
    private static Object verifiedStore;
    private Native950CombatGraphics() { }

    private static final class Mark {
        final WeakReference<Entity> owner;
        final WeakReference<Graphics> graphic;
        Mark(Entity owner,Graphics graphic){this.owner=new WeakReference<>(owner);this.graphic=new WeakReference<>(graphic);}
    }

    /** Only the combat presentation adapters create an admitted object. A numeric ID alone
     * never expands either serializer's legacy graphic allow-list. */
    static synchronized boolean queue(Entity owner,int id,int delay,int height){
        if(owner==null||id<=0||id>=65535||delay<0||delay>=32768||height<0||height>=32768)return false;
        verify();prune();
        if(!PINNED.contains(id))return false;
        Graphics graphic=new Graphics(id,delay,height);
        owner.setNextGraphics(graphic);
        // Entity deduplicates by value. Do not promote an unrelated equal object it already held.
        if(!held(owner,graphic))return false;
        MARKS.add(new Mark(owner,graphic));
        return true;
    }

    /** Read-only admission by the player/NPC serializers, including the actual owning entity. */
    public static synchronized boolean allows(Entity owner,Graphics graphic){
        if(owner==null||graphic==null||verifiedStore!=Cache.STORE||Cache.STORE==null)return false;
        prune();
        for(Mark mark:MARKS)if(mark.owner.get()==owner&&mark.graphic.get()==graphic)return true;
        return false;
    }

    /** Explicit mask-reset hook: a later requeue of the same old object is still a new request. */
    public static synchronized void clear(Entity owner){
        for(Iterator<Mark> i=MARKS.iterator();i.hasNext();)if(i.next().owner.get()==owner)i.remove();
    }

    private static boolean held(Entity owner,Graphics graphic){
        return owner.getNextGraphics1()==graphic||owner.getNextGraphics2()==graphic
                ||owner.getNextGraphics3()==graphic||owner.getNextGraphics4()==graphic;
    }
    private static void prune(){
        for(Iterator<Mark> i=MARKS.iterator();i.hasNext();){
            Mark mark=i.next();Entity owner=mark.owner.get();Graphics graphic=mark.graphic.get();
            if(owner==null||graphic==null||!held(owner,graphic))i.remove();
        }
    }

    static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Combat graphics require the paired950 cache");
        if(verifiedStore==Cache.STORE)return;
        Native950AbilityPresentation.verify();Native950QuestPinFile.verify(HEX_PINS);Native950QuestPinFile.verify(CONJURE_PINS);
        Native950QuestPinFile.verify(MELEE_SPECIAL_PINS);Native950QuestPinFile.verify(SHARDS_PINS);Native950MagicBasicPresentation.verify();
        Set<Integer> ids=new HashSet<>();
        for(String resource:new String[]{ABILITY_PINS,HEX_PINS,CONJURE_PINS,MELEE_SPECIAL_PINS,SHARDS_PINS,ONSLAUGHT_PINS,Native950MagicBasicPresentation.PINS}){
            try(InputStream in=Native950CombatGraphics.class.getResourceAsStream(resource)){
                if(in==null)throw new IllegalStateException("Missing combat graphics pins "+resource);
                Properties pins=new Properties();pins.load(in);
                for(String key:pins.stringPropertyNames())if(key.startsWith("21.")){
                    String[] fields=key.split("\\.");ids.add((Integer.parseInt(fields[1])<<8)|Integer.parseInt(fields[2]));
                }
            }catch(java.io.IOException e){throw new IllegalStateException("Unreadable combat graphics pins "+resource,e);}
        }
        PINNED.clear();PINNED.addAll(ids);MARKS.clear();verifiedStore=Cache.STORE;
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;

/** Current Rend / gloves of passage passive; numeric effects only, no guessed visual IDs. */
public final class Native950MeleeAbilityModifiers {
    private static final Object NEXT=new Object(), WOUNDS=new Object(), WEAR=new Object();
    private static Object verified;
    private Native950MeleeAbilityModifiers(){}
    static final class Pending {
        final Object target;final long until;final double multiplier;
        boolean consumed;
        Pending(Object target,long until){this(target,until,1.10);}
        Pending(Object target,long until,double multiplier){this.target=target;this.until=until;this.multiplier=multiplier;}
        double take(Object target,int style,long now){
            if(consumed||now>=until||this.target!=target||style!=Native950CombatStyles.MELEE)return 1;
            consumed=true;return multiplier;
        }
    }
    private static final class Wounds {
        final Player caster;final long until;final double multiplier;
        Wounds(Player caster,long until,double multiplier){this.caster=caster;this.until=until;this.multiplier=multiplier;}
    }
    static boolean glove(int id){return id==40320||id==40322||id==52028||id==52030;}
    /** Observe every world tick, including out of combat. New/used degradation preserves the family. */
    public static void tick(Player p){
        if(p==null)return;int id=p.getEquipment().getGlovesId();
        if(id!=52028&&id!=52030)p.getTemporaryAttributtes().remove(WEAR);
        else if(!p.getTemporaryAttributtes().containsKey(WEAR))p.getTemporaryAttributtes().put(WEAR,Native950Abilities.clock(p));
    }
    private static boolean agony(Player p){
        tick(p);Object since=p.getTemporaryAttributtes().get(WEAR);
        return since instanceof Long&&Native950Abilities.clock(p)-(Long)since>=15&&Native950AbilityUnlocks.has(p,"enchantment_of_agony");
    }
    /** Call after actual damage. A blocked/immune/zero-damage Rend must not activate the passive. */
    public static void onHit(Player p,NPC target,Ability ability,int actual){
        if(p==null||target==null||ability==null||actual<=0||ability.book!=Native950AbilityBook.MELEE||ability.row!=16)return;
        com.rs.game.item.Item worn=p.getEquipment().getItems().get(Equipment.SLOT_HANDS);
        if(worn==null||!glove(worn.getId()))return;
        verify();long now=Native950Abilities.clock(p);boolean enhanced=agony(p);
        p.getTemporaryAttributtes().put(NEXT,new Pending(target,now+10,enhanced?1.16:1.10));
        target.getTemporaryAttributtes().put(WOUNDS,new Wounds(p,now+17,enhanced?1.25:1.20));
    }
    /** Snapshot once for the next melee ability/basic attack against the marked target. */
    public static double takeNextAttackMultiplier(Player p,NPC target,int style){
        if(p==null||target==null)return 1;Object raw=p.getTemporaryAttributtes().get(NEXT);
        if(!(raw instanceof Pending))return 1;Pending pending=(Pending)raw;
        double multiplier=pending.take(target,style,Native950Abilities.clock(p));
        if(pending.consumed||Native950Abilities.clock(p)>=pending.until)p.getTemporaryAttributtes().remove(NEXT);
        return multiplier;
    }
    /** Evaluate on each landed bleed tick, including other attackers' bleeds; do not snapshot it. */
    public static double bleedMultiplier(NPC target){
        if(target==null)return 1;Object raw=target.getTemporaryAttributtes().get(WOUNDS);
        if(!(raw instanceof Wounds))return 1;Wounds wounds=(Wounds)raw;
        if(wounds.caster.hasFinished()||Native950Abilities.clock(wounds.caster)>=wounds.until){target.getTemporaryAttributtes().remove(WOUNDS);return 1;}
        return wounds.multiplier;
    }
    public static void reset(Player p){if(p!=null){p.getTemporaryAttributtes().remove(NEXT);p.getTemporaryAttributtes().remove(WEAR);}}
    /** These exact usable item identities are from the current Wiki and rechecked against this cache. */
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/melee-ability-pass-950.properties");
        for(int id:new int[]{40320,40322,52028,52030}){
            ItemDefinitions item=Native950CacheItems.definition(id);
            String name=id<50000?"Gloves of passage":"Enhanced gloves of passage";
            if(!name.equalsIgnoreCase(item.getName())||item.equipSlot!=Equipment.SLOT_HANDS||item.isNoted())
                throw new IllegalStateException("Changed melee ability glove binding "+id);
        }
        verified=Cache.STORE;
    }
}

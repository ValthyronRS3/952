package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** NECROFEATURES: the blood necklace passive shared by every blood necklace (cache param 6186 = 38780): the Occultist's
 * (Necromancy), arcane, farsight and brawler's blood necklaces.
 * https://runescape.wiki/w/Occultist%27s_blood_necklace and /w/Arcane_blood_necklace (identical text):
 * "When damaged and on damaging attacks: 33.3% chance to deal 200-500 damage to your target and heal you by the same
 * amount. 12 second cooldown." It "does not work against most boss monsters, specifically ones that are immune to reflect
 * damage", except the listed ones. Empty necklaces keep their stats "but without the healing effect".
 * Interpretations: "the same amount" is the damage actually dealt; the proc is reflected (typeless) damage with no combat XP,
 * like deflect curses; "when damaged" needs a real attack that took life points, "damaging attacks" a landed direct hit;
 * the 12 seconds (20 ticks) start when it procs. Charge use is not modelled (no native degradation owner for this family). */
final class Native950BloodNecklace {
    static final int PASSIVE=38780,COOLDOWN=20,MIN_LP=200,MAX_LP=500;
    static final double CHANCE=1/3.0;
    /** The wiki's boss exceptions, by cache name (Dagannoth Kings, Twin Furies by their members). */
    static final Set<String> BOSS_EXCEPTIONS=new HashSet<String>(Arrays.asList("Dagannoth Rex","Dagannoth Prime","Dagannoth Supreme",
        "Corporeal Beast","Kalphite Queen","Kalphite King","Beastmaster Durzag","Yakamaru","Commander Zilyana","K'ril Tsutsaroth",
        "General Graardor","Kree'arra","Helwyr","Gregorovic","Vindicta","Gorvek","Nymora","Avaryss"));
    private static final Object KEY=new Object();
    private Native950BloodNecklace(){}

    static boolean active(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        Item amulet=p.getEquipment().getItem(Equipment.SLOT_AMULET);if(amulet==null||amulet.getAmount()!=1)return false;
        ItemDefinitions d=Native950CacheItems.definition(amulet.getId());
        if(d==null||d.isNoted()||d.certTemplateId!=-1||d.equipSlot!=Equipment.SLOT_AMULET||d.getCSOpcode(6186,0)!=PASSIVE)return false;
        if(d.getCSOpcode(3793,0)==1)return false; // the (empty) records
        return amulet.getChargesData()==null||amulet.getChargesData().getChargesLeft()>0;
    }
    static boolean exempt(NPC n){
        if(Native950BossCombat.fight(n)==null)return false;
        NPCDefinitions d=NPCDefinitions.getNPCDefinitions(n.getId());return d==null||!BOSS_EXCEPTIONS.contains(d.getName());
    }
    static boolean ready(Player p){Object v=p.getTemporaryAttributtes().get(KEY);return !(v instanceof Long)||Native950Abilities.clock(p)>=(Long)v;}
    static int lifePoints(double roll){return Math.min(MAX_LP,MIN_LP+(int)Math.floor(Math.max(0,roll)*(MAX_LP-MIN_LP+1)));}

    /** A landed direct hit by the wearer. */
    static void onHit(Player p,NPC target,int actual,boolean dot,Native950MeleeCombat c){if(actual>0&&!dot)proc(p,target,c);}
    /** The wearer took life points from a real attack by this creature. */
    static void damaged(Player p,NPC attacker,int actual,Native950MeleeCombat c){if(actual>0&&p!=null&&!p.isDead())proc(p,attacker,c);}

    private static void proc(Player p,NPC n,Native950MeleeCombat c){
        if(c==null||n==null||n.isDead()||n.hasFinished()||!World.containsNPC(n)||!ready(p)||!active(p)||exempt(n))return;
        Native950MeleeCombat.Fighter f=c.fighters.get(n);if(f==null||!c.access.player(p)||!c.access.npc(n)||!p.getControlerManager().canHit(n))return;
        if(f.fight==null&&!c.ordinaryAdmission(f,p))return;
        if(!(c.rolls.unit()<CHANCE))return;
        p.getTemporaryAttributtes().put(KEY,Native950Abilities.clock(p)+COOLDOWN);
        int requested=Native950CombatUnits.engine(lifePoints(c.rolls.unit()),c.rolls.round());
        int dealt=f.fight!=null?Native950BossCombat.bloodNecklaceHit(c,f,p,requested):c.damage(p,n,requested,Hit.HitLook.REFLECTED_DAMAGE);
        if(dealt>0)Native950DefensiveAbilities.heal(p,dealt);
        if(f.fight==null&&n.isDead())c.npcDied(f,c.targets.get(p)==f?p:null);
    }
    static void reset(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.client.Native950AbilityBook.Effect;

/** Three weapon specials admitted through the shared ability pipeline. Internal row IDs are
 * deliberately absent from the Powers enum: the native adrenaline-meter button supplies input.
 * Their known structs are cooldown statuses, not evidence for a player cast animation. */
public final class Native950NecromancyWeaponSpecials {
    private static final Object KEY=new Object();
    public static final Ability DEATH_GRASP=special(201,48348,"Death Grasp",50,250,405,495);
    public static final Ability DEATH_ESSENCE=special(202,48349,"Death Essence",100,300,360,440);
    public static final Ability SOUL_CRUSH=special(203,52063,"Soul Crush",100,250,135,165);
    private Native950NecromancyWeaponSpecials(){}
    private static Ability special(int row,int struct,String name,int cooldown,int cost,int min,int max){return new Ability(29,row,struct,name,2,1,cooldown,cost,0,0,false,false,false,min,max,Effect.EXTERNAL,0,0,0,0,0,0,0,0,0);}
    public static boolean owns(Ability a){return a==DEATH_GRASP||a==DEATH_ESSENCE||a==SOUL_CRUSH;}
    public static Ability abilityForRow(int row){return row==201?DEATH_GRASP:row==202?DEATH_ESSENCE:row==203?SOUL_CRUSH:null;}
    public static Ability selected(Player p){
        if(p==null||Cache.STORE==null||!Cache.isFlatReadOnly())return null;
        int weapon=p.getEquipment().getWeaponId();if(weapon<0)return null;ItemDefinitions held=Native950CacheItems.definition(weapon);
        if(held==null||held.isNoted()||held.equipSlot!=3||held.getCSOpcode(8898,0)!=1||held.getCSOpcode(8879,0)<=0)return null;
        ItemDefinitions special=held;int parent=held.getCSOpcode(4338,-1);if(parent>=0)special=Native950CacheItems.definition(parent);
        if(special==null)return null;String name=special.getStringOpcode(4333);
        for(Ability a:new Ability[]{DEATH_GRASP,DEATH_ESSENCE,SOUL_CRUSH})if(a.name.equals(name)&&special.getCSOpcode(4332,0)==a.cost)return a;
        return null;
    }
    static String refusal(Player p,Ability a){return owns(a)&&selected(p)!=a?"Equip the matching Necromancy weapon to use "+a.name+".":null;}
    static int[] window(Ability a,int stacks){int n=Math.max(0,Math.min(a==DEATH_GRASP?12:5,stacks));return a==DEATH_GRASP?new int[]{405+40*n,495+40*n}:a==SOUL_CRUSH?new int[]{135*(1+n),165*(1+n)}:new int[]{360,440};}
    private static final class State{int lastRow,lastStacks;}
    private static State state(Player p){Object v=p.getTemporaryAttributtes().get(KEY);if(v instanceof State)return (State)v;State s=new State();p.getTemporaryAttributtes().put(KEY,s);return s;}
    static int[] currentWindow(Player p,Ability a){return window(a,a==DEATH_GRASP?Native950NecromancyAbilityExpansion.necrosis(p):a==SOUL_CRUSH?Native950NecromancyAbilityExpansion.souls(p):0);}
    static int[] castWindow(Player p,Ability a){State s=state(p);return window(a,s.lastRow==a.row?s.lastStacks:0);}
    static void activated(Player p,Ability a){
        State s=state(p);s.lastRow=a.row;s.lastStacks=a==DEATH_GRASP?Native950NecromancyAbilityExpansion.takeNecrosis(p):a==SOUL_CRUSH?Native950NecromancyAbilityExpansion.takeSouls(p):0;
    }
    static void onTarget(Player p,NPC target,Ability a){if(a==DEATH_GRASP){Native950BossCombat.applyStatus(p,target,Native950BossFight.StatusKind.STUN,8);Native950BossCombat.applyStatus(p,target,Native950BossFight.StatusKind.BIND,8);}}
    /** No guessed6570 ability row: each special has a verified native cooldown-debuff route. */
    public static void started(Player p,Ability a,int ticks){if(owns(a))Native950BuffBar.until(p,a.struct,Native950Abilities.clock(p)+ticks);}
    static void tick(Player p){for(Ability a:new Ability[]{DEATH_GRASP,DEATH_ESSENCE,SOUL_CRUSH})Native950BuffBar.until(p,a.struct,Native950Abilities.clock(p)+Native950OffensiveAbilities.remaining(p,a));}
    static void reset(Player p){p.getTemporaryAttributtes().remove(KEY);for(Ability a:new Ability[]{DEATH_GRASP,DEATH_ESSENCE,SOUL_CRUSH})Native950BuffBar.clear(p,a.struct);}
}

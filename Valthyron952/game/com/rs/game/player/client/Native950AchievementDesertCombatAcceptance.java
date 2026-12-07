package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Uses the actual completed Desert Treasure save, then real encrypted spell selection/Attack and paid spell impacts. */
public final class Native950AchievementDesertCombatAcceptance {
    static int checks,inputs,relogs;static byte[] completed;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static int runes(Player p){int total=0;for(int id:Native950Magic.RUNE_IDS)total+=p.getInventory().getNumberOf(id);return total;}
    static boolean marked(Player p){return Native950BArchGlacorAcceptance.marked(p,540);}
    static int row(int struct){RS3ClientScriptMap e=RS3ClientScriptMap.getMap(6740);for(int i=0;i<e.getSize();i++)if(e.getIntValue(i)==struct)return i;throw new AssertionError("No spell row "+struct);}
    static int spell(String name){for(Native950Magic.Spell s:Native950MagicBooks.spells())if(name.equals(s.name))return s.struct;throw new AssertionError(name);}
    public static void main(String[] args){try{
        System.setProperty(com.rs.utils.Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();completed=Files.readAllBytes(Paths.get(args[1]));
        Native950World.getInstance().execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementDesertCombatAcceptance "+checks+" checks, "+inputs+" encrypted inputs, "+relogs+" relogs");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
    static void run()throws Exception{
        Native950AchievementDesertCombat.verify(); Native950World.getInstance().nativeCombat().rollsForTest(new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public boolean hits(double c){return true;}public int damage(int max){return 0;}public double unit(){return .1;}public double round(){return 1;}});
        for(int mode=0;mode<7;mode++)try(Native950QuestAcceptanceKit k=new Native950QuestAcceptanceKit(30,"troll113",new WorldTile(3325,2874,0))){
            Native950QDesertTreasureAcceptance.restore(k,completed);check(Native950QuestRegistry.status(k.p(),30)==2,"Genuine complete Desert Treasure required");Native950BArchGlacorAcceptance.removeMark(k.p(),540);k.clearBackpack();k.giveSkills(Skills.MAGIC,99,Skills.ATTACK,99,Skills.DEFENCE,99,Skills.HITPOINTS,99).equip(4675);for(int rune:Native950Magic.RUNE_IDS)k.give(rune,1000);Native950MagicBooks.setBook(k.p(),Native950MagicBooks.ANCIENT);Native950PowersUi.bootstrap(k.p());Native950ActionBar.selectMode(k.p(),Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(k.p(),41504,0);Native950GameSettings.set(k.p(),49438,0);
            int x=mode==1?3258:3327,y=mode==1?3235:2874;k.at(x-2,y,0);NPC enemy=k.spawn(1994,x,y,0);check(Native950World.getInstance().nativeCombat().supports(enemy),"Actual world-owned Jackal combat profile");
            if(mode==3)enemy.setStunImmune(true);if(mode==4)enemy.setFreezeImmune(true);if(mode==5)enemy.addFreezeDelay(600000,true);
            int chosen=mode==2?spell("Ice Rush"):14811;k.button(1461,1,1,row(chosen),-1).tick(1);check(Native950Magic.selected(k.p())!=null&&Native950Magic.selected(k.p()).struct==chosen,"Encrypted Ancient spell selection "+chosen);check(!marked(k.p()),"Selection alone cannot complete task");
            byte[] previous=Native950FeatureState.stored(k.p()).get(301);if(mode==6){TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=0;i<Native950AchievementEvents.MAX_ENTRIES;i++)full.put(i+1,1);Native950FeatureState.put(k.p(),301,Native950AchievementEvents.encode(full));}
            int paid=runes(k.p());k.kill(enemy);check(runes(k.p())<paid,"Actual automatic spell paid its available rune bill");check(marked(k.p())==(mode==0),"Genuine freeze / outside / wrong spell / stun immune / freeze immune / already frozen / journal full "+mode);
            if(mode==6)Native950FeatureState.put(k.p(),301,previous);
            if(mode==0){k.relog();Native950AchievementSources.publish(k.p());check(Native950Achievements.complete(k.p(),540),"Actual codec relog restores earned Ice-Cold Killer");}
            inputs+=k.inputs();relogs+=k.relogs;
        }
        try(Native950QuestAcceptanceKit k=new Native950QuestAcceptanceKit(30,"troll113",new WorldTile(3325,2874,0))){
            Native950QDesertTreasureAcceptance.restore(k,completed);k.at(3325,2874,0);NPC n=k.spawn(1994,3327,2874,0);Native950BArchGlacorAcceptance.removeMark(k.p(),540);Native950Magic.Spell ice=Native950MagicBooks.spell(14811);
            Native950AncientMagicks.afterHit(Native950World.getInstance().nativeCombat(),k.p(),n,ice,1,false,true,0);check(n.isFrozen()&&!marked(k.p()),"Ability proc freeze cannot impersonate an Ice Burst basic cast");n.unFreeze();n.setFreezeImmune(false);
            Runnable receipt=Native950AchievementDesertCombat.freezing(k.p(),n,ice,true);check(receipt!=null,"Eligible source captures before status callback");n.addFreezeDelay(4800,true);k.at(3324,2874,0);receipt.run();check(!marked(k.p()),"Moved status source cannot use stale receipt");
            Native950QuestProgress.set(k.p(),30,1,0);check(Native950AchievementDesertCombat.freezing(k.p(),n,ice,true)==null,"Unfinished quest has no Ice Burst receipt even for forged callback");
            inputs+=k.inputs();relogs+=k.relogs;
        }
    }
}

package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;
/** Independent wiki uniques, one common drop and current baseline charm/trophy rolls. */
final class Native950BTheMagisterLoot {
 static final Native950BossLoot.Policy POLICY=Native950BossLoot.Policy.custom((b,n,kit)->{if(kit.ranking().isEmpty())return;Player p=kit.ranking().keySet().iterator().next();List<Item> items=new ArrayList<>(kit.roll("main"));items.addAll(kit.roll("uniques"));items.addAll(kit.roll("tertiary"));items.addAll(kit.roll("charms"));if(kit.random().chance(1D/150))items.addAll(Native950BossRareDrops.roll(kit.random()));items.addAll(journal(kit,p));items.addAll(triskelion(kit,p));items.addAll(effigy(kit,p,Native950BTheMagisterLoot.LEVEL));kit.award(p,items,Native950BossLoot.Destination.GROUND);});
 // BOSSAUTH araxxor: the tertiaries the wiki names beyond drops.tsv (The Magister 37156439, Drops "Tertiary")
 static final int LEVEL=899,JOURNAL_FIRST=40663,JOURNAL_LAST=40667,JOURNAL_RATE=10,TRISKELION_RATE=2000,EFFIGY=18778,EFFIGY_LAST=18781;
 /** The Magister's Journal #1-#5, 1/10: "The books are dropped in order; the next book can only be received after reading the previous book."
  *  APPROXIMATED: "read" = obtained (the kit's ownership includes the collection log 2735, which lists the five journals). */
 static List<Item> journal(Native950BossLoot.Kit kit,Player p){if(!kit.random().chance(1D/JOURNAL_RATE))return Collections.emptyList();for(int id=JOURNAL_FIRST;id<=JOURNAL_LAST;id++)if(!kit.owns(p,id))return Collections.singletonList(new Item(id));return Collections.emptyList();}
 /** Crystal triskelion fragments 1, 2, 3 in order, 1/2,000 (DropsLineTriskelion rarity=1/2000). */
 static List<Item> triskelion(Native950BossLoot.Kit kit,Player p){if(!kit.random().chance(1D/TRISKELION_RATE))return Collections.emptyList();int id=28547;while(id<28549&&kit.owns(p,id))id++;return Collections.singletonList(new Item(id));}
 /** Starved ancient effigy (wiki Template:DropsLineEffigy): 1/floor(floor(45,000,000 x 100/(100 - 20n)) / floor(level/2)^2) for n effigies owned
  *  (1/223 at level 899, 1/292 at 785). APPROXIMATED: the kit answers ownership per stage (Starved..Gorged 18778-18781), so n counts stages. */
 static List<Item> effigy(Native950BossLoot.Kit kit,Player p,int level){int owned=0;for(int id=EFFIGY;id<=EFFIGY_LAST;id++)if(kit.owns(p,id))owned++;return kit.random().chance(1D/effigyDenominator(level,owned))?Collections.singletonList(new Item(EFFIGY)):Collections.<Item>emptyList();}
 /** The DropsLineEffigy denominator for a level (capped at 1,000) and n effigies owned (the rate stops falling at four). */
 static long effigyDenominator(int level,int owned){if(level<20)return Long.MAX_VALUE;long half=Math.min(1000,level)/2;return Math.max(1,(45000000L*100L/(100-20*Math.max(0,Math.min(4,owned))))/(half*half));}
 private Native950BTheMagisterLoot(){}
}

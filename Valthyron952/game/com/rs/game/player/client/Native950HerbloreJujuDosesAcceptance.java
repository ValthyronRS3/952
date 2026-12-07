package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.item.Item;import com.rs.game.player.Skills;import com.rs.game.player.content.Pots;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
public final class Native950HerbloreJujuDosesAcceptance {
 static int checks;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);System.out.println("PASS Native950HerbloreJujuDosesAcceptance: "+checks+" checks / "+Native950HerbloreDoseCustodyAcceptance.inputs+" encrypted pairs");System.exit(0);}
 static void reset(Native950InventionP2Fixture f){Native950HerbloreDoseCustodyAcceptance.reset(f);f.player.addPotDelay(-10000);}
 static void give(Native950InventionP2Fixture f,int... ids){Native950HerbloreDoseCustodyAcceptance.give(f,ids);}
 static void pair(Native950InventionP2Fixture f,int a,int b){Native950HerbloreDoseCustodyAcceptance.pair(f,a,b);}
 static void run()throws Exception{Native950HerbloreDoses.verifyCacheBindings();Native950Potions.verifyCacheBindings();
  try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("juju80")){
   int families=0;for(Native950HerbloreDoses.Chain c:Native950HerbloreDoses.chains())if(c.empty==19996){families++;check(c.vial()&&c.cap==4,"Actual juju four-dose container "+c.family);Native950HerbloreDoses.Chain flask=Native950HerbloreDoses.flask(c);check(flask!=null&&flask.cap==6&&flask.empty==0,"Actual matching juju flask "+c.family);
    for(int a=1;a<=4;a++)for(int b=1;b<=4;b++){
     reset(f);give(f,c.at(a),c.at(b));double xp=f.player.getSkills().getXp(Skills.HERBLORE);pair(f,0,1);Map<Integer,Integer> expected=new HashMap<>();int moved=Math.min(a,4-b);if(moved==0){add(expected,c.at(a));add(expected,c.at(b));}else{add(expected,c.at(b+moved));add(expected,a>moved?c.at(a-moved):19996);}assertItems(f,expected,"Manual juju "+c.family+" "+a+"/"+b);check(f.player.getSkills().getXp(Skills.HERBLORE)==xp,"Juju decant gives no XP");
    }
    for(int a=2;a<=4;a++){reset(f);give(f,c.at(a),19996);pair(f,0,1);Map<Integer,Integer> expected=new HashMap<>();add(expected,c.at((a+1)/2));add(expected,c.at(a/2));assertItems(f,expected,"Juju split "+c.family);}
    reset(f);give(f,c.at(4),229);pair(f,0,1);check(f.amount(c.at(4))==1&&f.amount(229)==1,"Ordinary empty vial cannot split a juju potion");
    reset(f);give(f,c.at(4),19996);pair(f,1,0);check(f.amount(c.at(4))==1&&f.amount(19996)==1,"Empty juju vial reverse use refused");
    reset(f);give(f,c.at(4),c.at(2),23191);pair(f,0,2);check(f.amount(flask.at(6))==1&&f.amount(19996)==2&&f.amount(229)==0,"Manual juju flask fill returns actual two juju vials "+c.family);
    for(int a=1;a<=6;a++)for(int b=1;b<=6;b++){
     reset(f);give(f,flask.at(a),flask.at(b));pair(f,0,1);Map<Integer,Integer> expected=new HashMap<>();int moved=Math.min(a,6-b);if(moved==0){add(expected,flask.at(a));add(expected,flask.at(b));}else{add(expected,flask.at(b+moved));if(a>moved)add(expected,flask.at(a-moved));}assertItems(f,expected,"Flask juju "+c.family+" "+a+"/"+b);
    }
    reset(f);give(f,c.at(1));f.item(c.at(1),4);check(f.amount(c.at(1))==0&&f.amount(19996)==1&&f.amount(229)==0,"Actual Empty returns juju vial "+c.family);
    reset(f);give(f,c.at(1),c.at(3));Native950HerbloreDecanting.vials(f.player,4);check(f.amount(c.at(4))==(c.family.startsWith("Perfect")?0:1)&&f.amount(19996)==(c.family.startsWith("Perfect")?0:1),"NPC automatic perfect restriction / normal juju exact container "+c.family);
    reset(f);give(f,c.at(4),c.at(2),23191);Native950HerbloreDecanting.vialsToFlasks(f.player);check(f.amount(flask.at(6))==(c.family.startsWith("Perfect")?0:1)&&f.amount(19996)==(c.family.startsWith("Perfect")?0:2),"NPC conversion respects perfect exclusion and juju empties "+c.family);
    for(int dose=1;dose<=6;dose++){
     int id=flask.at(dose);boolean drink="Drink".equals(Native950CacheItems.definition(id).inventoryOptions[0]);check(Native950Potions.supports(id)==drink,"Native drink admission exactly matches flask cache "+id);
     if(!drink)continue;reset(f);give(f,id);Pots.Pot pot=Pots.getPot(id);f.item(id,1);check(f.amount(id)==0&&f.amount(19996)==0&&f.amount(23191)==0&&(dose==1?f.player.getInventory().getFreeSlots()==28:f.amount(flask.at(dose-1))==1),"Actual Drink consumes one dose and final flask shatters "+id);check(f.player.jujuPotions.isActive(pot.getEffect()),"Actual existing juju effect activated "+id);
    }
   }check(families==19,"Ten ordinary and nine perfect juju families");
   check(f.transport.unhandledFrameCount()==0,"No unmapped native client inputs");
  }
 }
 static void add(Map<Integer,Integer> m,int id){m.put(id,m.getOrDefault(id,0)+1);}
 static void assertItems(Native950InventionP2Fixture f,Map<Integer,Integer> expected,String why){int count=0;for(Map.Entry<Integer,Integer> e:expected.entrySet()){check(f.amount(e.getKey())==e.getValue(),why+"/"+e.getKey());count+=e.getValue();}int actual=0;for(Item i:f.player.getInventory().items.getItems())if(i!=null)actual+=i.getAmount();check(actual==count,why+" has no unexpected container");}
}

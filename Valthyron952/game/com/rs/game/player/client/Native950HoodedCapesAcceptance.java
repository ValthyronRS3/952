package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Real encrypted item-on-item and backpack operations against all ordinary950 skillcape pairs. */
public final class Native950HoodedCapesAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception {
  require(args.length==1,"Supply950cache");System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950HoodedCapes.verifyCacheBindings();
  Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS:58cape pairs /145cache identities, encrypted attach/detach, full backpack, modified/wrong/stale claims; "+checks+" assertions. No account files.");
 }
 private static void check(Native950ProductionThirdPassAcceptance.Fixture f) {
  int rowNumber=0;
  for(Native950HoodedCapes.Row row:Native950HoodedCapes.rows()) {
   f.clear();f.give(row.hood,1);f.give(row.cape,1);f.run(2);
   if((rowNumber++&1)==0)f.use(row.hood,row.cape);else f.use(row.cape,row.hood);f.run(1);
   require(f.amount(row.hooded)==1&&f.amount(row.hood)==0&&f.amount(row.cape)==0,"Hood pair failed "+row.cape);
   f.button(row.hooded,3);f.run(1);
   require(f.amount(row.hooded)==0&&f.amount(row.hood)==1&&f.amount(row.cape)==1,"Detach failed "+row.hooded);
  }
  Native950HoodedCapes.Row row=Native950HoodedCapes.rows().get(0);
  f.clear();f.give(row.hooded,1);f.give(1511,27);f.run(2);f.button(row.hooded,3);f.run(1);
  require(f.amount(row.hooded)==1&&f.amount(row.cape)==0&&f.amount(row.hood)==0,"Full pack detached partially");
  f.clear();f.give(row.hood,1);f.give(row.cape,1);f.give(1511,26);f.run(2);f.use(row.cape,row.hood);f.run(1);
  require(f.amount(row.hooded)==1&&f.amount(1511)==26,"Full pack could not attach despite freeing two slots");
  f.clear();f.give(row.hood,1);f.give(9750,1);f.run(2);f.use(row.hood,9750);f.run(1);
  require(f.amount(row.hood)==1&&f.amount(9750)==1,"Wrong skill hood consumed");
  f.clear();f.give(row.hood,1);f.give(row.cape,1);f.run(2);Item cape=f.player.getInventory().getItem(f.slot(row.cape));cape.setCharges(7);
  f.use(row.hood,row.cape);require(f.amount(row.hooded)==0&&cape.getCharges()==7,"Modified cape lost attributes");cape.setCharges(0);f.run(1);
  require(!Native950HoodedCapes.attach(f.player,0,row.hood,0,row.cape),"Aliased item slots admitted");
  require(!Native950HoodedCapes.detach(f.player,27,row.hooded,"Detach"),"Stale detach admitted");
 }
 private static void require(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
}

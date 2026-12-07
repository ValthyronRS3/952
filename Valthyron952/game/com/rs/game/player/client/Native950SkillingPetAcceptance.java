package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.Bank;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real cache, real encrypted Make-X/Inspect, owner-thread delivery and in-memory character checkpoint. */
public final class Native950SkillingPetAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception{
  require(args.length==1,"Usage: Native950SkillingPetAcceptance <950-flat-cache>");
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS: "+checks+" pet acceptance checks; real encrypted Crafting Make-X/Inspect, bank/pending delivery and atomic checkpoint restore. No account files or listener.");
 }
 private static void run()throws Exception {
  require(World.getPlayers().isEmpty(),"Fresh isolated JVM required");
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;Native950SkillingPets.binding(p,true,()->0);
   for(Native950SkillingPets.Pet pet:Native950SkillingPets.Pet.values())require(Native950SkillingPets.verified(p,pet),"Cache pet mismatch "+pet.item);
   p.getSkills().addXp(Skills.CRAFTING,5000);
   require(f.amount(38116)==0,"Generic XP incorrectly rolled a pet");
   f.level(Skills.CRAFTING,99);f.give(1755,1);f.give(1623,2);f.run(2);f.use(1755,1623);
   Native950ProductionMenu menu=f.menu();require(menu.isNativeOpen(),"Actual gem Make-X unavailable");
   Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(menu.currentCategoryId());
   int ordinal=-1;for(int i=0;i<category.displayIds.length;i++)if(Native950ProductionUiCatalog.outputId(category.displayIds[i])==1607)ordinal=i;
   require(ordinal>=0,"Actual sapphire recipe missing");
   f.nativeButton(1371,22,1+4*ordinal,category.displayIds[ordinal]);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(8);
   require(f.amount(1607)==1&&f.amount(1623)==1,"Real recipe material/output mismatch");
   require(f.amount(38116)==1,"Real Crafting action did not roll Gemi");
   int slot=f.slot(38116);f.button(38116,1);f.run(1);
   require(Native950SkillingPets.unlocked(p,Skills.CRAFTING)&&f.amount(38116)==0,"Encrypted Inspect did not consume and unlock");
   f.nativeButton(1473,5,slot,38116);f.run(1);
   require(Native950SkillingPets.unlocked(p,Skills.CRAFTING)&&f.amount(38116)==0,"Stale Inspect changed ownership");
   Native950SkillingPets.experience(p,Skills.CRAFTING,100);
   require(f.amount(38116)==0,"Unlocked pet duplicated");
   // A full backpack goes to bank; no legacy bank mutation/UI path is involved.
   for(int i=0;i<28;i++)p.getInventory().items.set(i,new Item(1511));
   Native950SkillingPets.experience(p,Skills.COOKING,30);f.run(1);
   require(p.getBank().bankTabs[0].length==1&&p.getBank().bankTabs[0][0].getId()==38115,"Pet was not banked from full backpack");
   // Use real ordinary cache items to fill the actual bank and leave Flo pending.
   List<Item> bank=new ArrayList<>();bank.add(new Item(38115));
   for(int id=0;id<20000&&bank.size()<Bank.MAX_BANK_SIZE;id++){
    Native950ItemCatalog.Entry entry=Native950Skilling.itemType(p,id);
    if(entry!=null&&Native950SkillingPets.forItem(id)==null&&Native950Banking.bankable(Native950CacheItems.definition(id)))bank.add(new Item(id));
   }
   require(bank.size()==Bank.MAX_BANK_SIZE,"Cannot form real full bank fixture");
   p.getBank().bankTabs=new Item[][]{bank.toArray(new Item[0])};
   Native950SkillingPets.experience(p,Skills.FLETCHING,30);f.run(1);
   require(Native950SkillingPets.pending(p,Native950SkillingPets.Pet.FLETCHING),"Full containers lost pending Flo");
   Native950Containers containers=Native950Skilling.containers(p);
   Native950Save snapshot=containers.saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane()).withSkillProgress(Native950SkillProgress.capture(p));
   byte[] bytes=Native950SaveStore.encode(snapshot);
   java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
   Native950Save saved=(Native950Save)decode.invoke(null,bytes,p.getUsername());
   EmbeddedChannel channel=new EmbeddedChannel();
   try {
    Player restored=Player.createNative950(p.getUsername(),new WorldTile(p),channel);restored.setActive(true);
    Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
    Native950Containers restoredItems=new Native950Containers(restored,catalog);restoredItems.restore(saved);
    Native950Skilling.attach(restored,restoredItems);saved.skillProgress().restore(restored);Native950SkillingPets.binding(restored,true);
    require(Native950SkillingPets.unlocked(restored,Skills.CRAFTING),"Checkpoint lost Gemi unlock");
    require(Native950SkillingPets.pending(restored,Native950SkillingPets.Pet.FLETCHING),"Checkpoint lost pending Flo");
    require(restored.getBank().bankTabs[0][0].getId()==38115,"Checkpoint lost banked Ramsay");
    restored.getInventory().items.set(7,null);require(Native950SkillingPets.deliverPending(restored),"Relog pending item did not deliver");
    require(restored.getInventory().getItem(7).getId()==38122,"Delivered wrong pending pet");
    require(!Native950SkillingPets.deliverPending(restored),"Pending pet delivered twice");
   } finally {channel.finishAndReleaseAll();}
   p.getInventory().items.set(6,null);f.run(1);
   require(f.amount(38122)==1,"Production tick hook did not deliver pending item after space cleared");
  }
 }
 private static void require(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
}

package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Skills;import com.rs.game.player.controllers.Controller;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;
/** Transcript-authored dialogue and exact custody through actual encrypted Restore/Yes inputs. */
public final class Native950CraftingScriptureAcceptance {
 static int checks,inputs;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void reset(Native950QuestTestFixture f){f.input.walking();f.player.getControlerManager().removeControlerWithoutCheck();f.clearInventory();f.player.getBank().bankTabs=new Item[1][0];f.player.setLocation(new WorldTile(3200,3200,0));f.level(Skills.CRAFTING,92);f.run(2);f.frames.clear();}
 static void open(Native950QuestTestFixture f){f.run(2);f.itemOption(f.slot(40651),1);}
 public static void main(String[]a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{try(Native950QuestTestFixture f=new Native950QuestTestFixture("scripture",new WorldTile(3200,3200,0))){run(f);inputs=f.inputs;}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native scripture restoration: "+checks+" checks, "+inputs+" encrypted inputs");}
 static void run(Native950QuestTestFixture f){
  reset(f);f.give(40651,700);double xp=f.xp(Skills.CRAFTING);int[] order={40652,40654,40653,40652,40654,40653};
  for(int n=0;n<order.length;n++){open(f);check(f.dialogue()==1188,"Actual Restore opens documented Yes/No");check(Native950FarmingBinUiAcceptance.script(f,5589,2,"Restore scraps of scripture?","Yes.","No.","","",""),"Transcript option title and Yes/No rows");f.choose(1);check(f.dialogue()==1189&&f.text(1189,3).contains(Native950Production.name(order[n])),"Correct automatic blessing and item result");check(f.amount(40651)==600-n*100&&Math.abs(f.xp(Skills.CRAFTING)-xp-(n+1)*1000)<.001,"Exactly100 scraps/1000 XP per instant restoration");f.response(1188,8);check(f.amount(40651)==600-n*100,"Duplicate Yes cannot consume again");f.cont();}
  reset(f);f.give(40651,100);open(f);f.choose(2);check(f.amount(40651)==100&&f.amount(40652)==0,"No cancels without cost");
  reset(f);f.give(40651,99);open(f);check(f.dialogue()==1189&&f.text(1189,3).contains("100 scraps"),"Insufficient scraps uses documented item box");f.response(1188,8);check(f.amount(40651)==99,"Forged Yes cannot act from error result");f.cont();
  reset(f);f.give(40651,100);f.level(Skills.CRAFTING,91);open(f);check(f.dialogue()==1189&&f.amount(40651)==100,"Below92 refuses");f.cont();f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,92);open(f);f.choose(1);check(f.amount(40652)==1,"Boosted92 admitted");
  reset(f);f.give(40651,100);for(int i=0;i<27;i++)f.give(1511,1);open(f);f.choose(1);check(f.amount(40651)==0&&f.amount(40652)==1&&f.amount(1511)==27,"Last100 scraps free their own slot");
  reset(f);f.give(40651,101);for(int i=0;i<27;i++)f.give(1511,1);open(f);f.choose(1);check(f.amount(40651)==101&&f.amount(40652)==0&&f.said("enough inventory space"),"Remainder requires free slot exactly as transcript");
  reset(f);f.give(40651,200);f.player.getBank().bankTabs=new Item[][]{{new Item(40652,3),new Item(40654)}};open(f);f.choose(1);check(f.amount(40653)==1&&f.amount(40651)==100,"Banked ownership interpretation prioritises missing Sky");f.cont();open(f);f.choose(1);check(f.amount(40654)==1&&f.amount(40653)==1,"Equal Sea/Sky count prioritises Sea");
  for(int mode=0;mode<6;mode++){reset(f);f.give(40651,100);xp=f.xp(Skills.CRAFTING);open(f);int slot=f.slot(40651);
   if(mode==0)f.player.getInventory().items.set(slot,new Item(40651,100));if(mode==1)f.player.getInventory().getItem(slot).setAmount(101);if(mode==2)f.player.getBank().bankTabs=new Item[][]{{new Item(40652)}};if(mode==3)f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,91);if(mode==4)f.input.walking();if(mode==5)f.player.getInventory().getItem(slot).setCharges(1);
   f.response(1188,8);check(f.amount(40651)==(mode==1?101:100)&&f.amount(40652)==0&&f.xp(Skills.CRAFTING)==xp,"Stale prompt refusal "+mode);
  }
  for(int mode=0;mode<7;mode++){reset(f);f.give(40651,100);xp=f.xp(Skills.CRAFTING);final int m=mode;
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(m==0)return false;if(m==1)player.getInventory().items.set(0,new Item(40651,100));if(m==2)player.getBank().bankTabs=new Item[][]{{new Item(40652)}};if(m==3)player.setLocation(new WorldTile(3201,3200,0));if(m==4)player.getDialogueManager().finishDialogue();if(m==5)player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,91);if(m==6)player.getInventory().items.set(1,new Item(1511));return true;}});
   open(f);f.choose(1);check(f.amount(40651)==100&&f.amount(40652)==0&&f.xp(Skills.CRAFTING)==xp,"Callback refuses without XP or input debit "+mode);
  }
  reset(f);f.give(40651,100);for(Native950Production.Recipe r:Native950Crafting.inventoryRecipes(40651,"Restore")){check(Native950Crafting.inventoryChoices(f.player,java.util.Collections.singletonList(r)).isEmpty(),"Old arbitrary selector is retired");check(!Native950Crafting.startInventory(f.player,r,1),"Old bulk restore entry cannot bypass confirmation");}
 }
}

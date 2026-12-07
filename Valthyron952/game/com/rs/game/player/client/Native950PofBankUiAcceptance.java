package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real map placements, client-drawn deposit/bank forms and existing native11 transactions. */
public final class Native950PofBankUiAcceptance {
 static int checks;static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
 static int bank(Native950QuestTestFixture f,int id){Item i=f.player.getBank().getItem(id);return i==null?0:i.getAmount();}
 static WorldObject object(int x,int y){return Native950PofRetailAcceptance.object(112367,x,y);}
 static void open(Native950QuestTestFixture f,WorldObject o){f.input.walking();f.approach(o);Native950Pof.refresh(f.player);f.frames.clear();f.objectClick(o,1,112368);f.run(3);check(Native950BankDepositBox.isOpen(f.player)&&f.opened(1477,736,11),"Current drawn Deposit opens native11 at "+o+" "+f.messages());check(!f.input.snapshot().bankOpen&&!f.player.getNative950Dialogues().isOpen(),"Deposit opens neither full bank nor chat choices");}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950QuestTestFixture f=new Native950QuestTestFixture("farmdeposit",new WorldTile(2651,3351,0))){run(f);}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS farm deposit-box native11: "+checks+" checks; two real map placements, drawn forms, grid/buttons, custody, native300-bean upgrade and stale rejection");}
 static void run(Native950QuestTestFixture f)throws Exception{
  Native950PofBankUi.verify();Native950PofState s=Native950PofState.of(f.player);s.tutorial=Native950PofTutorial.DONE;s.beans=300;Native950PofState.save(f.player,s);
  WorldObject manor=object(2652,3351),ranch=object(5201,2366);check(Native950PofBankUi.authored(manor)&&Native950PofBankUi.authored(ranch),"Both authored map identities");check(Native950PofBankUi.matches(manor,112368,f.player)&&!Native950PofBankUi.matches(manor,112369,f.player),"Only unbought deposit form admitted");
  check(!Native950PofBankUi.matches(new WorldObject(112367,10,0,2653,3351,0),112368,f.player),"Same ID at unauthored tile rejected");check(!Native950PofBankUi.matches(new WorldObject(112367,11,0,2652,3351,0),112368,f.player),"Wrong authored slot/type rejected");
  f.give(1512,20);f.run(2);open(f,manor);check(Native950FarmingBinUiAcceptance.script(f,150,(11<<16)|19,93,6,5,0,-1,"Deposit-1","Deposit-5","Deposit-10","Deposit-All","Deposit-X","","","","",0),"Existing native grid initialized exactly");
  f.button(11,19,2,f.slot(1512),1512);f.run(1);check(f.amount(1512)==15&&bank(f,1511)==5,"Actual Deposit5 grid unnotes exact quantity");
  f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});f.button(11,19,1,f.slot(1512),1512);f.run(1);check(f.amount(1512)==15&&bank(f,1511)==5,"Controller veto retains exact backpack/bank custody");f.player.getControlerManager().removeControlerWithoutCheck();
  f.button(11,5,1,-1,-1);f.run(1);check(f.amount(1512)==0&&bank(f,1511)==20,"Native Deposit Carried Items button");f.button(11,23,1,-1,-1);f.run(1);check(!Native950BankDepositBox.isOpen(f.player),"Native Close retires deposit view");
  f.give(1965,1);f.run(2);f.button(11,19,1,f.slot(1965),1965);f.run(1);check(f.amount(1965)==1&&bank(f,1965)==0,"Stale closed grid cannot deposit");
  open(f,manor);f.move(2649,3350,0);f.button(11,19,1,f.slot(1965),1965);f.run(1);check(!Native950BankDepositBox.isOpen(f.player)&&f.amount(1965)==1,"Moving retires box authority");
  f.move(5200,2366,0);open(f,ranch);f.button(11,5,1,-1,-1);f.run(1);check(f.amount(1965)==0&&bank(f,1965)==1,"Ranch Deposit uses same real native bank path");Native950BankDepositBox.close(f.player);
  f.move(2651,3351,0);f.approach(manor);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectClick1(WorldObject o){return false;}});f.objectClick(manor,1,112368);f.run(3);check(!Native950BankDepositBox.isOpen(f.player),"Object controller veto cannot open native box");f.player.getControlerManager().removeControlerWithoutCheck();
  f.objectClick(manor,2,112369);f.run(3);check(!f.input.snapshot().bankOpen,"Forged unowned bank form cannot open bank");
  f.move(2645,3357,0);NPC granny=NPC.createNative950Diagnostic(25839,new WorldTile(2646,3357,0));Native950World.getInstance().addAuthoredNpc(granny,null,0);try{Native950PofMarketUiAcceptance.open(f,granny,41334);Native950PofMarketUiAcceptance.buy(f,41347,1);}finally{granny.finish();}check(Native950PofState.of(f.player).has(Native950PofState.U_BANK_CHEST)&&Native950PofState.of(f.player).beans==0,"Actual native market confirmation earns300-bean chest upgrade");
  Native950PofMarketUi.close(f.player);f.move(2651,3351,0);f.approach(manor);Native950Pof.refresh(f.player);check(f.player.getVarsManager().getBitValue(41690)==1&&!Native950PofBankUi.matches(manor,112368,f.player)&&Native950PofBankUi.matches(manor,112369,f.player),"Purchased current form and native varbit agree");f.objectClick(manor,1,112368);f.run(3);check(!Native950BankDepositBox.isOpen(f.player),"Retired deposit form cannot reopen screen");f.objectClick(manor,2,112369);f.run(3);check(f.input.snapshot().bankOpen,"Purchased bank's actual drawn Use opens full bank");
  f.closeModal();f.run(2);check(!f.input.snapshot().bankOpen,"Actual close retires purchased bank");f.frames.clear();f.objectClick(manor,3,112369);f.run(3);check(f.opened(1477,736,109)&&!f.input.snapshot().bankOpen,"Purchased Collect opens native109 collection instead of full bank");
  f.input.walking();f.run(2);f.frames.clear();f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectClick3(WorldObject o){return false;}});f.objectClick(manor,3,112369);f.run(3);check(!f.opened(1477,736,109),"Collect controller veto prevents collection view");f.player.getControlerManager().removeControlerWithoutCheck();
  f.frames.clear();f.objectClick(manor,4,112369);f.run(3);check(f.messages().contains(Native950Bankers.NO_LAST_PRESET)&&!f.input.snapshot().bankOpen,"Load Last Preset uses authentic no-last-preset refusal");
  f.give(1511,2);f.run(2);f.objectClick(manor,2,112369);f.run(3);f.button(517,119,2,1,-1);f.run(1);check(f.messages().contains("Preset saved."),"Native bank row saves real preset");f.button(517,119,1,1,-1);f.run(1);check(Native950Bankers.lastPreset(f.player)==0,"Actual native load establishes last preset");f.closeModal();f.run(2);
  check(Native950Skilling.containers(f.player).deposit(f.slot(1511),1511,2).moved==2,"Return exact preset resources to bank");f.run(2);f.frames.clear();f.objectClick(manor,4,112369);f.run(3);check(f.amount(1511)==2&&Native950Bankers.lastPreset(f.player)==0&&!f.input.snapshot().bankOpen,"Chest Load Last Preset performs exact guarded transfer without opening bank");
  f.input.walking();f.run(2);f.frames.clear();f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectClick3(WorldObject o){Native950PofState x=Native950PofState.of(player);x.unlocks&=~Native950PofState.U_BANK_CHEST;Native950PofState.save(player,x);return true;}});f.objectClick(manor,3,112369);f.run(3);check(!f.opened(1477,736,109),"Reentrant upgrade loss invalidates collection authority");f.player.getControlerManager().removeControlerWithoutCheck();s=Native950PofState.of(f.player);s.unlocks|=Native950PofState.U_BANK_CHEST;Native950PofState.save(f.player,s);
  f.move(5200,2366,0);f.approach(ranch);f.frames.clear();f.objectClick(ranch,3,112369);f.run(3);check(f.opened(1477,736,109),"Ranch bought chest Collect uses same native service");

 }
}

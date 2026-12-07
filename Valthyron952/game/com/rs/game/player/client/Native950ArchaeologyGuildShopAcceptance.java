package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual Ezreal NPC, native five-tab reward cards and exact chronote/progress exchanges. */
public final class Native950ArchaeologyGuildShopAcceptance {
    static int checks;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    static Native950ArchaeologyGuildShop.View v(Native950QuestTestFixture f){return Native950ArchaeologyGuildShop.view(f.player);}
    static void click(Native950QuestTestFixture f,int component,int option,int slot){f.button(1594,component,option,slot,-1);f.run(1);}
    static void open(Native950QuestTestFixture f,NPC n){f.approachNpc(n);f.run(2);int op=-1;for(int i=1;i<=5;i++)if("Shop".equals(n.getNative950MenuOption(i)))op=i;
        check(op>0,"Ezreal has authored Shop option");f.npcClick(n,op);f.run(5);check(v(f)!=null&&Native950InventionScreens.isOpen(f.player,1594),"Actual NPC opens native Guild Shop "+f.messages());
        check(!f.player.getNative950Dialogues().isOpen(1188),"Guild Shop has no substitute chat choices");}
    static void rank(Native950QuestTestFixture f,int rank){Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(f.player);s.qualification=rank;Native950ArchaeologyState.store(f.player,s);f.run(2);}
    static void money(Native950QuestTestFixture f,int coins){f.clearInventory();if(coins>0)f.give(Native950ArchaeologyCollections.CHRONOTES,coins);f.run(2);}
    static void buy(Native950QuestTestFixture f,int row,int option){click(f,Native950ArchaeologyGuildShop.buyComponent(v(f).tab),option,row);check(v(f).pending==row,"Native confirmation row "+row);click(f,58,1,-1);}
    static boolean script(Native950QuestTestFixture f,int id,int... values){return Native950HunterMarkShopAcceptance.script(f,id,values);}
    static void run()throws Exception {
        Native950QuestTestFixture f=new Native950QuestTestFixture("arch-shop",new WorldTile(3217,3258,0));
        try{
            Native950ArchaeologyQualificationsAcceptance.intern(f.player);f.level(Skills.ARCHAEOLOGY,120);f.level(Skills.INVENTION,120);f.level(Skills.CRAFTING,99);f.level(Skills.DIVINATION,99);f.level(Skills.SMITHING,99);
            NPC n=NPC.createNative950Diagnostic(Native950ArchaeologyGuild.EZREAL,f.player.transform(1,0,0));Native950World.getInstance().addAuthoredNpc(n,null,0);
            money(f,2000000);open(f,n);check(f.player.getVarsManager().getValue(5148)==34342&&f.player.getVarsManager().getValue(5149)==2000000,"Correct shop and chronotes fields");
            int entries=0;for(int tab=0;tab<5;tab++){List<Native950ArchaeologyGuildShop.Offer> rows=Native950ArchaeologyGuildShop.tabs().get(tab);for(int i=0;i<rows.size();i++){
                int c=Native950ArchaeologyGuildShop.background(tab);check(script(f,3412,34342,rows.get(i).struct,1594<<16|c,1594<<16|c+1,1594<<16|c+2,4,i),"Authored reward card "+tab+"/"+i);entries++;}}
            check(entries==38,"All38 Wiki/cache reward entries");click(f,2,1,-1);click(f,16,1,0);check(v(f).pending==-1&&f.amount(49936)==0,"Associate stock locked for Intern");click(f,0,1,-1);
            click(f,23,1,1);check(script(f,1365,34356),"Native material manual details");click(f,118,2,-1);check(script(f,11092,34342,34356,5,10000,0),"Native Buy5 confirmation exactprice");click(f,49,1,-1);check(f.amount(49946)==0&&Native950ArchaeologyGuildShop.money(f.player)==2000000,"Cancelled confirmation spends nothing");
            buy(f,1,2);check(f.amount(49946)==5&&Native950ArchaeologyGuildShop.money(f.player)==1990000,"Five manuals for10,000 chronotes");
            buy(f,0,1);check(f.amount(49538)==1,"Free soil box delivered");click(f,22,1,0);check(v(f).pending==-1,"Free unique soil box cannot duplicate");
            buy(f,7,1);buy(f,7,1);check(f.amount(63011)==2,"Qualification certificates are repeatable physical decorations");
            check(Native950ArchaeologyGuildShop.background(4)==65,"Fifth tab uses native enum5704 container65");
            click(f,1,1,-1);check(v(f).tab==1&&script(f,11093,2),"Assistant native tab");click(f,22,1,0);check(v(f).pending==-1,"Old tab row cannot buy from currenttab");
            rank(f,2);buy(f,0,1);check(Native950ArchaeologyGuild.soilCapacity(f.player)==100,"Assistant soil capacity100");buy(f,1,1);buy(f,2,1);check(Native950ArchaeologyGuild.storageCapacity(f.player)==35&&Native950ArchaeologyGuild.precisionBonus(f.player)==2,"Assistant storage/mattock upgrades");
            rank(f,3);click(f,2,1,-1);buy(f,0,1);check(f.amount(49936)==1,"Associate outfit item");click(f,16,1,0);check(v(f).pending==-1,"Owned outfit cannot buy twice");
            buy(f,5,1);buy(f,6,1);buy(f,7,1);buy(f,8,1);check(Native950ArchaeologyGuild.soilCapacity(f.player)==250&&Native950ArchaeologyGuild.storageCapacity(f.player)==40&&Native950ArchaeologyGuild.precisionBonus(f.player)==4&&Native950ArchaeologyState.progress(f.player).workbenchTier==1,"Associate sequential upgrades");
            buy(f,9,1);check(Native950InventionUnlocks.unlocked(f.player,152)&&!Native950InventionDiscovery.discoveredId(f.player,152),"Auto-screener purchase unlocks actual discovery");
            rank(f,4);click(f,3,1,-1);for(int row=0;row<5;row++)buy(f,row,1);check(Native950ArchaeologyGuild.soilCapacity(f.player)==500&&Native950ArchaeologyGuild.storageCapacity(f.player)==45&&Native950ArchaeologyGuild.precisionBonus(f.player)==6&&Native950ArchaeologyState.progress(f.player).extraLoadout==1,"Professor upgrades and extra relic loadout");
            rank(f,5);click(f,4,1,-1);buy(f,0,1);buy(f,5,1);buy(f,6,1);buy(f,7,1);check(f.amount(49941)==1&&f.amount(49951)==1&&Native950ArchaeologyState.progress(f.player).workbenchTier==3&&Native950ArchaeologyGuild.precisionBonus(f.player)==8,"Guildmaster outfit/mattock/workbench final tiers");
            Native950ArchaeologyGuildShop.close(f.player);guards(f,n);
            byte[] saved=Native950FeatureState.stored(f.player).get(80);check(Native950ArchaeologyGuildShop.validProgress(saved),"Currentprogress recognized");
            for(int nbytes:new int[]{26,27,77})check(Native950ArchaeologyGuildShop.validProgress(Arrays.copyOf(saved,nbytes)),"Known previous progress shape "+nbytes);
            check(!Native950ArchaeologyGuildShop.validProgress(Arrays.copyOf(saved,saved.length-1)),"Truncated current progress refused");
            Native950FeatureState.put(f.player,60001,new byte[]{8,5});f=f.relog("arch-shop-b");check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(80))&&Arrays.equals(new byte[]{8,5},Native950FeatureState.stored(f.player).get(60001)),"Actual character save preserves purchases and unknown fields");
        }finally{f.close();}
    }
    static void guards(Native950QuestTestFixture f,NPC n){
        money(f,100000);open(f,n);click(f,22,1,1);f.give(995,1);f.run(2);click(f,58,1,-1);
        // A non-currency inventory change is harmless when a fresh exact transaction is planned at confirmation.
        check(f.amount(49946)==1&&Native950ArchaeologyGuildShop.money(f.player)==98000,"Confirmation uses current exact backpack");
        click(f,22,1,1);f.player.getInventory().items.set(f.slot(Native950ArchaeologyCollections.CHRONOTES),new Item(Native950ArchaeologyCollections.CHRONOTES,97000));f.run(2);click(f,58,1,-1);check(f.amount(49946)==1&&Native950ArchaeologyGuildShop.money(f.player)==97000,"Changed chronotes invalidate quote");
        money(f,100000);f.give(1925,27);f.run(2);buy(f,1,1);check(f.amount(49946)==0&&Native950ArchaeologyGuildShop.money(f.player)==100000,"Full backpack preserves chronotes");
        money(f,100000);Native950ArchaeologyGuildShop.close(f.player);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){return false;}});open(f,n);buy(f,1,1);check(f.amount(49946)==0&&Native950ArchaeologyGuildShop.money(f.player)==100000,"Controller veto cannot spend chronotes");f.player.getControlerManager().forceStop();
        Native950ArchaeologyGuildShop.close(f.player);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){Native950ArchaeologyGuildShop.close(player);return true;}});open(f,n);click(f,22,1,1);click(f,58,1,-1);check(f.amount(49946)==0&&Native950ArchaeologyGuildShop.money(f.player)==100000,"Closing during inventory callback preserves currency");f.player.getControlerManager().forceStop();
        open(f,n);click(f,22,1,1);f.input.walking();click(f,58,1,-1);check(v(f)==null&&f.amount(49946)==0&&Native950ArchaeologyGuildShop.money(f.player)==100000,"Failed/same-tile walk invalidates shop before purchase");
        open(f,n);Native950ArchaeologyUi.varp(f.player,5148,46616);Native950ArchaeologyGuildShop.tick(f.player);check(v(f)==null&&Native950InventionScreens.isOpen(f.player,1594),"Stale Guild shop does not close another1594 owner");Native950InventionScreens.closeCentral(f.player,1594);
        byte[] good=Native950FeatureState.stored(f.player).get(80),future=good.clone();future[0]=2;Native950FeatureState.put(f.player,80,future);check(!Native950ArchaeologyGuildShop.buy(f.player,Native950ArchaeologyGuildShop.find(34356),1,()->true)&&Arrays.equals(future,Native950FeatureState.stored(f.player).get(80)),"Future progress preserved without purchase");Native950FeatureState.put(f.player,80,good);
    }
    public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" native Archaeology Guild Shop checks.");}
}

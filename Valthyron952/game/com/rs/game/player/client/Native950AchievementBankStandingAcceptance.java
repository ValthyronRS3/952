package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/** Actual Native950Session/world phases, bank source and full test-only character saves; no elapsed wall-time credit. */
public final class Native950AchievementBankStandingAcceptance {
    private static int checks,worldTicks;
    private static Native950BossSeamAcceptance.Client client;
    private static Native950SaveStore saves;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static Native950Content content(){
        Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        return new Native950Content(catalog,new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList()));
    }
    private static void login()throws Exception{client=new Native950BossSeamAcceptance.Client(Native950World.getInstance(),"bankstanding",1,new int[]{11,5,7,19},new WorldTile(3217,3258,0),content(),saves,null);client.player.setClientHasLoadedMapRegion();client.frames.clear();}
    private static void close(){if(client!=null){Native950World.getInstance().releaseForTest(client.session);client.released=true;client.channel.finishAndReleaseAll();client=null;}}
    private static void tick(int amount){for(int i=0;i<amount;i++){Native950World.getInstance().tickForTest();worldTicks++;client.drain();client.frames.clear();}check(!client.session.isClosed()&&client.channel.isActive(),"Actual world ticks retain healthy session");}
    private static boolean earned(){Native950Achievements.refresh(client.player);return Native950Achievements.complete(client.player,353);}
    private static int standing(){return Native950AchievementBankStanding.ticks(client.player);}
    private static void move(int x,int y,int plane){client.player.resetWalkSteps();client.player.setLocation(new WorldTile(x,y,plane));World.updateEntityRegion(client.player);client.player.loadMapRegions();client.player.setClientHasLoadedMapRegion();}
    private static int option(WorldObject object,String label){String[] options=object.getDefinitions().options;for(int i=0;i<5;i++)if(label.equalsIgnoreCase(options[i]))return i+1;return 0;}
    private static void sources(){
        move(3057,3311,0);check(!Native950BankHealing.inBank(client.player),"Real Falador farm tile is outside bank range");
        WorldObject chest=new WorldObject(79036,10,0,3053,3307,0);World.spawnObject(chest);
        try{
            check(Native950BankHealing.inBank(client.player),"New dynamic bank is immediately detected at diagonal radius4");
            move(3058,3311,0);check(!Native950BankHealing.inBank(client.player),"Fifth tile invalidates cached source immediately");
            move(3057,3311,1);check(!Native950BankHealing.inBank(client.player),"Different plane cannot reuse cached source");move(3057,3311,0);
            check(Native950BankHealing.inBank(client.player),"Returning to radius4 restores witness");World.removeObject(chest);
            check(!Native950BankHealing.inBank(client.player),"Removing source resets range without player movement");
        }finally{World.removeObject(chest);}
        WorldObject box=new WorldObject(36788,10,0,3053,3307,0);World.spawnObject(box);
        try{check(!Native950BankHealing.inBank(client.player),"Deposit box is not bank healing range");}finally{World.removeObject(box);}
        WorldObject culinaromancer=new WorldObject(12309,10,0,3053,3307,0);World.spawnObject(culinaromancer);
        try{
            check("Chest".equals(culinaromancer.getDefinitions().name)&&option(culinaromancer,"Bank")>0,"Wiki Culinaromancer identity has generic Chest name and Bank option");
            check(!Native950BankHealing.inBank(client.player),"Culinaromancer Bank menu never supplies healing range");client.player.setHitpoints(100);Native950BankHealing.tick(client.player);
            check(client.player.getHitpoints()==100&&standing()==0,"Excluded chest neither heals nor advances achievement");client.player.setHitpoints(client.player.getMaxHitpoints());
        }finally{World.removeObject(culinaromancer);}
        NPC banker=NPC.createNative950Diagnostic(494,new WorldTile(3053,3307,0));Native950World.getInstance().addAuthoredNpc(banker,null,0);
        try{check(Native950BankHealing.inBank(client.player),"Live banker is accepted");banker.setLocation(new WorldTile(3052,3307,0));World.updateEntityRegion(banker);check(!Native950BankHealing.inBank(client.player),"Moving banker beyond radius invalidates witness");}finally{World.removeNative950Npc(banker);}
    }
    private static void run(Path directory)throws Exception{
        saves=new Native950SaveStore(directory);login();
        try{
            check(Native950BankHealing.inBank(client.player)&&Native950BankHealing.source(client.player).startsWith("object 79036"),"Real mapped Lumbridge bank chest supplies healing range");
            client.player.setHitpoints(client.player.getMaxHitpoints());tick(10);check(standing()==10&&!earned(),"Full health counts ten actual world ticks");
            Native950BankHealing.tick(client.player);Native950BankHealing.tick(client.player);check(standing()==10,"Repeated calls inside one world tick never advance timer");
            client.player.getSkills().addXp(Skills.CRAFTING,10);tick(1);check(standing()==11,"Gaining XP does not reset timer");
            WorldObject chest=World.getObjectWithSlot(new WorldTile(3215,3257,0),2);check(chest!=null&&chest.getId()==79036,"Mapped bank source remains present");
            int bank=option(chest,"Bank");if(bank==0)bank=option(chest,"Use");check(bank>0,"Bank menu comes from actual cache");client.object(chest,bank,chest.getId());int approach=0;
            while(approach<30&&!client.session.snapshot().interactions.bankOpen){tick(1);approach++;}
            check(client.session.snapshot().interactions.bankOpen&&standing()==11+approach,"Encrypted bank interface use keeps continuous timer");
            int collect=option(chest,"Collect");check(collect>0,"Bank chest offers GE collection");int beforeCollect=standing();client.object(chest,collect,chest.getId());tick(3);check(standing()==beforeCollect+3,"Grand Exchange collection action does not reset timer");
            sources();tick(1);check(standing()==0&&!earned(),"Leaving healing range resets the entire partial hour");move(3217,3258,0);tick(3);check(standing()==3,"Reentry begins a new sequence");
            close();login();check(standing()==0&&!earned(),"Actual logout/save/relogin restores no partial timer");tick(2);check(standing()==2,"Reconnected session starts at zero");
            client.player.reset(true);client.player.setActive(true);tick(1);check(standing()==1,"Entity reset discards partial standing progress");
            World.currentTime+=20;tick(1);check(standing()==1,"Skipped world ticks never provide offline credit");
            move(3057,3311,0);tick(1);move(3217,3258,0);
            tick(5999);check(standing()==5999&&!earned(),"Exactly5999 actual contiguous world ticks remain incomplete");tick(1);
            check(standing()==6000&&earned(),"The6000th actual world tick awards cache achievement353");
            close();login();check(earned(),"Full character save/relog preserves completed achievement");move(3057,3311,0);tick(2);check(earned(),"Leaving after completion cannot revoke the achievement");
            client.healthy("completed bank standing");
        }finally{close();}
    }
    public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Path root=Paths.get("temp/achievements-20261002/bank-standing");Files.createDirectories(root);Path directory=Files.createTempDirectory(root,"test-save-");Native950World.getInstance().execute(()->{run(directory);return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementBankStandingAcceptance: "+checks+" checks; "+worldTicks+" actual world ticks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

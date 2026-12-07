package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real completion evaluation and encrypted UI input/output, without a live account. */
public final class Native950AchievementPopupAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private static int count(Native950ProductionThirdPassAcceptance.Fixture f,Native950Packets.Packet packet){
        int n=0;for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p:f.captured)
            if(p.kind==packet.type()&&Arrays.equals(p.body,packet.payload()))n++;
        return n;
    }
    private static boolean open(Native950ProductionThirdPassAcceptance.Fixture f){
        return f.player.getInterfaceManager().getInterfaceParentId(1853)==((1477<<16)|626);
    }
    private static void run()throws Exception{
        Native950AchievementPopup.verify();
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.captureText=true;
            Native950Achievements.refresh(f.player);f.drain();
            check(!open(f),"Initial history backfill stays silent");
            f.player.getSkills().setXp(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,5));
            Native950Achievements.refresh(f.player);f.drain();
            check(open(f),"Newly earned Agility achievement mounts popup in Task Complete host");
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(2228);
            check(count(f,Native950Packets.interfaceText(1853,8,d.name))==1,"Cache achievement name reaches encrypted text packet");
            check(count(f,Native950Packets.interfaceText(1853,9,d.description))==1,"Cache achievement description reaches body beside icon");
            check(d.icon>=0&&count(f,Native950Packets.runClientScript(44,(1853<<16)|6,d.icon))==1,"Cache icon reaches sprite helper");
            int before=count(f,Native950Packets.openSub(1477,626,1853,true));
            Native950Achievements.refresh(f.player);f.drain();
            check(count(f,Native950Packets.openSub(1477,626,1853,true))==before,"Repeated refresh does not reopen earned popup");
            f.nativeButton(1853,1,4,-1);f.drain();check(open(f),"Forged slotted close rejected");
            f.nativeButton(1853,1,-1,-1);f.drain();check(!open(f),"Real native Close input dismisses popup");
            byte[] history=Native950FeatureState.stored(f.player).get(Native950Achievements.TAG);
            f.nativeButton(1853,1,-1,-1);f.drain();
            check(Arrays.equals(history,Native950FeatureState.stored(f.player).get(Native950Achievements.TAG)),"Stale popup input cannot award or change history");

            Native950AchievementPopup.earned(f.player,d);
            Native950AchievementPopup.earned(f.player,Native950AchievementDefinitions.get(2));f.drain();
            check(open(f),"First queued notification displays");
            int second=count(f,Native950Packets.interfaceText(1853,8,"Cook's Assistant"));
            for(int i=0;i<Native950AchievementPopup.DISPLAY_TICKS;i++)Native950AchievementPopup.tick(f.player);
            f.drain();check(open(f)&&count(f,Native950Packets.interfaceText(1853,8,"Cook's Assistant"))==second+1,"Next queued achievement displays after expiry");
            for(int i=0;i<Native950AchievementPopup.DISPLAY_TICKS;i++)Native950AchievementPopup.tick(f.player);
            f.drain();check(!open(f),"Final popup automatically closes and unregisters");

            Native950QuestCompletion.show(f.player,"Test quest","Test reward");
            Native950AchievementPopup.earned(f.player,d);f.drain();
            check(!open(f),"Quest completion screen delays notification");
            Native950QuestCompletion.close(f.player);Native950AchievementPopup.tick(f.player);f.drain();
            check(open(f),"Queued notification resumes after quest screen");
            f.player.getInterfaceManager().registerNativeOpen(1216,1477,626);f.captured.clear();
            Native950AchievementPopup.tick(f.player);f.drain();
            check(f.player.getInterfaceManager().getInterfaceParentId(1216)==((1477<<16)|626)
                    &&count(f,Native950Packets.closeSub(1477,626))==0,"Stale notification cannot close a replacement owner");
        }
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.player.getSkills().setXp(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,5));
            // Simulate first history initialization for an existing character.
            Native950FeatureState.put(f.player,Native950Achievements.TAG,Native950Achievements.encode(new Native950Achievements.History()));
            Native950Achievements.refresh(f.player);f.drain();check(!open(f),"Existing completed progress backfills without popup");
        }
    }
    public static void main(String[] args){
        try{
            Cache.initFlatReadOnly(Paths.get(args[0]));
            System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
            System.out.println("PASS achievement popup: "+checks+" checks.");System.exit(0);
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
}

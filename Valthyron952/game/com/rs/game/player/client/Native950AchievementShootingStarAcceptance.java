package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual scheduled-owner landing, encrypted mining/sprite/shop/title/pet actions, ten distinct stars and save codec.
 * Fixtures provide levels/tools/currency, choose landing site/size and cool stars; layer duration is not shortened. */
public final class Native950AchievementShootingStarAcceptance {
    static int checks,inputs;static Native950DndShootingStar stars;
    static Native950DndShootingStar.Site site;
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    static void tick(Native950QuestTestFixture f,int n){for(int i=0;i<n;i++){stars.worldTick();f.run(1);}}
    static boolean done(Player p,int id){Native950AchievementShootingStar.publish(p);return Native950Achievements.complete(p,id);}
    static void talkDone(Native950QuestTestFixture f){for(int i=0;i<8&&f.dialogue()>0;i++){if(f.dialogue()==1188)break;f.cont();f.run(1);}}
    static void select(Native950QuestTestFixture f,int map,int struct){RS3ClientScriptMap e=RS3ClientScriptMap.getMap(map);int row=-1;
        for(int i=0;i<e.getSize();i++)if(e.getIntValue(i)==struct)row=i;check(row>=0,"Cache customization row "+struct);
        int grid=RS3ClientScriptMap.getMap(5961).getIntValue(GeneralRequirementMap.getMap(struct).getIntValue(2532))&65535;
        f.button(1311,grid,1,row*3,-1);f.run(1);
    }
    static void page(Native950QuestTestFixture f,int slot){
        List<Native950Packets.Packet> ribbon=Arrays.asList(Native950Packets.openSub(1477,65,1431,true));
        Native950World.mirrorBootstrapInterfaces(f.player,ribbon);for(Native950Packets.Packet packet:ribbon)f.channel.write(packet);
        f.button(1431,0,1,1,-1);f.run(1);f.button(1477,715,1,slot,-1);f.run(1);
    }
    static void title(Native950QuestTestFixture f,int struct,int appearance){page(f,19);select(f,5991,struct);f.button(1311,478,1,-1,-1);f.run(1);check(f.player.getAppearence().getTitleId()==appearance,"Earned title applies "+struct);f.button(1477,718,1,1,-1);f.run(1);}
    static NPC pet(){for(NPC n:Native950World.getInstance().nativeNpcs())if(Native950CustomizationsUi.handlesPet(n))return n;return null;}
    static void run()throws Exception{
        stars=Native950DndShootingStar.live();stars.verifyCacheBindings();stars.random=Native950BossRandom.scripted(.99);stars.nextFall=Long.MAX_VALUE;
        for(Native950DndShootingStar.Site candidate:Native950DndShootingStar.SITES)if(candidate.pin.getX()==3231&&candidate.pin.getY()==3156)site=candidate;
        check(site!=null,"Paired Lumbridge swamp site");
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("starland",site.pin.transform(-1,-1,0))){
            int hp=f.player.getHitpoints();Native950DndShootingStar.Star s=stars.land(site,1);
            check(!done(f.player,3618)&&f.player.getNextForceMovement()!=null,"Actual landing starts nondamaging knockdown inside4x4, pending arrival");
            for(int i=0;i<4;i++){com.rs.cores.CoresManager.getNative950Scheduler().tick();f.run(1);}
            check(done(f.player,3618),"Achievement follows actual forced arrival");
            check(f.player.getHitpoints()==hp&&!f.player.matches(site.pin.transform(-1,-1,0)),"Knockdown moves player without damage");
            check(Native950AchievementTitles.owned(f.player,32557),"Starstruck title entitlement");title(f,32557,740);
            try(Native950QuestTestFixture g=f.relog("starland")){check(done(g.player,3618),"Knockdown survives full save codec");Native950CustomizationsUi.bootstrap(g.player);check(g.player.getAppearence().getTitleId()==740,"Saved title restores after normal customization bootstrap");inputs+=g.inputs;}
            inputs+=f.inputs;
        }
        stars.clear();
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("starrefuse",site.pin.transform(-2,-2,0))){
            stars.land(site,1);check(!done(f.player,3618),"Outside4x4 is not knocked out");stars.clear();
            f.move(site.pin.getX(),site.pin.getY(),0);f.player.lock(10);stars.land(site,1);check(!done(f.player,3618),"Busy player refuses landing award");f.player.unlock();stars.clear();
            stars.land(site,1);check(f.player.getNextForceMovement()!=null,"Second actual impact starts movement");
            f.player.setNextWorldTile(site.pin.transform(-4,0,0));for(int i=0;i<4;i++){com.rs.cores.CoresManager.getNative950Scheduler().tick();f.run(1);}
            check(!done(f.player,3618),"Cancelled force movement cannot award landing");stars.clear();
            f.player.getVarsManager().setVarBit(55119,1);check(!done(f.player,3618),"Raw client bit does not replace saved knockdown");
            inputs+=f.inputs;
        }
        Native950QuestTestFixture f=new Native950QuestTestFixture("starsminer",site.pin.transform(-3,0,0));
        try{
            f.level(Skills.MINING,60);f.give(1275,1);
            for(int count=1;count<=10;count++){
                f.player.getDialogueManager().finishDialogue();f.move(site.pin.getX()-3,site.pin.getY(),0);
                Native950DndShootingStar.Star s=stars.land(site,1);f.approach(s.object);
                double before=f.xp(Skills.MINING),bonus=75.0*f.player.getSkills().getLevel(Skills.MINING);f.objectClick(s.object,1,s.object.getId());tick(f,2);
                check(done(f.player,3619)&&f.xp(Skills.MINING)==before+bonus,"Discovery earned before cooldown "+count);
                check(!s.dust.containsKey(f.player.getUsername()),"Cooldown discovery supplies no stardust "+count);
                f.objectClick(s.object,1,s.object.getId());tick(f,2);check(f.xp(Skills.MINING)==before+bonus,"Repeated discovery has no XP duplicate");
                tick(f,200);f.objectClick(s.object,1,s.object.getId());int guard=0;while(!s.released()&&guard++<700)tick(f,1);
                check(s.released()&&s.dust.getOrDefault(f.player.getUsername(),0)>0,"Actual complete600tick mined layer "+count);
                check(Native950Dnd.get(f.player,"star.sprites")==count-1,"Release alone does not count sprite conversation");
                f.approachNpc(s.sprite);f.npcClick(s.sprite,1);f.run(2);talkDone(f);
                check(Native950Dnd.get(f.player,"star.sprites")==count,"Actual sprite claim increments once "+count);
                f.npcClick(s.sprite,1);f.run(2);talkDone(f);check(Native950Dnd.get(f.player,"star.sprites")==count,"Repeated sprite dialogue is idempotent");
                check(done(f.player,3620)==(count==10),"Ten-star threshold "+count);
                if(count==5){inputs+=f.inputs;f= f.relog("starsminer");check(Native950Dnd.get(f.player,"star.sprites")==5,"Halfway progress survives relog");}
            }
            stars.clear();f.player.getDialogueManager().finishDialogue();f.move(3102,3143,2);f.clearInventory();f.give(13727,28000);f.run(1);
            NPC rosalina=Native950Dnd.spawnNpc(31507,new WorldTile(3104,3143,2),0);
            try{
                for(int choice:new int[]{1,1,1,2,3}){
                    f.approachNpc(rosalina);f.npcClick(rosalina,3);f.run(2);check(f.dialogue()==1188,"Actual Rosalina shop menu");f.choose(2);f.run(1);f.choose(choice);f.run(1);talkDone(f);
                }
                check(f.amount(13727)==0&&Native950Dnd.get(f.player,"star.telescope")==3,"Exact28000stardust for five unlocks");
                check(done(f.player,3621),"All three cache shop requirements completed");
                check(!Native950DndShootingStar.unlockTelescope(f.player)&&!Native950DndShootingStar.unlockFlag(f.player,"star.pet",10000,""),"Already owned purchases rejected");
                check(!Native950DndShootingStar.unlockFlag(f.player,"star.pet",1,""),"Caller cannot underprice pet");
                f.itemOption(f.slot(58283),1);f.run(1);check(f.said("The next star will land"),"Actual portable telescope Observe works");
                title(f,32556,739);page(f,23);select(f,7229,30477);f.button(1311,398,1,-1,-1);f.run(1);
                check(pet()!=null&&pet().getId()==31508,"Paid sprite is summoned through actual customization");
                f.button(1477,718,1,1,-1);f.run(1);f.approachNpc(pet());f.npcClick(pet(),1);f.run(2);
                check(pet()!=null&&pet().getId()==31510,"Ten earned stars enable usable retro appearance");
                Native950CustomizationsUi.onLogout(f.player);inputs+=f.inputs;f=f.relog("starsminer");Native950CustomizationsUi.bootstrap(f.player);Native950CustomizationsUi.tick(f.player);
                check(done(f.player,3619)&&done(f.player,3620)&&done(f.player,3621)&&f.player.getAppearence().getTitleId()==739,"All durable progression and title restore");
                check(pet()!=null&&pet().getId()==31510,"Saved retro companion restores");Native950CustomizationsUi.onLogout(f.player);
            }finally{Native950Dnd.despawnNpc(rosalina);}
            inputs+=f.inputs;
        }finally{f.close();stars.clear();}
        discoveryOnly();
    }
    static void discoveryOnly()throws Exception{
        try(Native950QuestTestFixture tag=new Native950QuestTestFixture("startagonly",site.pin.transform(-3,0,0),1);
            Native950QuestTestFixture miner=new Native950QuestTestFixture("starsecond",site.pin.transform(-3,1,0),2);
            Native950QuestTestFixture other=new Native950QuestTestFixture("starbystander",site.pin.transform(-3,2,0),3)){
            Native950DndShootingStar.Star s=stars.land(site,1);
            for(Native950QuestTestFixture p:Arrays.asList(tag,miner)){p.level(Skills.MINING,60);p.give(1275,1);p.approach(s.object);}
            tag.objectClick(s.object,1,s.object.getId());tick(tag,202);miner.objectClick(s.object,1,s.object.getId());
            int guard=0;while(!s.released()&&guard++<700)tick(miner,1);
            check(s.released()&&!s.dust.containsKey(tag.player.getUsername()),"First discoverer has no mined dust while second mines entire star");
            check(!done(miner.player,3619),"Second miner cannot earn first discovery");
            other.approachNpc(s.sprite);other.npcClick(s.sprite,1);other.run(2);talkDone(other);
            check(Native950Dnd.get(other.player,"star.sprites")==0&&other.amount(995)==0,"Uninvolved bystander receives no progress/rewards");
            tag.approachNpc(s.sprite);for(int i=0;i<28;i++)tag.player.getInventory().items.set(i,new Item(1275));tag.run(1);
            tag.npcClick(s.sprite,1);tag.run(2);check(Native950Dnd.get(tag.player,"star.sprites")==0&&!s.claimed.contains(tag.player.getUsername()),"Full inventory keeps reward claim retryable");
            tag.clearInventory();tag.run(1);tag.npcClick(s.sprite,1);tag.run(2);talkDone(tag);
            check(Native950Dnd.get(tag.player,"star.sprites")==1&&tag.amount(995)==35000,"First-discovery-only contributor legitimately claims sprite");
            NPC old=s.sprite;stars.clear();stars.spriteTalk(tag.player,old);check(Native950Dnd.get(tag.player,"star.sprites")==1,"Removed sprite cannot replay reward");
            inputs+=tag.inputs+miner.inputs+other.inputs;
        }finally{stars.clear();}
    }
    public static void main(String[] args)throws Exception{
        try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World.getInstance().execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Shooting Star achievements: "+checks+" checks; "+inputs+" encrypted inputs");System.exit(0);
        }catch(Throwable t){t.printStackTrace();System.exit(1);}
    }
}

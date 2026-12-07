package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Paid encrypted carpet routes, exact applied movement receipt and complete codec round trips. */
public final class Native950AchievementCarpetAcceptance {
    static int checks,inputs;static final List<NPC> merchants=new ArrayList<>();
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static boolean marked(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).containsKey(512<<16);}
    static void clear(Player p){TreeMap<Integer,Integer> m=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));m.remove(512<<16);Native950FeatureState.put(p,301,Native950AchievementEvents.encode(m));Native950AchievementEvents.publish(p);}
    static void menu(Native950QuestTestFixture f,int from,int to){
        f.approachNpc(merchants.get(from));f.sync();f.npcClick(merchants.get(from),from%2==0?3:1);f.run(2);inputs++;
        // DIALOGUE-UI: Talk/Travel opens the Magic Carpet Network window (1928); a destination button pays and departs.
        check(Native950TravelMapUi.isOpen(f.player,1928)&&!(f.player.getDialogueManager().getDialogue() instanceof Native950MagicCarpets.Passage),"Encrypted Talk/Travel opens the carpet network window");
        check(!marked(f.player),"Opening the window does not award");pending=to;
    }
    static int pending=-1;
    static void confirm(Native950QuestTestFixture f){f.button(1928,Native950MagicCarpets.NETWORK.buttons[pending],1,-1,-1);inputs++;}
    static void run()throws Exception{
        Native950AchievementCarpet.verify();Native950MagicCarpets.verifyCacheBindings();
        for(Native950MagicCarpets.Stop s:Native950MagicCarpets.STOPS){Native950Transports.populateRegion(s.anchor.getRegionId());for(NPC n:World.getNPCs())if(n!=null&&n.getId()==s.npc&&n.matches(s.anchor)){merchants.add(n);break;}}
        check(merchants.size()==5,"All five real authored merchants populated");
        try{
            Native950QuestTestFixture f=new Native950QuestTestFixture("carpet-proof",Native950MagicCarpets.STOPS[0].arrival);
            try{
                for(int from=0;from<5;from++)for(int to=0;to<5;to++)if(from!=to){
                    clear(f.player);f.player.setMoneyPouchValue(1000);menu(f,from,to);confirm(f);
                    check(!marked(f.player),"Payment and queued departure do not award before movement");check(f.player.getMoneyPouchValue()==0,"Exact ordinary fare committed");
                    f.run(3);check(f.player.matches(Native950MagicCarpets.STOPS[to].arrival)&&marked(f.player),"Actual paid arrival awards512 route "+from+"->"+to);
                }
                f=f.relog("carpet-saved");check(marked(f.player)&&Native950Achievements.complete(f.player,512),"Whole character codec relog retains awarded task");
            }finally{f.close();}
            for(int mode=0;mode<9;mode++){
                f=new Native950QuestTestFixture("carpet-bad",Native950MagicCarpets.STOPS[0].arrival);
                try{
                    f.player.setMoneyPouchValue(mode==0?999:1000);menu(f,0,1);WorldTile start=new WorldTile(f.player);
                    if(mode==1){f.button(1928,22,1,-1,-1);f.run(1);confirm(f);inputs++;}
                    else if(mode==2){f.move(start.getX()-1,start.getY(),start.getPlane());confirm(f);}
                    else{
                        if(mode==3)f.player.getControlerManager().startControler(new Controller(){public void start(){} });
                        if(mode==5){TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=0;i<Native950AchievementEvents.MAX_ENTRIES;i++)full.put(i+1,1);Native950FeatureState.put(f.player,301,Native950AchievementEvents.encode(full));}
                        confirm(f);
                        if(mode==4)f.player.setNextWorldTile(new WorldTile(Native950MagicCarpets.STOPS[1].arrival));
                        if(mode==6)f.player.getControlerManager().startControler(new Controller(){public void start(){} });
                        if(mode==7){f.player.setNextWorldTile(null);f.run(1);f.move(3181,3043,0);}
                        if(mode==8)f=f.relog("carpet-pend");
                    }
                    f.run(3);check(!marked(f.player),"No award for funds/cancel/move/controller/replacedrequest/fulljournal/changedcontroller/cancelledmovement/logout "+mode);
                    if(mode<=3)check(f.player.getMoneyPouchValue()==(mode==0?999:1000),"Rejected decision does not charge fare "+mode);
                }finally{f.player.getControlerManager().forceStop();f.close();}
            }
            try(Native950QuestTestFixture direct=new Native950QuestTestFixture("carpet-other",Native950MagicCarpets.STOPS[0].arrival)){
                direct.move(3181,3043,0);check(!marked(direct.player),"Unrelated teleport to same destination has no paid source");
            }
        }finally{for(NPC n:merchants){Native950World.getInstance().removeAuthoredNpc(n);World.removeNative950Npc(n);}}
        System.out.println("PASS Native950AchievementCarpetAcceptance "+checks+" checks, "+inputs+" encrypted inputs,2 codec relogs,20 directed paid routes");
    }
    public static void main(String[]args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(600,TimeUnit.SECONDS);System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}

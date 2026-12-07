package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementEsteemAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static void select(Native950QuestTestFixture f,NPC finix,int tier){
        f.approachNpc(finix);f.npcClick(finix,3);f.run(3);
        List<Native950RunespanShop.Offer> offers=Native950RunespanShop.offers(true);int index=-1;
        for(int i=0;i<offers.size();i++)if(offers.get(i).esteem==tier)index=i;
        check(index>=0,"Esteem rank is in the real Finix shop");
        for(int page=0;page<index/3;page++)f.response(1188,23);
        f.response(1188,8+5*(index%3));
    }
    private static void run()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("esteem-test",Native950Runespan.ROOF_EXIT);NPC finix=null;
        try{
            for(NPC n:World.getNPCs())if(n!=null&&n.getId()==Native950Runespan.FINIX_ROOF){finix=n;break;}
            if(finix==null){finix=NPC.createNative950(Native950Runespan.FINIX_ROOF,Native950Runespan.FINIX_ROOF_TILE,1);World.addNative950Npc(finix);World.updateEntityRegion(finix);}
            Native950FeatureState.put(f.player,Native950RunespanPoints.TAG,ByteBuffer.allocate(9).put((byte)1).putInt(211860).putInt(15).array());
            check(Native950RunespanPoints.esteem(f.player)==0&&Native950RunespanPoints.points(f.player)==211860,"Old v1 saves retain points/unlocks and begin without purchased esteem");
            select(f,finix,1);f.response(1188,13);
            check(Native950RunespanPoints.esteem(f.player)==0&&Native950RunespanPoints.points(f.player)==211860,"Cancelled confirmation consumes no points");
            Native950RunespanPoints.setPoints(f.player,14);select(f,finix,1);f.response(1188,8);f.run(1);
            check(Native950RunespanPoints.esteem(f.player)==0&&Native950RunespanPoints.points(f.player)==14,"Insufficient funds cannot award rank");
            Native950RunespanPoints.setPoints(f.player,211860);
            int remaining=211860;int[] increments={15,45,130,370,1000,2800,7500,20000,55000,125000};
            for(int tier=1;tier<=10;tier++){
                check(Native950RunespanPoints.esteemCost(f.player,tier)==increments[tier-1],"Exact discounted price for tier "+tier);
                select(f,finix,tier);f.response(1188,9);
                check(Native950RunespanPoints.esteem(f.player)==tier-1,"Malformed confirmation cannot purchase");
                f.response(1188,8);f.run(1);remaining-=increments[tier-1];Native950Achievements.refresh(f.player);
                check(Native950RunespanPoints.esteem(f.player)==tier&&Native950RunespanPoints.points(f.player)==remaining,"Rank and payment committed together "+tier);
                check((Native950RunespanPoints.read(f.player)[1]&15)==15,"Esteem preserves all prior shop unlocks");
                check(Native950Achievements.complete(f.player,2826)==(tier==10),"Only rank 1 completes Master Finix");
                f.response(1188,8);f.run(1);check(Native950RunespanPoints.points(f.player)==remaining,"Replayed confirmation cannot charge twice");
                f=f.relog("esteem-save");Native950Achievements.refresh(f.player);
                check(Native950RunespanPoints.esteem(f.player)==tier&&Native950RunespanPoints.points(f.player)==remaining&&f.player.getVarsManager().getBitValue(16529)==tier,"Every rank survives actual save/relog and UI restore");
            }
            check(Native950RunespanPoints.points(f.player)==0,"All ten ranks cost exactly 211860 total");
            Native950RunespanPoints.setPoints(f.player,100);select(f,finix,1);f.response(1188,8);f.run(1);
            check(Native950RunespanPoints.esteem(f.player)==10&&Native950RunespanPoints.points(f.player)==100,"Buying a lower rank cannot downgrade or charge");
            Native950FeatureState.put(f.player,Native950RunespanPoints.TAG,null);Native950RunespanPoints.setPoints(f.player,211860);
            select(f,finix,10);f.response(1188,8);f.run(1);Native950Achievements.refresh(f.player);
            check(Native950RunespanPoints.points(f.player)==0&&Native950Achievements.complete(f.player,2826),"Direct rank 1 purchase pays cumulative price and earns achievement");
        }finally{f.close();if(finix!=null)World.removeNPC(finix);}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Master Finix esteem, "+checks+" real shop-input, price, purchase, old-save and relog checks");System.exit(0);
    }
}

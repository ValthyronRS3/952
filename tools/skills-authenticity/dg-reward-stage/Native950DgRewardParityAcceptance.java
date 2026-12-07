package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;

/** Pinned native933 arithmetic examples and independent integer scale sequence. */
public final class Native950DgRewardParityAcceptance {
    static int checks;
    static void check(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950QuestPinFile.verify("/native950/dg-reward-math-950.properties");
        check(Native950DungeoneeringRewards.penaltyFactor(0,4)==0.19,"Low and four deaths use0.25*0.76, not summed0.01");
        check(Native950DungeoneeringRewards.finalXp(1,1,0,0,4,0,0,3,3,0)==57,"Native scale example floor1 low four deaths yields57XP");
        check(Native950DungeoneeringRewards.finalXp(1,1,0,0,4,0,0,3,3,0,1,1,12)==66,"Twelve earned mitigation stacks raise four-death factor to88percent");
        check(Native950DungeoneeringRewards.deathBasisPoints(1,12)==10000,"Mitigation cannot turn deaths into bonus XP");
        check(Native950DungeoneeringRewards.deathBasisPoints(50,50)==8800,"Death and mitigation caps are independent");
        check(Native950DungeoneeringRewards.roomFraction(1,3)==3333&&Native950DungeoneeringRewards.bonusRoomsBasisPoints(2,1,3)==11998,"Two native room scales retain integer truncation");
        int[] sizes={0,25000,50000},solo={7500,15000,30000},roomMax={6000,11000,36000},mobRange={2000,3000,4000},gap={2500,5000,10000};
        for(int size=0;size<3;size++)for(int low=0;low<2;low++)for(int deaths=0;deaths<=6;deaths++)for(int reduction:new int[]{0,1,6,12})for(int party:new int[]{1,2,5}){
            int built=party==1?1:party-1;
            // Fixture: 2/7 bonus rooms, 3/9 mobs, four pre-existing floor-boost stacks.
            int rooms=(2*10000/7)*roomMax[size]/10000,mobs=-1000+(3*5*mobRange[size])/(9*4);
            int diff=party==1?solo[size]:-gap[size];long value=10000+sizes[size]+rooms+diff+mobs+10000;
            value=value*(low==0?2500:10000)/10000;
            value=value*Math.min(10000,10000-Math.min(4,deaths)*600+reduction*100)/10000;
            int expected=(int)(value*30206/10000);
            int got=Native950DungeoneeringRewards.finalXp(60,120,size,low,deaths,2,7,3,9,4,party,built,reduction);
            check(got==expected,"933 scale parity size"+size+" complexity"+low+" deaths"+deaths+" mitigation"+reduction+" party"+party);
            check(Native950DungeoneeringRewards.tokens(got)==expected/5,"Exactly20percent tokens from final integer reward");
        }
        check(Native950DungeoneeringRewards.finalXp(60,120,2,1,0,4,4,10,10,12)==480275,"Max clean solo large reward remains480275");
        System.out.println("PASS Native950DgRewardParityAcceptance: "+checks+" pinned933 reward checks");
    }
}

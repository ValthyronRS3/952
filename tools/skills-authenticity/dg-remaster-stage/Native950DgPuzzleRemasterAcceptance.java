package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.Random;

/** Actual-party caps plus native encrypted completion of the affected puzzle families. */
public final class Native950DgPuzzleRemasterAcceptance {
    static void check(boolean ok,String label){Native950DgPass2Acceptance.check(ok,label);}
    public static void main(String[] args){
        System.setProperty("dg.only","remaster,puzzles");
        System.setProperty("dg.puzzles","1,2,3,4,6,7,9,11,13,14");
        Native950DgPass2Acceptance.main(args);
    }
    static Native950DgPuzzle probe(Native950DgFloor f,int type,boolean critical,boolean highest){
        Native950DgLayout.Room room=new Native950DgLayout.Room(null,0,0);room.crit=critical;
        Native950DgPuzzle puzzle=new Native950DgPuzzle(f,new Native950DgFloor.RoomState(room),type,0){void open(){}};
        puzzle.random=new Random(){@Override public int nextInt(int bound){return highest?bound-1:0;}};
        return puzzle;
    }
    static void requirements(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b){
        Player pa=a.player,pb=b.player;
        a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));Native950DgPass2Acceptance.safe(pa,1);
        check(Native950DgParty.form(pa).startsWith("You form"),"Cap fixture forms an actual party");
        check(Native950DgParty.invite(pa,pb.getDisplayName()).startsWith("You invite")&&Native950DgParty.accept(pb).startsWith("You join"),"Second member joins through actual party ownership");
        Native950Dungeoneering.startFloor(pa,1,Native950DungeoneeringRewards.COMPLEXITY_LOW,0,Native950DgParty.members(pa),-1,471L);
        Native950DgPass2Acceptance.safe(pa,3);
        Native950DgFloor f=Native950DgPass2Acceptance.floor(pa);
        check(f!=null&&Native950DgPass2Acceptance.floor(pb)==f&&f.members.size()==2,"Both party members own the same generated floor");
        int[] types={1,2,3,4,6,7,9,11,13};
        int[][] levels={{1,1},{5,17},{77,91},{120,120}};
        for(int[] pair:levels){
            for(int skill=0;skill<Skills.SKILL_NAME.length;skill++){
                Native950KingBlackDragonAcceptance.level(pa,skill,Math.min(pair[0],Skills.getLevelCap(skill)));
                Native950KingBlackDragonAcceptance.level(pb,skill,Math.min(pair[1],Skills.getLevelCap(skill)));
            }
            for(int type:types)for(boolean critical:new boolean[]{false,true})for(boolean highest:new boolean[]{false,true}){
                Native950DgPuzzle z=probe(f,type,critical,highest);
                boolean valid=true;
                for(int skill=0;skill<Skills.SKILL_NAME.length;skill++){
                    int best=Math.max(pa.getSkills().getLevelForXp(skill),pb.getSkills().getLevelForXp(skill));
                    int required=z.requirement(skill);
                    valid&=required>=1&&required<=best&&required<=Skills.getLevelCap(skill)&&required==z.requirement(skill);
                }
                check(valid,Native950DgPuzzles.name(type)+" base-level cap for party "+pair[0]+"/"+pair[1]+", critical="+critical+", high-roll="+highest);
            }
        }
        Native950KingBlackDragonAcceptance.level(pa,Skills.FISHING,5);Native950KingBlackDragonAcceptance.level(pb,Skills.FISHING,17);
        pa.getSkills().set(Skills.FISHING,99);
        Native950DgPuzzle z=probe(f,Native950DgPuzzles.FISHING_FERRET,false,true);
        check(z.requirement(Skills.FISHING)==17,"A temporary boost does not inflate the party's base-level requirement");
        check(z.has(pa,Skills.FISHING)&&z.has(pb,Skills.FISHING),"A boosted lower member and the natural highest member can both pass");
        pa.getSkills().set(Skills.FISHING,5);pb.getSkills().set(Skills.FISHING,16);
        check(!z.has(pa,Skills.FISHING)&&!z.has(pb,Skills.FISHING),"Live drained levels still enforce the capped requirement");
        Native950KingBlackDragonAcceptance.level(pa,Skills.RUNECRAFTING,1);Native950KingBlackDragonAcceptance.level(pb,Skills.RUNECRAFTING,1);
        check(probe(f,Native950DgPuzzles.CRYSTAL,false,true).requirement(Skills.RUNECRAFTING)==106,"Unlisted Crystal puzzle retains its existing requirement policy");
        Native950Dungeoneering.travel(pb);Native950Dungeoneering.travel(pa);Native950DgPass2Acceptance.safe(pa,3);
        Native950DgParty.leave(pb);Native950DgParty.leave(pa);
        check(f.ended,"Cap fixture retires the real shared floor");
        for(Player p:new Player[]{pa,pb})for(int skill=0;skill<Skills.SKILL_NAME.length;skill++)Native950KingBlackDragonAcceptance.level(p,skill,99);
    }
}

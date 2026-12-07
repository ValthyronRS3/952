package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Attempt-local evidence from owned AoD actors and committed impacts. */
final class Native950AchievementAod {
    private static final int[] IDS={1374,3751,3752,3753,3754,3755,3756,3757,3758,3759,3760,3761,3762,3763,3764,3765,3766,3767,3768,3769,3770,3771};
    private static final int[] BITS={37136,57330,57331,57332,57548,57549,57550,57551,57552,57553,57554,57555,57556,57557,57558,57559,57560,57561,57562,57563,57564,57565};
    private static final class Member {
        final Channel channel; boolean invalid;
        Member(Player p){channel=p.getRealChannel();}
    }
    final Native950AodRun run;
    private final Map<Player,Member> members=new IdentityHashMap<>();
    private final List<BladeWave> waves=new ArrayList<>();
    private boolean active,consumed,reaverDamage,iceDamage,smokeBurst,smokeConsumed,lockdownMany,bladeDamage,iceFreed,bombOutside,teamDeath;
    private int absorbed,phaseOneAbsorbed,weakMages,strongMages,lateMages,pillars;
    private long firstPillar=-1,lastPillar=-1;
    Native950AchievementAod(Native950AodRun run){this.run=run;}
    static void verify(){for(int i=0;i<IDS.length;i++){
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(IDS[i]);
        int found=0;
        if(d!=null)for(Native950AchievementDefinitions.Condition c:d.completion)
            if(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.target==1&&Arrays.equals(c.ids,new int[]{BITS[i]}))found++;
        if(found!=1)throw new IllegalStateException("Changed AoD achievement binding "+IDS[i]);
    }}
    void begin(){active=!run.battle.practice();for(Player p:run.entrants)members.put(p,new Member(p));observe();}
    private boolean present(Player p){return p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950BossInstances.of(p)==run.session&&run.inArena(p);}
    void observe(){if(!active||consumed)return;for(Map.Entry<Player,Member> e:members.entrySet()){
        Player p=e.getKey();Member m=e.getValue();if(p.isDead())teamDeath=true;
        if(m.channel!=p.getRealChannel()||!present(p))m.invalid=true;
    }}
    void left(Player p,Native950BossFight.Leave why){if(!active||consumed)return;Member m=members.get(p);if(m==null)return;
        if(why==Native950BossFight.Leave.DEATH)teamDeath=true;
        WorldTile next=p.getNextWorldTile();
        if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT||!present(p)||next!=null&&!run.inArena(next))m.invalid=true;
    }
    void death(Player p){if(active&&members.containsKey(p)){teamDeath=true;members.get(p).invalid=true;}}
    static boolean owned(Native950AodActors.Actor actor,Native950BossFight f,boolean dead){return actor!=null&&f!=null
        &&actor.npc==f.npc()&&f.encounter()==actor&&f==actor.fight()&&f.battle()==actor.run.battle
        &&Native950BossBattle.of(actor.npc)==actor.run.battle&&actor.run.started&&!actor.run.finished&&!actor.run.battle.closed()
        &&actor.npc.isDead()==dead&&!Native950AchievementImpact.failed(f);}
    static void damaged(Native950BossFight f,int actual){if(actual<=0||f==null||!(f.encounter() instanceof Native950AodActors.Reaver))return;
        Native950AodActors.Reaver r=(Native950AodActors.Reaver)f.encounter();
        if(r.npc==f.npc()&&r.run.reavers.contains(r)&&Native950BossBattle.of(r.npc)==r.run.battle&&!r.run.finished)r.run.achievement.reaverDamage=true;
    }
    void reaver(Native950AodActors.Reaver r){if(!owned(r,r.fight(),false)||!run.reavers.contains(r))return;
        absorbed++;if(run.nex!=null&&run.nex.phase==0)phaseOneAbsorbed++;
    }
    void mage(Native950AodActors.Praesul m){if(!owned(m,m.fight(),true)||!run.mages.contains(m))return;
        int bit=1<<m.ordinal;if(m.weak)weakMages|=bit;else strongMages|=bit;
        // The Wiki walkthrough defines "phase 4" here as reaching the 600,000 LP gate.
        if(run.nex!=null&&run.nex.phase>=2&&run.nex.fight().lifePoints()<=600000)lateMages|=bit;
    }
    void pillar(Native950AodActors.Crystal c){if(!owned(c,c.fight(),true)||run.crystals[c.ordinal]!=c)return;
        int bit=1<<c.ordinal;if((pillars&bit)!=0)return;pillars|=bit;
        long now=Native950BossClock.now();if(firstPillar<0)firstPillar=now;lastPillar=now;
    }
    void freed(Native950AodActors.Icicle c){if(owned(c,c.fight(),true)&&run.icicles.contains(c))iceFreed=true;}
    void smoke(boolean grabbed){if(grabbed)smokeConsumed=true;else smokeBurst=true;}
    void lockdown(Collection<Player> caught){if(caught.size()>1)lockdownMany=true;}
    void bomb(WorldTile tile){if(!tile.withinDistance(run.tile(2848,1824),2))bombOutside=true;}
    Native950BossFight.Result hit(Player p,String name,Native950BossAttack.Type type,Native950BossAttack.Hardness hardness,int damage){
        return Native950AchievementImpact.resolve(run.nex==null?null:run.nex.fight(),()->{
            Native950BossAttack.Builder attack=Native950BossAttack.of(type).name(name).accuracy(Native950BossAttack.Accuracy.ALWAYS).range(damage,damage);
            if(damage>Native950BossAttack.DISPLAY_MAX)attack.oversized();
            if(hardness!=null)attack.hardness(hardness);
            Native950BossFight.Result result=run.battle.hazardHit(p,attack.build());
            if(result.applied()&&!result.missed()&&result.lifePoints()>0){
                if("Icicle slam".equals(name))iceDamage=true;
                if("Smoke Blades".equals(name))bladeDamage=true;
            }
            return result;
        });
    }
    /** Each member must receive every pulse from one continuous blade, including zero-damage mitigation. */
    final class BladeWave {
        final int northX,eastY;final long born,until;int pulses;
        final Map<Player,Integer> masks=new IdentityHashMap<>();
        final boolean north,east;
        BladeWave(int x,int y){northX=x;eastY=y;north=x>2831&&x<2865;east=y>1807&&y<1841;
            born=Native950BossClock.now();until=born+21;for(Player p:members.keySet())masks.put(p,(north?1:0)|(east?2:0));}
        void pulse(){if(run.finished||Native950BossClock.now()<=born)return;pulses++;
            for(Player p:run.players()){
                WorldTile s=run.source(p);boolean n=north&&s.getX()>=northX-1&&s.getX()<=northX&&s.getY()>=1807&&s.getY()<=1841;
                boolean e=east&&s.getY()>=eastY-1&&s.getY()<=eastY&&s.getX()>=2831&&s.getX()<=2865;
                int accepted=0;
                if(n){Native950BossFight.Result r=hit(p,"Smoke Blades",Native950BossAttack.Type.MAGIC,null,2000);if(r.applied()&&!r.missed())accepted|=1;}
                if(e){Native950BossFight.Result r=hit(p,"Smoke Blades",Native950BossAttack.Type.MAGIC,null,2000);if(r.applied()&&!r.missed())accepted|=2;}
                if(masks.containsKey(p))masks.put(p,masks.get(p)&accepted);
            }
            for(Player p:masks.keySet())if(!present(p))masks.put(p,0);
            if(north)for(int x=northX-1;x<=northX;x++)for(int y=1807;y<=1841;y++)Native950BossPresentation.tileGraphic(run.tile(x,y),6535);
            if(east)for(int y=eastY-1;y<=eastY;y++)for(int x=2831;x<=2865;x++)Native950BossPresentation.tileGraphic(run.tile(x,y),6535);
        }
        boolean tanked(){for(int mask:masks.values())if(mask==0)return false;return pulses==20&&!masks.isEmpty();}
    }
    void blades(int northX,int eastY){BladeWave wave=new BladeWave(northX,eastY);waves.add(wave);}
    void tick(){observe();for(BladeWave wave:waves)if(Native950BossClock.now()<wave.until)
        Native950AchievementImpact.resolve(run.nex==null?null:run.nex.fight(),()->{wave.pulse();return null;});}
    void completed(Native950BossFight f){
        if(!active||consumed||run.finished||run.battle.practice()||run.battle.closed()||run.nex==null||run.nex.fight()!=f
            ||f.encounter()!=run.nex||f.npc()!=run.nex.npc||!f.npc().isDead()||Native950BossBattle.of(f.npc())!=run.battle
            ||run.nex.phase!=3||run.crystalIndex!=4||pillars!=15||(weakMages|strongMages)!=15||Native950AchievementImpact.failed(f))return;
        observe();consumed=true;verify();
        final List<Player> recipients=new ArrayList<>();Map<Player,Integer> ranking=Native950BossLoot.ranking(run.battle,f.npc());
        for(Map.Entry<Player,Member> e:members.entrySet())if(!e.getValue().invalid&&present(e.getKey())&&ranking.containsKey(e.getKey()))recipients.add(e.getKey());
        int count=members.size();long ticks=run.battle.startTick()<0?-1:run.battle.recordTicks();
        boolean tanked=true;for(BladeWave wave:waves)if(!wave.tanked())tanked=false;
        boolean[] ok=new boolean[IDS.length];
        if(count>0&&count<=7){
            ok[0]=!reaverDamage;ok[1]=ticks>=0&&ticks<250;ok[2]=ticks>=0&&ticks<135;ok[3]=ticks>=0&&ticks<110;
            ok[4]=!iceDamage;ok[5]=!smokeBurst;ok[6]=firstPillar>=0&&lastPillar-firstPillar<=25;
            ok[7]=weakMages==15;ok[8]=!lockdownMany;ok[9]=!bladeDamage;ok[10]=absorbed==0;
            ok[12]=!iceFreed;ok[13]=!smokeConsumed;ok[14]=lateMages==15;ok[15]=strongMages==15;
            ok[16]=tanked;ok[17]=phaseOneAbsorbed>=5;ok[18]=!bombOutside;
            ok[11]=count<=5&&!teamDeath;for(int i=4;i<=10;i++)ok[11]&=ok[i];
            ok[19]=count<=5&&!teamDeath;for(int i=12;i<=18;i++)ok[19]&=ok[i];
            ok[20]=count<=2;ok[21]=count==1;
        }
        Runnable award=()->{for(Player p:recipients)for(int i=0;i<IDS.length;i++)if(ok[i]){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(IDS[i]);
            for(int step=0;step<d.completion.size();step++)if(d.completion.get(step).kind==Native950AchievementDefinitions.Kind.VARBIT)
                Native950AchievementEvents.mark(p,IDS[i],step);
        }};
        if(!Native950AchievementImpact.afterReceipts(run.battle,award))award.run();
    }
}

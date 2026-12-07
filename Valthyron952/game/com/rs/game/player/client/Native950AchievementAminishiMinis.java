package com.rs.game.player.client;

import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import io.netty.channel.Channel;

/** Wiki37184726/742/766/768/792/747: receipts from admission, actual hits and Death's office. */
final class Native950AchievementAminishiMinis {
    private static final Object ENTRY=new Object(),DEATH=new Object(),PULVERISE=new Object();
    private static final int[] IDS={1443,1444,1445,1446,1447,1477};
    private static final int[] BITS={41013,41027,41026,41036,41039,41028};
    private static final String[] NAMES={"Aminishi? Completed It, Mate","Died by the Blade!","Oops! Wrong Cult!","The Purple Dart","What Does Monster Examine Say About His Combat Level?","I'll Pulverise You!"};
    private static final int[] HAM={4302,4298,4300,4308,4310,4304};
    private static final int[] SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_CAPE};
    private static final class Arrival {
        final Channel channel;final Native950AminishiRun run;final long tick;
        Arrival(Player p,Native950AminishiRun r){channel=p.getRealChannel();run=r;tick=Native950BossClock.now();}
    }
    private static final class Timing {
        final Native950AminishiMasuta owner;final int generation;final Channel channel;
        long player=-1,boss=-2;
        Timing(Player p,Native950AminishiMasuta m){owner=m;generation=m.generation;channel=p.getRealChannel();}
    }
    static void verify(){
        for(int i=0;i<IDS.length;i++){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(IDS[i]);
            int count=i==0?13:1;
            if(d==null||d.removed||!NAMES[i].equals(d.name)||d.completion.size()!=count)throw new IllegalStateException("Changed Aminishi achievement "+IDS[i]);
            for(int j=0;j<count;j++){
                Native950AchievementDefinitions.Condition c=d.completion.get(j);
                if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||c.ids.length!=1||c.ids[0]!=BITS[i]+j)throw new IllegalStateException("Changed Aminishi completion "+IDS[i]+":"+j);
            }
        }
    }
    private static boolean connected(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean eligible(Native950AminishiRun r,Player p,boolean alive){
        return r!=null&&connected(p)&&(!alive||!p.isDead())&&!r.battle.closed()&&!r.battle.practice()
            &&Native950BossInstances.of(p)==r.session&&r.session.members().contains(p)&&r.session.instance().containsTile(p)
            &&Native950QuestRegistry.status(p,224)==2;
    }
    private static boolean ham(Player p){for(int i=0;i<HAM.length;i++)if(p.getEquipment().getItems().get(SLOTS[i])==null||p.getEquipment().getItems().get(SLOTS[i]).getId()!=HAM[i])return false;return true;}
    static void entered(Native950AminishiRun r,Player p){
        p.getTemporaryAttributtes().remove(ENTRY);
        if(connected(p)&&!p.isDead()&&!r.battle.practice()&&ham(p)&&Native950QuestRegistry.status(p,224)==2)p.getTemporaryAttributtes().put(ENTRY,new Arrival(p,r));
    }
    static void tick(Player p){
        Object value=p.getTemporaryAttributtes().get(ENTRY);
        if(value instanceof Arrival){Arrival a=(Arrival)value;
            if(!connected(p)||p.getRealChannel()!=a.channel||Native950BossClock.now()-a.tick>10||Native950BossInstances.of(p)!=a.run.session){p.getTemporaryAttributtes().remove(ENTRY);}
            else if(a.run.session.instance().containsTile(p)){p.getTemporaryAttributtes().remove(ENTRY);if(eligible(a.run,p,true)&&ham(p))Native950AchievementEvents.mark(p,1445,0);}
        }
        value=p.getTemporaryAttributtes().get(DEATH);
        if(value instanceof Arrival){Arrival a=(Arrival)value;Native950Instances.Instance office=Native950DeathsOffice.officeOf(p);
            if(!connected(p)||p.getRealChannel()!=a.channel||Native950BossClock.now()-a.tick>100||!p.isDead()&&!Native950Death.officePending(p)&&office==null){p.getTemporaryAttributtes().remove(DEATH);}
            else if(!p.isDead()&&office!=null&&!office.released()&&office.containsTile(p)){
                p.getTemporaryAttributtes().remove(DEATH);if(Native950QuestRegistry.status(p,224)==2)Native950AchievementEvents.mark(p,1444,0);
            }
        }
    }
    static void logout(Player p){p.getTemporaryAttributtes().remove(ENTRY);p.getTemporaryAttributtes().remove(DEATH);p.getTemporaryAttributtes().remove(PULVERISE);}
    static boolean owned(Native950AminishiMob m,Native950BossFight f){
        return m!=null&&f!=null&&m.f==f&&f.encounter()==m&&f.battle()==m.run.battle&&!m.run.battle.closed()
            &&Native950BossBattle.of(f.npc())==m.run.battle&&m.index>=0&&m.run.actors.get(m.index)==f.npc()&&f.npc().getId()==m.npcId;
    }
    static void damaged(Native950BossFight f,Native950BossFight.Incoming hit,int actualEngineHp){
        if(f==null||hit==null||actualEngineHp<=0||hit.absorbed()||hit.source()==null)return;
        Player p=hit.source();
        if(f.encounter() instanceof Native950AminishiMob){Native950AminishiMob m=(Native950AminishiMob)f.encounter();
            if(!owned(m,f)||!m.mini||m.index<280||m.index>=293||(m.run.progress.minibosses&(1<<(m.index-280)))==0||!eligible(m.run,p,true))return;
            if(m.npcId==25620&&actualEngineHp>900)Native950AchievementEvents.mark(p,1447,0);
            if(m.npcId==25628&&f.npc().isDead())m.eliteDartFinish=hit.style()==1&&hit.weaponId()==43068
                &&(hit.kind()==Native950BossFight.Kind.BASIC||hit.kind()==Native950BossFight.Kind.ABILITY||hit.kind()==Native950BossFight.Kind.DOT);
        }else if(f.encounter() instanceof Native950AminishiMasuta&&hit.kind()==Native950BossFight.Kind.ABILITY&&"Pulverise".equals(hit.ability())){
            timing((Native950AminishiMasuta)f.encounter(),f,p,true);
        }
    }
    static void landed(Native950BossFight f,Player p,Native950BossAttack attack,Native950BossFight.Result result){
        if(f==null||p==null||attack==null||result==null||!result.applied()||result.missed())return;
        if(f.encounter() instanceof Native950AminishiMob){Native950AminishiMob m=(Native950AminishiMob)f.encounter();
            if(owned(m,f)&&(m.npcId==25608||m.npcId==25609)&&result.killed()&&!result.revived()&&p.isDead()&&eligible(m.run,p,false)&&Native950Death.officePending(p))
                p.getTemporaryAttributtes().put(DEATH,new Arrival(p,m.run));
        }else if(f.encounter() instanceof Native950AminishiMasuta&&"Pulverise".equals(attack.name()))timing((Native950AminishiMasuta)f.encounter(),f,p,false);
    }
    private static void timing(Native950AminishiMasuta m,Native950BossFight f,Player p,boolean player){
        if(m.f!=f||!m.started||m.done||m.phase!=1||m.run.actors.get(278)!=f.npc()||Native950BossBattle.of(f.npc())!=m.run.battle||!eligible(m.run,p,true)||!m.arena(f).contains(p)||Native950AchievementImpact.failed(f))return;
        Object value=p.getTemporaryAttributtes().get(PULVERISE);Timing t=value instanceof Timing?(Timing)value:null;
        if(t==null||t.owner!=m||t.generation!=m.generation||t.channel!=p.getRealChannel()){t=new Timing(p,m);p.getTemporaryAttributtes().put(PULVERISE,t);}
        if(player)t.player=f.now();else t.boss=f.now();
        if(t.player==t.boss)Native950AchievementEvents.mark(p,1477,0);
    }
    private Native950AchievementAminishiMinis(){}
}

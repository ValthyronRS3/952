package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.*;

/** Mechanic challenges with accepted kill credit; observations never complete a task by themselves. */
final class Native950AchievementCombat {
    static final int WAVE_STARTED=1,WAVE_RESUMED=2,CRYSTAL=4,TENTACLE=8,HEALER=16,BAD_PRAYER=32;
    private static final Set<String> BOSSES=new HashSet<String>(Arrays.asList("legiones","the-magister","rise-of-the-six",
            "giant-mole","king-black-dragon","kalphite-queen","exiled-kalphite-queen","har-aken","tztok-jad","kalphite-king","nex","vorago"));
    static final class CleanRule {
        final String boss;final int task;final boolean solo;final String[] attacks;
        CleanRule(String boss,int task,boolean solo,String...attacks){this.boss=boss;this.task=task;this.solo=solo;this.attacks=attacks;}
    }
    static final CleanRule[] CLEAN={
        new CleanRule("legiones",3735,true,"Lightning centre","Lightning middle","Lightning edge"),
        new CleanRule("the-magister",3741,false,"Unstable mixture"),
        new CleanRule("rise-of-the-six",3796,false,"Portal Dash explosion"),
        new CleanRule("rise-of-the-six",3797,false,"Bombard"),
        new CleanRule("rise-of-the-six",3798,false,"Hurricane"),
        new CleanRule("rise-of-the-six",3799,false,"Lightning Conductor","Turret of Fire"),
        new CleanRule("rise-of-the-six",3800,false,"Whack"),
        new CleanRule("rise-of-the-six",3801,false,"Deathcopter"),
        new CleanRule("rise-of-the-six",3802,false,"Impale bleed","Warspear removal")
    };
    static final class Trace {
        final Set<Integer> failed=new HashSet<Integer>();
        final Set<Player> fireProtected=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        final Map<Player,WorldTile> origins=new IdentityHashMap<Player,WorldTile>();
        final Set<Player> moved=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        final Set<Player> defensives=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        boolean prayerUsed;
        boolean moleStunned,siphonInterrupted,mixtureHit,mixturePending,corrupted;
        int guardians,lastBrother=-1;
    }
    static Trace trace(Native950BossBattle b){
        if(b==null||b.key()==null||b.closed())return null;
        if(b.achievementCombat!=null)return b.achievementCombat;
        String key=b.key().key;
        if(!BOSSES.contains(key))return null;
        if(b.achievementCombat==null){
            b.achievementCombat=new Trace();
            for(Player p:b.roster().members())b.achievementCombat.origins.put(p,new WorldTile(p));
            for(Player p:b.participants().keySet())b.achievementCombat.origins.put(p,new WorldTile(p));
        }
        return b.achievementCombat;
    }
    static void started(Native950BossBattle b){
        Trace t=trace(b);if(t!=null&&"nex".equals(b.key().key)){
            for(Player p:b.roster().members())prayer(p,b);
            for(Player p:b.participants().keySet())prayer(p,b);
        }
    }
    static void prayer(Player p,Native950BossBattle b){
        if(p!=null&&b!=null&&b.startTick()>=0&&"nex".equals(b.key().key)&&p.getPrayer().hasPrayersOn()){
            Trace t=trace(b);if(t!=null)t.prayerUsed=true;
        }
    }
    static void prayerActivated(Player p){
        if(p==null||!p.isNative950())return;
        for(Native950BossBattle b:Native950BossBattle.live())if(b.roster().contains(p)||b.participants().containsKey(p))prayer(p,b);
    }
    static void defensive(Player p){
        if(p==null||!p.isNative950())return;
        for(Native950BossBattle b:Native950BossBattle.live())if(b.startTick()>=0&&"vorago".equals(b.key().key)
                &&(b.roster().contains(p)||b.participants().containsKey(p))){Trace t=trace(b);if(t!=null)t.defensives.add(p);}
    }
    static boolean startsClock(Native950BossBattle b,NPC n){
        if(b==null||b.key()==null||b.startTick()>=0)return true;
        String key=b.key().key;
        if("kalphite-queen".equals(key))return n!=null&&(n.getId()==1158||n.getId()==1160);
        if("giant-mole".equals(key))return n!=null&&b.key().kills(n.getId());
        return true;
    }
    static void attacking(Native950BossBattle b,Player p){
        if(b!=null&&b.key()!=null&&"legiones".equals(b.key().key)&&p!=null)trace(b).origins.putIfAbsent(p,new WorldTile(p));
    }
    static void failed(Native950BossBattle b,int task){Trace t=trace(b);if(t!=null)t.failed.add(task);}
    static void landed(Native950BossBattle b,Native950BossFight f,Player p,Native950BossAttack attack,boolean missed){
        Trace t=trace(b);if(t==null||missed)return;
        String key=b.key().key;
        for(CleanRule rule:CLEAN)if(rule.boss.equals(key))for(String name:rule.attacks)if(name.equals(attack.name()))t.failed.add(rule.task);
        if("king-black-dragon".equals(key)&&attack.dragonfireTier()!=null
                &&(Native950Dragonfire.shield(p)||Native950Dragonfire.protection(p)>0))t.fireProtected.add(p);
        if("tztok-jad".equals(key)&&f!=null&&f.npc().getId()==2745
                &&("Claw swipe".equals(attack.name())||"Boulder".equals(attack.name())||"Fireball".equals(attack.name()))
                &&!Native950CombatPrayer.protecting(p,attack.type().ordinal()))waveFlag(p,key,BAD_PRAYER);
    }
    static void moved(Player p){
        if(p==null||!p.isNative950())return;
        checkLocation(p);
        for(Native950BossBattle b:Native950BossBattle.live()){
            Trace t=b.achievementCombat;if(t==null||!"legiones".equals(b.key().key))continue;
            WorldTile origin=t.origins.get(p);if(origin!=null&&!origin.matches(p))t.moved.add(p);
        }
    }
    static boolean inAscension(Player p){
        Native950BossInstances.Session session=Native950BossInstances.of(p);
        return session!=null&&"legiones".equals(session.key())&&session.instance().contains(p)
                ||p.getPlane()==1&&p.getX()>=960&&p.getX()<=1215&&p.getY()>=576&&p.getY()<=703;
    }
    static void checkLocation(Player p){
        int progress=p.getVarsManager().getBitValue(37117);
        if(progress>0&&progress<63&&!inAscension(p))Native950AchievementEvents.legioTrip(p,-1);
    }
    static void died(Native950BossFight f,boolean rewarded){
        if(f==null||!rewarded)return;Native950BossBattle b=f.battle();Trace t=trace(b);if(t==null)return;
        int id=f.npc().getId();String key=b.key().key;
        if("kalphite-queen".equals(key)&&id==1157&&b.startTick()>=0)t.guardians++;
        if("the-magister".equals(key)&&id==24765)for(Player p:b.roster().members())if(p.getSophanemCorruption()>=50)t.corrupted=true;
        if("har-aken".equals(key)&&(id==15209||id==15210))for(Player p:b.roster().members())waveFlag(p,key,TENTACLE);
        if("tztok-jad".equals(key)&&id==2746)for(Player p:b.roster().members())waveFlag(p,key,HEALER);
    }
    static void waveStarted(Player p,String key,int wave){
        if(!waveKey(key))return;int old=waveFlags(p,key);
        int next=old|WAVE_STARTED;
        if(old!=0||wave>1)next|=WAVE_RESUMED;
        // Old saved runs did not retain challenge evidence; never retroactively award an unknown clean run.
        if(old==0&&wave>1)next|=TENTACLE|HEALER|BAD_PRAYER;
        Native950BossState.setInt(p,key,14,0,next);
    }
    static int waveFlags(Player p,String key){return Native950BossState.getInt(p,key,14,0);}
    static void waveFlag(Player p,String key,int flag){
        if(waveKey(key)){int old=waveFlags(p,key);if((old&flag)==0)Native950BossState.setInt(p,key,14,0,old|flag);}
    }
    private static boolean waveKey(String key){return "har-aken".equals(key)||"tztok-jad".equals(key);}
    static void completed(Player p,Native950BossBattle b,NPC killed){
        Trace t=b==null?null:b.achievementCombat;
        if(t==null||b.closed()||b.practice()||b.startTick()<0)return;
        String key=b.key().key;
        for(CleanRule rule:CLEAN)if(rule.boss.equals(key)&&!t.failed.contains(rule.task)&&(!rule.solo||b.soloAttempt(p)))award(p,rule.task);
        switch(key){
            case "giant-mole":if(t.moleStunned&&b.soloAttempt(p)&&Native950AchievementBossSpeed.privateSolo(b))award(p,3707);break;
            case "the-magister":
                if(t.siphonInterrupted)award(p,3739);if(t.mixtureHit)award(p,3740);if(t.corrupted)award(p,3742);break;
            case "king-black-dragon":
                if(b.session()!=null)award(p,t.fireProtected.contains(p)?3731:3732);
                if(b.soloAttempt(p)&&Native950AchievementBossSpeed.privateSolo(b)&&blackDragonhide(p))award(p,1339);
                break;
            case "kalphite-queen":if(t.guardians>=2&&b.soloAttempt(p)&&Native950AchievementBossSpeed.privateSolo(b))award(p,1331);break;
            case "exiled-kalphite-queen":if(b.soloAttempt(p))award(p,3728);break;
            case "kalphite-king":
                if(b.soloAttempt(p))award(p,3725);
                Native950BossFight king=killed==null?null:b.fight(killed);
                if(king!=null&&king.encounter() instanceof Native950BKalphiteKingEncounter
                        &&((Native950BKalphiteKingEncounter)king.encounter()).revived)award(p,1322);
                break;
            case "nex":
                for(Player member:b.roster().members())prayer(member,b);
                if(!t.prayerUsed)award(p,1366);
                Native950Familiars.Profile familiar=Native950Familiars.active(p);
                NPC follower=Native950Familiars.activeNpc(p);
                if(familiar!=null&&follower!=null&&!follower.isDead()&&!follower.hasFinished()){
                    int[] nihil={31410,31416,31412,31414};
                    for(int i=0;i<nihil.length;i++)if(familiar.pouchId==nihil[i])Native950AchievementEvents.mark(p,1365,i);
                }
                break;
            case "vorago":
                Object state=b.state(Object.class);
                if(state instanceof Native950BVoragoEncounter&&((Native950BVoragoEncounter)state).complete){
                    if(((Native950BVoragoEncounter)state).mauler==p)award(p,1432);
                    if(!t.defensives.contains(p))award(p,1431);
                }
                break;
            case "rise-of-the-six":
                if(b.soloAttempt(p))award(p,3804);
                boolean perfect=true;for(int task=3796;task<=3802;task++)if(t.failed.contains(task))perfect=false;
                if(perfect)awardOwnVariable(p,3803,57419);
                if(t.lastBrother>=0&&t.lastBrother<6)Native950AchievementEvents.mark(p,1392,new int[]{5,3,2,0,4,1}[t.lastBrother]);break;
            case "legiones":
                if(killed!=null&&killed.getId()>=17149&&killed.getId()<=17154&&b.soloAttempt(p)){
                    Native950AchievementEvents.legioTrip(p,killed.getId()-17149);
                    if(t.origins.containsKey(p)&&!t.moved.contains(p)&&t.origins.get(p).matches(p))Native950AchievementEvents.mark(p,1349,killed.getId()-17149);
                }break;
            case "har-aken":{
                int flags=waveFlags(p,key);if((flags&WAVE_STARTED)==0)break;
                if((flags&TENTACLE)==0)award(p,3710);if((flags&(CRYSTAL|WAVE_RESUMED))==0)award(p,3711);break;
            }
            case "tztok-jad":{
                int flags=waveFlags(p,key);if((flags&WAVE_STARTED)==0)break;
                if((flags&HEALER)==0)award(p,3718);if((flags&(BAD_PRAYER|WAVE_RESUMED))==0)award(p,3717);break;
            }
            default:break;
        }
    }
    static void awardOwnVariable(Player p,int task,int variable){
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(task);
        for(int i=0;i<d.completion.size();i++){
            Native950AchievementDefinitions.Condition c=d.completion.get(i);
            if(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids.length==1&&c.ids[0]==variable){Native950AchievementEvents.mark(p,task,i);return;}
        }
        throw new IllegalStateException("Missing achievement variable "+task);
    }
    private static void award(Player p,int task){Native950AchievementEvents.mark(p,task,0);}
    static boolean blackDragonhide(Player p){
        int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_SHIELD};
        int[][] allowed={{12957,12958,12959,12960,12961,12962},{2503},{2497},{2491},{41215},{25800}};
        for(int i=0;i<slots.length;i++){
            com.rs.game.item.Item item=p.getEquipment().getItems().get(slots[i]);if(item==null)return false;
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(item.getId());
            int id=d.lendTemplateId>=0?d.lendId:item.getId();boolean match=false;
            for(int candidate:allowed[i])if(id==candidate)match=true;
            if(!match)return false;
        }
        return true;
    }
    private Native950AchievementCombat(){}
}

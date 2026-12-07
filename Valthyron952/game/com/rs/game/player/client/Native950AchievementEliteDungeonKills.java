package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Normal-mode miniboss achievements, evaluated by the room owner's accepted per-NPC kill credit.
 * Wiki revisions37184850/37184881/37184632/37184655/37184656 (2026-09-23).
 * Elder Souls remains deferred: Chronicle Attraction currently has no native Light Within unlock owner.
 */
final class Native950AchievementEliteDungeonKills {
    private Native950AchievementEliteDungeonKills() { }

    static void aminishi(Native950AminishiRun run,Player p,NPC n,int index,boolean mini) {
        if(run==null||!mini||index<280||index>=293||(run.progress.minibosses&(1<<(index-280)))==0
                ||!run.progress.done(index)||run.actors.get(index)!=n||!credited(run.battle,run.session,p,n)
                ||Native950QuestRegistry.status(p,224)!=2)return;
        Native950BossFight fight=run.battle.fight(n);
        if(fight==null||!(fight.encounter() instanceof Native950AminishiMob)||Native950AchievementImpact.failed(fight))return;
        Native950AminishiMob owner=(Native950AminishiMob)fight.encounter();
        if(!Native950AchievementAminishiMinis.owned(owner,fight)||owner.run!=run||owner.index!=index||!owner.mini)return;
        checklist(p,n,1443,n.getId()-25619,41013,13);
        if(!run.progress.story&&n.getId()==25628&&owner.eliteDartFinish)award(p,1446,41036);
    }

    static void laboratory(Native950LaboratoryRun run,Player p,NPC n,int index,boolean mini) {
        if(run==null||!mini||index<200||index>=213
                ||(run.progress.minibosses&(1<<(index-200)))==0||!run.progress.done(index)
                ||run.rooms.actors.get(index)!=n||!credited(run.battle,run.session,p,n))return;
        Native950BossFight fight=run.battle.fight(n);
        if(fight==null||!(fight.encounter() instanceof Native950LaboratoryMob))return;
        Native950LaboratoryMob owner=(Native950LaboratoryMob)fight.encounter();
        if(owner.run!=run||owner.index!=index||!owner.mini)return;
        checklist(p,n,1501,n.getId()-25688,41489,13);
        if(run.progress.story)return;
        if(n.getId()==25688&&spiderPart(p))award(p,1505,41506);
        if(n.getId()==25699&&Native950OffensiveAbilities.berserk(p)>0)award(p,1506,41503);
    }

    static void reef(Native950ShadowReefRun run,Player p,NPC n,int index,boolean mini) {
        if(run==null||!mini||index<280||index>=296
                ||(run.progress.minibosses&(1<<(index-280)))==0||!run.progress.done(index)
                ||run.rooms.actors.get(index)!=n||!credited(run.battle,run.session,p,n))return;
        Native950BossFight fight=run.battle.fight(n);
        if(fight==null||!(fight.encounter() instanceof Native950ShadowReefMob))return;
        Native950ShadowReefMob owner=(Native950ShadowReefMob)fight.encounter();
        if(owner.run!=run||owner.index!=index||!owner.mini)return;
        checklist(p,n,1556,n.getId()-26203,43481,16);
        if(run.progress.story)return;
        if(n.getId()==26212&&demonTask(p))award(p,1555,43513);
        if(n.getId()==26215&&warspear(p.getEquipment().getWeaponId()))award(p,1557,43514);
        if(n.getId()==26210&&blackMask(p.getEquipment().getHatId()))award(p,1559,43512);
    }

    private static void checklist(Player p,NPC n,int task,int step,int firstBit,int size) {
        if(step<0||step>=size)return;
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(task);
        if(d.completion.size()!=size)throw new IllegalStateException("Changed miniboss checklist "+task);
        Native950AchievementDefinitions.Condition c=d.completion.get(step);
        String expected=c.text.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
        String actual=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(n.getId()).name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
        if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||c.ids.length!=1||c.ids[0]!=firstBit+step||!expected.equals(actual))
            throw new IllegalStateException("Changed miniboss checklist binding "+task+":"+step);
        Native950AchievementEvents.mark(p,task,step);
    }

    private static boolean credited(Native950BossBattle battle,Native950BossInstances.Session session,Player p,NPC n) {
        return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
                &&n!=null&&n.isDead()&&!n.hasFinished()&&battle!=null&&!battle.closed()&&!battle.practice()
                &&Native950BossBattle.of(n)==battle&&Native950BossInstances.of(p)==session
                &&session.members().contains(p)&&Native950BossLoot.ranking(battle,n).containsKey(p);
    }
    private static boolean spiderPart(Player p) {
        for(int id:new int[]{31721,31722,31723,31724})if(p.getInventory().containsItem(id,1))return true;
        return false;
    }
    private static boolean demonTask(Player p) {
        Native950Slayer.State s=p.getNative950Slayer();
        return s.hasTask()&&(s.categoryId()==121&&s.masterNpcId()!=Native950Slayer.MANDRITH
                ||s.categoryId()==174&&s.masterNpcId()==26558);
    }
    private static boolean warspear(int id) {return id==43053||id==43055||id==43189||id==43190;}
    private static boolean blackMask(int id) {return id>=8901&&id<=8921&&(id&1)==1;}
    private static void award(Player p,int task,int bit) {
        Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(task).completion.get(0);
        if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||c.ids.length!=1||c.ids[0]!=bit)
            throw new IllegalStateException("Changed Elite Dungeon achievement binding "+task);
        Native950AchievementEvents.mark(p,task,0);
    }
}

package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Per-attempt evidence, consumed only by the guarded normal-mode boss death receipt. */
final class Native950AchievementLeviathan {
    private static boolean spellBasic(Native950BossFight.Incoming hit){
        if(hit.style()!=Native950CombatStyles.MAGIC)return false;if(hit.kind()==Native950BossFight.Kind.BASIC)return true;
        Native950AbilityBook.Ability row=hit.kind()==Native950BossFight.Kind.ABILITY?Native950AbilityBook.byName(hit.ability()):null;return row!=null&&Native950AbilityExpansion.basic(row);
    }
    /** Hail Hydra, Wiki37184650: actual Ice Barrage impact, also in Story mode. */
    static void damaged(Native950BossFight f,Native950BossFight.Incoming hit,int actual){
        if(actual<=0||f==null||hit==null||!spellBasic(hit)||hit.spell()==null||hit.spell().struct!=14823||!(f.encounter() instanceof Native950ShadowReefLeviathan))return;
        Native950ShadowReefLeviathan e=(Native950ShadowReefLeviathan)f.encounter();Player p=hit.source();
        if(e.f!=f||e.run.leviathan!=e||!e.started||e.done||e.run.battle.closed()||e.run.battle.practice()||Native950BossBattle.of(f.npc())!=e.run.battle||Native950AchievementImpact.failed(f)||!e.achievement.present(p)||Native950QuestRegistry.status(p,30)!=2||!e.run.session.members().contains(p))return;
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(1580);if(d==null||d.removed||!"Hail Hydra".equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed Hail Hydra achievement");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{43500}))throw new IllegalStateException("Changed Hail Hydra condition");
        if(!"Ice Barrage".equals(hit.spell().name)||hit.spell().level!=94)throw new IllegalStateException("Changed Ice Barrage binding");Native950AchievementEvents.mark(p,1580,0);
    }
    private static final class Member {
        final Player player;final Channel channel;int sweeps;boolean invalid,stunned;
        Member(Player p){player=p;channel=p.getRealChannel();}
    }
    private final Native950ShadowReefLeviathan boss;
    private final Map<String,Member> members=new HashMap<>();
    private boolean active,belowHalf,regenerated;
    Native950AchievementLeviathan(Native950ShadowReefLeviathan boss){this.boss=boss;}
    private static String key(Player p){return p.getUsername().toLowerCase(Locale.ROOT);}
    private boolean present(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950BossInstances.of(p)==boss.run.session&&boss.arena(boss.f).contains(p);}
    void begin(){clear();active=!boss.run.progress.story&&!boss.run.battle.practice();observe();}
    void clear(){active=false;belowHalf=false;regenerated=false;members.clear();}
    private Member member(Player p){
        Member m=members.get(key(p));
        if(m==null){m=new Member(p);members.put(key(p),m);}
        if(m.player!=p||m.channel!=p.getRealChannel()||!present(p))m.invalid=true;
        if(p.isStunned())m.stunned=true;
        return m;
    }
    void observe(){
        if(!active)return;
        for(Member m:members.values())if(!present(m.player))m.invalid=true;
        for(Player p:boss.players())member(p);
        int hp=boss.f.lifePoints();if(hp>0&&hp*2L<boss.f.maxLifePoints())belowHalf=true;
    }
    void sweep(Player p,Native950BossFight.Result result){
        if(!active||p==null)return;Member m=member(p);
        // Wiki Get Shredded revision 37184647: pre-modifier 4,000 per accepted hit,
        // including Barricade zeroes; 8 hits reach the 30,000 requirement.
        if(!m.invalid&&result!=null&&result.applied()&&!result.missed()&&m.sweeps<8)m.sweeps++;
    }
    void stun(Player p){if(active&&p!=null)member(p);}
    void healed(int before,int after){if(active&&belowHalf&&before>0&&before<boss.f.maxLifePoints()&&after==boss.f.maxLifePoints())regenerated=true;}
    void left(Player p,Native950BossFight.Leave why){
        if(!active||p==null)return;
        WorldTile pending=p.getNextWorldTile();
        if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT||!present(p)
            ||pending!=null&&!boss.arena(boss.f).contains(pending))member(p).invalid=true;
    }
    void defeated(Set<Player> eligible){
        if(!active)return;observe();
        for(Player p:eligible){Member m=members.get(key(p));if(m==null||m.invalid||m.player!=p||m.channel!=p.getRealChannel()||!present(p))continue;
            if(m.sweeps>=8)Native950AchievementEvents.mark(p,1579,0);
            if(regenerated)Native950AchievementEvents.mark(p,1581,0);
            if(!m.stunned)Native950AchievementEvents.mark(p,1582,0);
        }
        active=false;
    }
}

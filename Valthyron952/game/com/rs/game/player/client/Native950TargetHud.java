package com.rs.game.player.client;

import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/** Cache950 target UI with a real NPC script context. Native event24 invokes
 * CS10218 automatically; health comes from actor metric3 in NPC_INFO bit19.
 * Target debuff bits are viewer variables, repainted by the authored varp895 listener.
 *
 * <p>Where 1488 mounts depends on varbit22332 (target information undocked). At 0, the default, CS7 projects the
 * target's head to screen and CS5 places 1490:13 there, clamped to 1488:0's bounds, while CS7702 hides the Combat
 * Target slot (enum7716 key2008). So 1488 must fill the window: the real 919 login opened it walkable at root layer
 * 1477:760 (fill, visible, childless, under root23), which aligns structurally with 950's 1477:811 under root28.
 * Mounting it in the 200x100 slot2008 window instead pinned the plate inside that box. At 1 the plate is a movable
 * window, so 1488 goes in the slot2008 host 595 (as the 947 engine's sendCombatTargetInterface did). */
public final class Native950TargetHud {
    public static final int ROOT=1477,WRAPPER=593,ATTACH=595,OVERLAY=811,HOST=1488,CONTENT=1490,UNDOCKED_VARBIT=22332;
    public static final int NPC_VAR=623,PLAYER_VAR=616,DIRTY_VAR=895;
    private static final Object KEY=new Object();
    private static final int[] BITS={1936,1937,1938,1939,1940,1941,49448,53245,53246,53247,51063,44123,28639,58068};
    private static final int PARASITE_COUNT=51064,SHARD_COUNT=28640;
    private static final String[] MEMBERS={"confuse","weaken","curse","vulnerability","enfeeble","stagger","smoke-cloud"};
    private static final String[] FAMILIES={Native950TargetModifiers.HEX_ACCURACY,Native950TargetModifiers.HEX_DAMAGE,
        Native950TargetModifiers.HEX_VULNERABILITY,Native950TargetModifiers.HEX_VULNERABILITY,
        Native950TargetModifiers.HEX_DAMAGE,Native950TargetModifiers.HEX_ACCURACY,Native950TargetModifiers.SMOKE_CLOUD};
    private Native950TargetHud(){}
    private static final class State {
        final Channel owner;boolean mounted;NPC target;int statuses=-1,parasites=-1,shards=-1,definition=-1,level=-1,weakness=-1,dirty;String name;
        State(Player p){owner=p.getRealChannel();}
    }
    private static State state(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof State?(State)value:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()
        &&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    public static void verify(){Native950QuestPinFile.verify("/native950/target-hud-950.properties");}
    public static void attach(Player p){if(p!=null&&p.isNative950())p.getTemporaryAttributtes().put(KEY,new State(p));}
    public static void close(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    public static boolean mounted(Player p){State s=state(p);return live(p,s)&&s.mounted
        &&p.getInterfaceManager().getInterfaceParentId(HOST)==((ROOT<<16)|host(p));}
    static boolean undocked(Player p){return p.getVarsManager().getBitValue(UNDOCKED_VARBIT)==1;}
    /** The 1477 component 1488 belongs in for the player's current target-information mode. */
    static int host(Player p){return undocked(p)?ATTACH:OVERLAY;}
    public static NPC target(Player p){State s=state(p);return live(p,s)?s.target:null;}
    public static void bootstrap(Player p){
        State s=state(p);if(!live(p,s))return;
        try{
            verify();NPC previous=s.target;int host=host(p);
            int stale=p.getInterfaceManager().getInterfaceParentId(HOST);
            if((stale==((ROOT<<16)|ATTACH)||stale==((ROOT<<16)|OVERLAY))&&stale!=((ROOT<<16)|host))
                s.owner.write(Native950Packets.closeSub(ROOT,stale&0xffff)); // the mode changed since the last mount
            s.owner.write(Native950Packets.openSub(ROOT,host,HOST,true));
            p.getInterfaceManager().registerNativeOpen(HOST,ROOT,host);
            if(host==ATTACH){
                s.owner.write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
                s.owner.write(Native950Packets.hideInterface(ROOT,ATTACH,false));
            }else s.owner.write(Native950Packets.hideInterface(ROOT,WRAPPER,true)); // over-head mode: CS7702 keeps slot2008 hidden
            p.getInterfaceManager().unregisterNativeOpen(CONTENT);
            s.mounted=true;s.target=null;s.statuses=-1;s.definition=-1;
            var(p,s,PLAYER_VAR,-1);var(p,s,NPC_VAR,-1);
            publish(p,s,null,true);
            if(eligible(p,previous))select(p,previous);
        }catch(RuntimeException refused){s.mounted=false;System.out.println("[Valthyron952] Target HUD not mounted: "+refused);}
    }
    /** Selecting UI context does not initiate combat or charge any resources. */
    public static void select(Player p,NPC requested){
        State s=state(p);if(!live(p,s))return;
        NPC target=eligible(p,requested)?requested:null;
        if(!mounted(p)){bootstrap(p);if(!mounted(p))return;}
        boolean changed=s.target!=target||target!=null&&p.getInterfaceManager().getInterfaceParentId(CONTENT)!=((HOST<<16)|4);
        if(changed){
            s.owner.write(Native950Packets.closeSub(HOST,4));p.getInterfaceManager().unregisterNativeOpen(CONTENT);
            s.target=target;s.definition=-1;
            var(p,s,PLAYER_VAR,-1);var(p,s,NPC_VAR,target==null?-1:target.getIndex());
            if(target!=null){
                s.owner.write(Native950Packets.openSubActiveNpc(HOST,4,CONTENT,true,target.getIndex()));
                p.getInterfaceManager().registerNativeOpen(CONTENT,HOST,4);
            }
        }
        if(target!=null)header(s,target,changed);
        publish(p,s,target,changed);
    }
    private static boolean eligible(Player p,NPC n){return n!=null&&n.isNative950()&&!n.isDead()&&!n.hasFinished()
        &&n.getIndex()>=0&&n.getIndex()<65535&&n.getPlane()==p.getPlane()&&n.withinDistance(p,32);}
    private static void header(State s,NPC n,boolean force){
        Native950NpcCombatProfile profile=n.getNative950CombatProfile();
        int level=profile==null?n.getCombatLevel():profile.combatLevel;
        int type=profile==null?0:profile.weaknessType;
        int weakness=RS3ClientScriptMap.getMap(6745).getIntValue(type);
        if(weakness<0)weakness=9286;
        String name=n.getName();
        if(force||s.definition!=n.getId()||s.level!=level||s.weakness!=weakness||!java.util.Objects.equals(s.name,name)){
            s.owner.write(Native950Packets.runClientScript(82,name,level,weakness,0,0,0));
            s.definition=n.getId();s.level=level;s.weakness=weakness;s.name=name;
        }
    }
    private static void publish(Player p,State s,NPC n,boolean force){
        int mask=0;
        for(int i=0;i<MEMBERS.length;i++)if(Native950TargetModifiers.active(n,FAMILIES[i],MEMBERS[i]))mask|=1<<i;
        if(n!=null&&Native950NecromancyAbilityExpansion.bloatActive(p,n))mask|=1<<7;
        if(n!=null&&Native950NecromancyAbilityExpansion.hauntedActive(p,n))mask|=1<<8;
        if(n!=null&&Native950NecromancyAbilityExpansion.deathMarkActive(p,n))mask|=1<<9;
        int parasites=n==null?0:Native950AbyssalParasite.visibleCount(n);
        if(parasites>0)mask|=1<<10;
        if(n!=null&&Native950InventionPerks.rank(p,Native950InventionPerks.FLANKING)>0
                &&Native950InventionCombatPerks.flankingPosition(p,n))mask|=1<<11;
        int shards=n==null?0:Native950StormShards.count(p,n);
        if(shards>0)mask|=1<<12;
        if(n!=null&&Native950EkZekKil.rival(p,n))mask|=1<<13;
        if(!force&&mask==s.statuses&&parasites==s.parasites&&shards==s.shards)return;
        for(int i=0;i<BITS.length;i++)if(force||s.statuses<0||((mask^s.statuses)&1<<i)!=0){
            int value=(mask>>>i)&1;p.getVarsManager().setVarBit(BITS[i],value);
            s.owner.write(Native950Packets.varbitSmall(BITS[i],value));
        }
        if(force||parasites!=s.parasites){p.getVarsManager().setVarBit(PARASITE_COUNT,parasites);
            s.owner.write(Native950Packets.varbitSmall(PARASITE_COUNT,parasites));s.parasites=parasites;}
        if(force||shards!=s.shards){p.getVarsManager().setVarBit(SHARD_COUNT,shards);
            s.owner.write(Native950Packets.varbitSmall(SHARD_COUNT,shards));s.shards=shards;}
        s.statuses=mask;
        // This native varp listener executes inside the bound NPC interface context.
        var(p,s,DIRTY_VAR,++s.dirty);
    }
    private static void var(Player p,State s,int id,int value){p.getVarsManager().setVar(id,value);s.owner.write(Native950Packets.varp(id,value));}
    /** Run after combat so switching, expiry, death and cease/stop agree with the current encounter. */
    public static void tick(Player p){if(!live(p,state(p)))return;
        Native950MeleeCombat combat=p.getNative950Combat();select(p,combat==null?null:combat.engagedTarget(p));}
    public static void reset(Player p){select(p,null);}
}

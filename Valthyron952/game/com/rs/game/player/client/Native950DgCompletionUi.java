package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;
import java.util.function.LongSupplier;

/** Cache933 WINterface; one earned result per run, retained inside the dungeon until Leave/Ready. */
final class Native950DgCompletionUi {
    static final int FACE=933, SKIP=177, LEAVE=180, READY=183;
    static LongSupplier clock=System::nanoTime;
    private static final Map<Native950DgFloor,Group> GROUPS=new IdentityHashMap<>();
    private static final Map<Player,Result> RESULTS=new IdentityHashMap<>();
    private static final List<Launch> LAUNCHES=new ArrayList<>();
    private static boolean verified;
    static void verify(){if(!verified){Native950QuestPinFile.verify("/native950/dg-completion-ui-950.properties");verified=true;}}
    static final class Group {
        final Native950DgFloor floor;final List<Player> members;final Map<Player,Native950Dungeoneering.Run> runs=new IdentityHashMap<>();
        final Map<Player,Object> channels=new IdentityHashMap<>();
        final Set<Player> votes=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        final List<Result> results=new ArrayList<>();long voteStart,resultStart;boolean showing,finished,preparing;
        Group(Native950DgFloor f){floor=f;members=new ArrayList<>(f.members);for(Player p:members){runs.put(p,Native950Dungeoneering.run(p));channels.put(p,p.getRealChannel());}}
        List<Player> live(){List<Player> out=new ArrayList<>();for(Player p:members){Native950Dungeoneering.Run r=runs.get(p);if(r!=null&&r==Native950Dungeoneering.run(p)&&r.generated==floor&&channels.get(p)==p.getRealChannel()&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&(floor.contains(p)||Native950BDungeoneeringFloorBosses.owns(p)))out.add(p);}return out;}
    }
    static final class Result implements Native950ArchaeologyUi.Screen {
        final Group group;final Player player;final Native950Dungeoneering.Run run;final Object channel,controller;final WorldTile origin;final Native950Dungeoneering.State state;final int[] progress;final int tokens,completed,rawDeaths;final boolean deathless;final Dialogue dialogue;
        final int floor,level,size,complexity,deaths,deathReduction,stacks,party,difficulty,rooms,mobs,floorXp,levelXp,baseXp,earnedXp;
        Native950Dungeoneering.Reward reward;boolean ready,departed;
        Result(Group g,Player p){group=g;player=p;run=g.runs.get(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);state=Native950Dungeoneering.state(p);progress=Native950Dungeoneering.progressSnapshot(p);tokens=Native950Dungeoneering.tokens(p);completed=Native950Dungeoneering.completed(p);rawDeaths=run.deaths;deathless=Native950ArchaeologyRelicEffects.deathless(p);dialogue=p.getDialogueManager().getDialogue();
            floor=run.floor;level=run.level;size=run.size;complexity=run.complexity;deaths=deathless?0:run.deaths;deathReduction=run.deathReductionStacks;stacks=run.floorXpStacks;party=run.partySize;difficulty=g.floor.difficulty;
            rooms=Native950DungeoneeringRewards.roomFraction(g.floor.bonusOpened,g.floor.layout.bonusCount());
            mobs=Native950DungeoneeringRewards.mobsBasisPoints(size,g.floor.mobsKilled,g.floor.mobsSpawned);
            floorXp=Native950DungeoneeringRewards.floorXp(floor);levelXp=Native950DungeoneeringRewards.levelXp(level);baseXp=floorXp+levelXp;earnedXp=run.finalXp();
        }
        boolean eligible(){return !departed&&!group.floor.ended&&run.bossDefeated&&run==Native950Dungeoneering.run(player)&&channel==player.getRealChannel()&&controller==player.getControlerManager().getControler()&&Native950ArchaeologyUi.live(player)&&origin.matches(player)&&player.getNextWorldTile()==null&&(group.floor.contains(player)||Native950BDungeoneeringFloorBosses.owns(player));}
        boolean unclaimed(){return eligible()&&Native950Dungeoneering.state(player)==state&&Native950Dungeoneering.tokens(player)==tokens&&Native950Dungeoneering.completed(player)==completed&&Arrays.equals(progress,Native950Dungeoneering.progressSnapshot(player))&&Native950ArchaeologyRelicEffects.deathless(player)==deathless&&run.deaths==rawDeaths&&run.deathReductionStacks==deathReduction&&run.partySize==party&&group.floor.difficulty==difficulty&&rooms==Native950DungeoneeringRewards.roomFraction(group.floor.bonusOpened,group.floor.layout.bonusCount())&&mobs==Native950DungeoneeringRewards.mobsBasisPoints(size,group.floor.mobsKilled,group.floor.mobsSpawned)&&run.finalXp()==earnedXp&&player.getActionManager().getAction()==null&&!player.getDialogueManager().hasDialogue();}
        boolean current(){return RESULTS.get(player)==this&&eligible();}
        public int face(){return FACE;}public int width(){return 512;}public int height(){return 334;}public int closeComponent(){return -1;}
        public void publish(Player p,Native950ArchaeologyUi.View v){
            v.write(Native950Packets.runClientScript(2275));
            cv(v,1188,size+1);cv(v,1191,party*10+difficulty);cv(v,1192,1);cv(v,1195,rooms);cv(v,1196,0);cv(v,1236,mobs);cv(v,1237,floorXp*10);cv(v,1239,baseXp*10);
            cv(v,1319,floor);cv(v,1320,complexity==0?1:2);cv(v,1321,0);cv(v,8411,levelXp*10);cv(v,8412,level);cv(v,8415,deathReduction);cv(v,8416,stacks);cv(v,6516,0);
            Native950ArchaeologyUi.varbit(p,2365,Math.min(15,Math.max(0,deaths)));
            for(int i=0;i<5;i++){cv(v,1198+i,i<group.results.size()?1:0);v.write(Native950Packets.varcString(2383+i,i<group.results.size()?group.results.get(i).player.getDisplayName():""));for(int j=0;j<6;j++){cv(v,1203+i*6+j,0);v.write(Native950Packets.hideInterface(FACE,118+i*12+j,true));}}
            long seconds=Math.max(0,(com.rs.utils.Utils.currentTimeMillis()-run.taskStartMillis)/1000);v.write(Native950Packets.interfaceText(FACE,190,String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60)));
            for(int c:new int[]{SKIP,LEAVE,READY})v.write(Native950Packets.interfaceEvents(FACE,c,-1,-1,2));
        }
        public boolean button(Player p,Native950ArchaeologyUi.View v,Native950Actions.InterfaceAction a){
            if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1||!current())return true;
            if(a.componentId()==SKIP){v.write(Native950Packets.runClientScript(3276));return true;}
            if(a.componentId()==LEAVE){depart(this,true);resolve(group,false);return true;}
            if(a.componentId()==READY){ready=true;publishStatus(group);v.write(Native950Packets.hideInterface(FACE,181,true));resolve(group,false);}return true;
        }
        public void tick(Player p,Native950ArchaeologyUi.View v){if(!current())depart(this,false);}
    }
    static void cv(Native950ArchaeologyUi.View v,int id,int value){v.write(Native950Packets.varc(id,value));}
    static Result result(Player p){return RESULTS.get(p);}
    static boolean active(Player p){return RESULTS.containsKey(p);}
    static void request(Player p){Native950Dungeoneering.Run r=Native950Dungeoneering.run(p);if(r==null||r.generated==null||!r.bossDefeated||!Native950Dungeoneering.usable(p))return;
        if(RESULTS.containsKey(p))return;verify();Group g=GROUPS.get(r.generated);if(g!=null&&g.showing)return;
        p.getDialogueManager().startDialogue(new Vote(p,r));
    }
    static final class Vote extends Dialogue {
        final Player owner;final Native950Dungeoneering.Run run;final Object channel;final WorldTile origin;
        Vote(Player p,Native950Dungeoneering.Run r){owner=p;run=r;channel=p.getRealChannel();origin=new WorldTile(p);}
        public void start(){sendOptionsDialogue("Do you want to continue to the next floor?","Yes, continue.","No, not yet.");}
        public void run(int face,int component){boolean yes=face==1188&&component==OPTION_1;end();if(yes&&player==owner&&Native950Dungeoneering.run(player)==run&&channel==player.getRealChannel()&&origin.matches(player)&&Native950Dungeoneering.usable(player))vote(player,run);}
        public void finish(){}
    }
    static void vote(Player p,Native950Dungeoneering.Run r){Group g=GROUPS.get(r.generated);if(g==null){g=new Group(r.generated);GROUPS.put(r.generated,g);}if(g.showing||g.finished||g.runs.get(p)!=r||!g.live().contains(p)||!g.votes.add(p))return;
        if(g.voteStart==0)g.voteStart=clock.getAsLong();for(Player m:g.live())m.sendMessage(p.getDisplayName()+" has voted to end the floor.");checkVotes(g);
    }
    static void checkVotes(Group g){if(g.finished||g.showing)return;List<Player> live=g.live();if(live.isEmpty()){g.finished=true;GROUPS.remove(g.floor);return;}// A death is temporary floor membership. Wait for the native respawn rather than dropping that member or mounting a result during its reset.
        for(Player p:live)if(!Native950Dungeoneering.usable(p)||g.runs.get(p).respawnGrace>0||p.getNextWorldTile()!=null)return;
        int votes=0;for(Player p:live)if(g.votes.contains(p))votes++;
        if(votes==live.size()||votes>0&&clock.getAsLong()-g.voteStart>=Math.max(0,live.size()-votes)*60_000_000_000L)show(g,live);
    }
    static void show(Group g,List<Player> live){verify();g.showing=true;g.preparing=true;g.resultStart=clock.getAsLong();for(Player p:live)g.results.add(new Result(g,p));
        try{
            // All cancellation callbacks run before any award. The immutable snapshots must still match afterward.
            for(Result r:g.results){Player p=r.player;p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);if(p.getDialogueManager().getDialogue()==r.dialogue)p.getDialogueManager().finishDialogue();}
            for(Result r:g.results){Player p=r.player;if(!r.unclaimed()){r.departed=true;continue;}
                r.reward=Native950Dungeoneering.claimReward(p,r.run);if(r.reward==null){r.departed=true;continue;}RESULTS.put(p,r);}
            for(Result r:g.results)if(!r.departed){if(!r.eligible()||!Native950ArchaeologyUi.open(r.player,r))depart(r,false);}
        }finally{g.preparing=false;}
        publishStatus(g);resolve(g,false);
    }
    static void publishStatus(Group g){for(Result viewer:g.results){Native950ArchaeologyUi.View v=Native950ArchaeologyUi.view(viewer.player);if(viewer.departed||v==null||v.screen!=viewer||!viewer.current())continue;for(int i=0;i<5;i++){Result row=i<g.results.size()?g.results.get(i):null;cv(v,1397+i,row==null?0:row.departed?2:row.ready?1:0);}}}
    static void depart(Result r,boolean leaveParty){if(r.departed)return;r.departed=true;RESULTS.remove(r.player);if(Native950ArchaeologyUi.view(r.player)!=null&&Native950ArchaeologyUi.view(r.player).screen==r)Native950ArchaeologyUi.close(r.player);
        if(Native950Dungeoneering.run(r.player)==r.run)Native950Dungeoneering.retireCompleted(r.player);
        if(leaveParty)Native950DgParty.leave(r.player);
        publishStatus(r.group);
    }
    static void resolve(Group g,boolean timeout){if(g.finished||!g.showing||g.preparing)return;List<Result> keep=new ArrayList<>();for(Result r:g.results)if(!r.departed){if(!r.current()||!Native950ArchaeologyUi.isOpen(r.player,FACE)){depart(r,true);continue;}keep.add(r);}
        if(!timeout)for(Result r:keep)if(!r.ready)return;
        g.finished=true;GROUPS.remove(g.floor);if(keep.isEmpty())return;
        List<Player> party=new ArrayList<>();for(Result r:keep)party.add(r.player);
        int next=Math.min(60,g.floor.floor+1);for(Player p:party){int level=p.getSkills().getLevelForXp(Skills.DUNGEONEERING);if(!Native950Dungeoneering.progress(p).canSelect(next,level))next=g.floor.floor;}
        Launch launch=new Launch(party,next,g.floor.high?1:0,g.floor.size,Math.min(g.floor.difficulty,party.size()));
        for(Result r:keep)depart(r,false);LAUNCHES.add(launch);
    }
    static final class Launch {final List<Player> party;final Map<Player,Object> channels=new IdentityHashMap<>();final int floor,complexity,size,difficulty;int ticks;
        Launch(List<Player> p,int f,int c,int s,int d){party=p;floor=f;complexity=c;size=s;difficulty=d;for(Player m:p)channels.put(m,m.getRealChannel());}}
    static void tick(Player p){
        for(Group g:new ArrayList<>(GROUPS.values()))if(g.preparing)continue;else if(!g.showing)checkVotes(g);else {for(Result r:g.results)if(!r.departed&&(r.player==p)&&(!r.current()||!Native950ArchaeologyUi.isOpen(p,FACE)))depart(r,true);resolve(g,clock.getAsLong()-g.resultStart>=30_000_000_000L);}
        for(Launch l:new ArrayList<>(LAUNCHES)){if(l.party.get(0)!=p)continue;boolean ready=true,stale=false;for(Player m:l.party){if(l.channels.get(m)!=m.getRealChannel()||!Native950ArchaeologyUi.live(m)||Native950Dungeoneering.run(m)!=null)stale=true;if(m.getNextWorldTile()!=null||!Native950Dungeoneering.lobby(m)||Native950Instances.of(m)!=null)ready=false;}
            if(!sameParty(l))stale=true;
            if(stale||++l.ticks>5){LAUNCHES.remove(l);continue;}if(!ready)continue;LAUNCHES.remove(l);String message=Native950Dungeoneering.startFloor(p,l.floor,l.complexity,l.size,l.party,l.difficulty,System.nanoTime());p.sendMessage(message);}
    }
    static boolean sameParty(Launch l){List<Player> current=Native950DgParty.members(l.party.get(0));if(current.size()!=l.party.size())return false;for(Player p:current)if(!l.channels.containsKey(p))return false;return true;}
    static void forget(Player p){Result r=RESULTS.get(p);if(r!=null)depart(r,false);for(Launch l:new ArrayList<>(LAUNCHES))if(l.channels.containsKey(p))LAUNCHES.remove(l);}
}

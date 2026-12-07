package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Per-player River Lum construction states from the actual four varbit-controlled canoe locs. */
public final class Native950Canoes {
    private static final String KEY="native950.canoes";private static Object verifiedStore;
    private static final int[] LEVELS={12,27,42,57},XP={30,60,90,150};
    private static final String[] TYPES={"Log","Dugout","Stable dugout","Waka"};
    private Native950Canoes(){}
    static final class Station {
        final String name;final WorldObject object;final WorldTile arrival,instructor;final int npc;
        Station(String name,int id,int x,int y,int rotation,int ax,int ay,int npc,int nx,int ny){this.name=name;object=new WorldObject(id,10,rotation,x,y,0);arrival=new WorldTile(ax,ay,0);this.npc=npc;instructor=new WorldTile(nx,ny,0);}
    }
    static final Station[] STATIONS={
        new Station("Lumbridge",12163,3233,3250,1,3232,3250,3331,3231,3252),
        new Station("Champions' Guild",12164,3200,3341,2,3200,3343,3328,3203,3344),
        new Station("Barbarian Village",12165,3110,3409,3,3112,3409,3329,3113,3413),
        new Station("Edgeville",12166,3130,3508,3,3132,3508,3330,3133,3509)
    };
    // Clear western shore of the level 35 pond. There is no return canoe tree at this destination.
    static final WorldTile WILDERNESS=new WorldTile(3139,3797,0);
    static final class State{final int[] values=new int[4];final boolean[] loan=new boolean[4];}
    static State state(Player p){Object v=p.getTemporaryAttributtes().get(KEY);if(v instanceof State)return (State)v;State s=new State();p.getTemporaryAttributtes().put(KEY,s);return s;}
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected read-only cache required");
        try(InputStream in=Native950Canoes.class.getResourceAsStream("/native950/canoes-950.properties")){
            if(in==null)throw new IllegalStateException("Missing canoe pins");Properties pins=new Properties();pins.load(in);if(pins.size()!=31)throw new IllegalStateException("Incomplete canoe pins");
            for(String key:pins.stringPropertyNames()){String[] bits=key.split("\\.");int id=Integer.parseInt(bits[1]);byte[] raw;
                if(bits[0].equals("varbit"))raw=Cache.STORE.getIndexes()[2].getFile(69,id);else {int index=bits[0].equals("npc")?18:16,shift=index==18?7:8;raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));}
                if(raw==null)throw new IllegalStateException("Missing "+key);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed "+key);
            }
            int[] transforms={12144,12147,12148,12149,12150,12151,12152,12153,12154,12145,12146,12155,12156,12157,12158,-1};
            for(int i=0;i<4;i++){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(12163+i);VarBitDefinitions v=VarBitDefinitions.getClientVarpBitDefinitions(2121+i);
                if(d.configFileId!=2121+i||!Arrays.equals(d.transforms,transforms)||v.baseVar!=1042||v.varDomain!=0||v.startBit!=8*i||v.endBit!=8*i+7)throw new IllegalStateException("Canoe transform slice changed");
                NPCDefinitions n=NPCDefinitions.getNPCDefinitions(STATIONS[i].npc);if(n.transformTo!=null||!"Talk to".equals(n.menuOptions[0]))throw new IllegalStateException("Canoe instructor changed");
            }
            if(Native950Woodcutting.animation(Native950WoodcuttingTables.hatchet(1351))<0)throw new IllegalStateException("Borrowed bronze hatchet unavailable");
        }catch(Exception e){throw new IllegalStateException("Canoe cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    /** True when this exact (id, tile) is a canoe instructor {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        if(plane!=0)return false;
        for(Station s:STATIONS)if(s.npc==npcId&&s.instructor.getX()==x&&s.instructor.getY()==y)return true;
        return false;
    }
    static int station(WorldObject o){if(o==null)return -1;for(int i=0;i<4;i++){WorldObject want=STATIONS[i].object;if(o.getId()==want.getId()&&o.getType()==want.getType()&&o.getRotation()==want.getRotation()&&o.matches(want))return i;}return -1;}
    public static boolean accepts(Player p,WorldObject o,int option){int i=station(o);if(p==null||i<0||option!=1)return false;int v=state(p).values[i];return v==0||v==10||v>=1&&v<=4||v>=11&&v<=14;}
    public static boolean matches(WorldObject o,int id,Player p){int i=station(o);return i>=0&&id==ObjectDefinitions.getObjectDefinitions(o.getId()).transforms[state(p).values[i]];}
    public static void refresh(Player p){if(p==null||!p.isNative950())return;verifyCacheBindings();State s=state(p);for(int i=0;i<4;i++)p.getVarsManager().setVarBit(2121+i,s.values[i]);}
    static void set(Player p,int station,int value){state(p).values[station]=value;p.getVarsManager().setVarBit(2121+station,value);}
    static boolean ready(Player p,WorldObject o){return Native950Production.Recipe.ready(p)&&station(o)>=0&&Native950Mining.current(o)&&Native950Mining.inReach(p,o)&&p.getNextWalkDirection()==-1;}
    static NPC instructor(int index){Station s=STATIONS[index];for(NPC n:World.getNPCs())if(n!=null&&n.isNative950()&&!n.hasFinished()&&!n.isDead()&&n.getId()==s.npc&&n.getPlane()==0&&n.withinDistance(s.instructor,4))return n;return null;}
    static Native950WoodcuttingTables.Hatchet tool(Player p,int station){return state(p).loan[station]?Native950WoodcuttingTables.hatchet(1351):Native950Woodcutting.bestHatchet(p);}
    public static void use(Player p,WorldObject o,int option){if(!accepts(p,o,option)||!ready(p,o))return;verifyCacheBindings();int i=station(o),v=state(p).values[i];
        if(v==0){if(p.getSkills().getLevel(Skills.WOODCUTTING)<12){p.sendMessage("You need level 12 Woodcutting to make a canoe.");return;}
            if(Native950Woodcutting.bestHatchet(p)==null){if(instructor(i)==null){p.sendMessage("Bring a usable hatchet, or ask the canoe instructor for a loan.");return;}state(p).loan[i]=true;p.sendMessage("The instructor lends you a bronze hatchet for this canoe.");}
            else state(p).loan[i]=false;
            p.getActionManager().setAction(new Build(p,o,i,0,-1));
        }else if(v==10){if(tool(p,i)==null){if(instructor(i)==null){p.sendMessage("Bring a usable hatchet to finish shaping this canoe.");return;}state(p).loan[i]=true;p.sendMessage("The instructor lends you a bronze hatchet to finish your canoe.");}if(!openShape(p,o,i))p.getDialogueManager().startDialogue(new Shape(o,i));}
        else if(v>=1&&v<=4)p.getActionManager().setAction(new Build(p,o,i,2,v-1));
        else if(!openPaddle(p,o,i,v-11))p.getDialogueManager().startDialogue(new Travel(o,i,v-11));
    }
    /*
     * DIALOGUE-UI: the retail canoe windows in place of chatbox lists ("ordinary dialogue choices replace retail canoe
     * interfaces", reports/top50-world-2026-09-19.md). "Pick a canoe" (52): each canoe has an unlocked layer with its Select
     * button and a locked twin without one (the log has none - level 12 starts the build); the server shows whichever the
     * player's Woodcutting level allows. "Select a Destination" (53): a selectable layer per destination, a plain station
     * marker shown instead when this canoe cannot reach it, and a "You are here" marker for the departure; the Wilderness
     * pond has an unavailable (red) twin. The Wilderness one-way warning stays a dialogue.
     */
    static final Native950TravelMapUi.Spec SHAPE=new Native950TravelMapUi.Spec(52,512,334,57,new int[]{30,31,32,33},"/native950/canoe-ui-950.properties");
    static final Native950TravelMapUi.Spec PADDLE=new Native950TravelMapUi.Spec(53,512,334,64,new int[]{44,45,3,6,46},"/native950/canoe-ui-950.properties");
    static final int[] SHAPE_OPEN={5,4,3,6},SHAPE_LOCKED={-1,9,10,8};
    static final int[] PADDLE_LAYER={10,11,12,20,18},PADDLE_BLOCKED={15,16,17,21,22},PADDLE_HERE={25,24,23,19,-1};
    static boolean openShape(Player p,WorldObject o,int station){final WorldTile origin=new WorldTile(p);final Object controller=p.getControlerManager().getControler();
        return Native950TravelMapUi.open(p,SHAPE,()->ready(p,o)&&state(p).values[station]==10&&p.matches(origin)&&controller==p.getControlerManager().getControler(),
            q->{int level=q.getSkills().getLevel(Skills.WOODCUTTING);for(int t=1;t<4;t++){boolean open=level>=LEVELS[t];Native950TravelMapUi.hide(q,SHAPE.face,SHAPE_OPEN[t],!open);Native950TravelMapUi.hide(q,SHAPE.face,SHAPE_LOCKED[t],open);}},
            type->shape(p,o,station,type));}
    /** The canoe choice (window or chatbox): the level and tool checks, then the shaping action. */
    static boolean shape(Player p,WorldObject o,int station,int type){if(type<0||type>3||!ready(p,o)||state(p).values[station]!=10)return false;
        if(p.getSkills().getLevel(Skills.WOODCUTTING)<LEVELS[type]){p.sendMessage("You need level "+LEVELS[type]+" Woodcutting for that canoe.");return false;}if(tool(p,station)==null){p.sendMessage("You need your hatchet to shape the canoe.");return false;}
        p.getActionManager().setAction(new Build(p,o,station,1,type));return true;}
    static boolean openPaddle(Player p,WorldObject o,int from,int type){final WorldTile origin=new WorldTile(p);final Object controller=p.getControlerManager().getControler();
        java.util.function.BooleanSupplier current=()->ready(p,o)&&state(p).values[from]==11+type&&p.matches(origin)&&controller==p.getControlerManager().getControler();
        return Native950TravelMapUi.open(p,PADDLE,current,
            q->{for(int d=0;d<5;d++){boolean here=d==from,ok=!here&&permits(from,d,type);Native950TravelMapUi.hide(q,PADDLE.face,PADDLE_LAYER[d],!ok);Native950TravelMapUi.hide(q,PADDLE.face,PADDLE_BLOCKED[d],ok||here&&d<4);if(PADDLE_HERE[d]>=0)Native950TravelMapUi.hide(q,PADDLE.face,PADDLE_HERE[d],!here);}},
            to->{if(to==4){p.getDialogueManager().startDialogue(new Travel(o,from,type,true));return;}paddle(p,o,from,type,to,current);});}
    /** Leave on the canoe: the familiar, route and landing checks, then the trip (the canoe sinks on arrival). */
    static boolean paddle(Player player,WorldObject object,int from,int type,int to,java.util.function.BooleanSupplier current){
        if(Native950Familiars.active(player)!=null||player.getFamiliar()!=null){player.sendMessage("Dismiss your familiar before taking a canoe.");return false;}if(!permits(from,to,type)||!landing(to)){player.sendMessage("The canoe landing is unavailable.");return false;}
        if(!current.getAsBoolean())return false;set(player,from,0);state(player).loan[from]=false;if(player.getNative950Combat()!=null)player.getNative950Combat().stop(player);player.useStairs(-1,new WorldTile(to==4?WILDERNESS:STATIONS[to].arrival),0,1);Native950AchievementCanoes.departed(player,from,to,type);player.sendMessage("Your canoe sinks after you step ashore.");return true;}
    private static final class Build extends Action {
        final WorldObject object;final int station,mode,type,before,during;final State owned;final WorldTile origin;final Object controller;final int hatchet;boolean started;
        Build(Player p,WorldObject object,int station,int mode,int type){this.object=object;this.station=station;this.mode=mode;this.type=type;owned=state(p);before=owned.values[station];during=mode==0?9:mode==2?5+type:10;origin=new WorldTile(p);controller=p.getControlerManager().getControler();Native950WoodcuttingTables.Hatchet h=tool(p,station);hatchet=h==null?-1:h.itemId;}
        @Override public boolean start(Player p){if(!process(p))return false;started=true;set(p,station,during);if(mode!=2)p.setNextAnimation(new Animation(Native950Woodcutting.animation(tool(p,station))));setActionDelay(p,mode==2?2:owned.loan[station]?8:4);return true;}
        @Override public boolean process(Player p){if(state(p)!=owned||owned.values[station]!=(started?during:before)||!ready(p,object)||!p.matches(origin)||controller!=p.getControlerManager().getControler())return false;
            if(mode==2)return true;Native950WoodcuttingTables.Hatchet h=tool(p,station);return h!=null&&h.itemId==hatchet&&p.getSkills().getLevel(Skills.WOODCUTTING)>=(mode==0?12:LEVELS[type]);}
        @Override public int processWithDelay(Player p){if(!process(p))return -1;if(mode==0)set(p,station,10);else if(mode==1){set(p,station,1+type);owned.loan[station]=false;p.getSkills().addXp(Skills.WOODCUTTING,XP[type]);Native950AchievementCanoes.shaped(p,station,type);p.sendMessage("You shape a "+TYPES[type].toLowerCase(Locale.ROOT)+" canoe.");}else set(p,station,11+type);return -1;}
        @Override public void stop(Player p){if(started&&state(p)==owned&&owned.values[station]==during&&mode!=1){set(p,station,before);if(mode==0)owned.loan[station]=false;}p.setNextAnimation(new Animation(-1));}
    }
    private static final class Shape extends Dialogue {
        final WorldObject object;final int station;WorldTile origin;Object controller;Shape(WorldObject object,int station){this.object=object;this.station=station;}
        @Override public void start(){origin=new WorldTile(player);controller=player.getControlerManager().getControler();sendOptionsDialogue("Shape a canoe","Log (level 12)","Dugout (level 27)","Stable dugout (level 42)","Waka (level 57)","Cancel");}
        @Override public void run(int face,int component){if(!ready(player,object)||state(player).values[station]!=10||!player.matches(origin)||controller!=player.getControlerManager().getControler()){end();return;}if(face!=1188||component<8||component>28||(component-8)%5!=0)return;int type=(component-8)/5;if(type==4){end();return;}
            if(player.getSkills().getLevel(Skills.WOODCUTTING)<LEVELS[type]){player.sendMessage("You need level "+LEVELS[type]+" Woodcutting for that canoe.");return;}if(tool(player,station)==null){player.sendMessage("You need your hatchet to shape the canoe.");end();return;}end();shape(player,object,station,type);}
        @Override public void finish(){}
    }
    static boolean permits(int from,int to,int type){return from>=0&&from<4&&to>=0&&to<5&&from!=to&&type>=0&&type<4&&(type==3||to<4&&(type==2||Math.abs(from-to)<=type+1));}
    static boolean landing(int to){if(to==4){World.getRegion(WILDERNESS.getRegionId(),true);return World.isFloorFree(0,WILDERNESS.getX(),WILDERNESS.getY(),1);}Station s=STATIONS[to];World.getRegion(s.object.getRegionId(),true);return Native950Mining.current(s.object)&&World.isFloorFree(0,s.arrival.getX(),s.arrival.getY(),1);}
    static final class Travel extends Dialogue {
        final WorldObject object;final int from,type;WorldTile origin;Object controller;final List<Integer> choices=new ArrayList<>();boolean wilderness;
        /** DIALOGUE-UI: the destination map's Wilderness pond goes straight to the one-way warning. */
        final boolean warningOnly;
        Travel(WorldObject object,int from,int type){this(object,from,type,false);}
        Travel(WorldObject object,int from,int type,boolean warningOnly){this.object=object;this.from=from;this.type=type;this.warningOnly=warningOnly;}
        @Override public void start(){origin=new WorldTile(player);controller=player.getControlerManager().getControler();if(warningOnly){wilderness=true;sendOptionsDialogue("Level 35 Wilderness: no return canoe. PvP is dangerous if opted in.","Travel one-way","Cancel");return;}List<String> labels=new ArrayList<>();for(int i=0;i<5;i++)if(permits(from,i,type)){choices.add(i);labels.add(i==4?"Wilderness (level 35, one-way)":STATIONS[i].name);}labels.add("Cancel");sendOptionsDialogue("Paddle your "+TYPES[type].toLowerCase(Locale.ROOT),labels.toArray(new String[0]));}
        boolean current(){return ready(player,object)&&state(player).values[from]==11+type&&player.matches(origin)&&controller==player.getControlerManager().getControler();}
        @Override public void run(int face,int component){if(!current()){end();return;}if(face!=1188||component<8||component>28||(component-8)%5!=0)return;int choice=(component-8)/5,to;
            if(wilderness){if(choice==1){end();return;}if(choice!=0)return;to=4;}else{if(choice==choices.size()){end();return;}if(choice>=choices.size())return;to=choices.get(choice);if(to==4){wilderness=true;sendOptionsDialogue("Level 35 Wilderness: no return canoe. PvP is dangerous if opted in.","Travel one-way","Cancel");return;}}
            end();paddle(player,object,from,type,to,this::current);}
        @Override public void finish(){}
    }
    static boolean handles(NPC n,int option){if(n==null||option!=1||n.hasFinished()||!n.isNative950()||n.getPlane()!=0)return false;for(Station s:STATIONS)if(n.getId()==s.npc&&n.withinDistance(s.instructor,4))return "Talk to".equals(n.getNative950MenuOption(1));return false;}
    static void interact(Player p,NPC n,int option){if(!handles(n,option)||!Native950Production.Recipe.ready(p)||!World.containsNPC(n)||n.isDead()||!p.withinDistance(n,3)||RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),1,new EntityStrategy(n),false)!=0||RouteFinder.lastIsAlternative())return;
        p.sendMessage("Chop the canoe tree, shape a canoe, then float it and choose your destination. Log requires level 12 Woodcutting; dugout 27; stable dugout 42; waka 57. If you have no usable hatchet, I can lend you one here. A canoe lasts one trip.");}
    static int populateRegion(int region){int count=0;for(int i=0;i<4;i++){Station s=STATIONS[i];if(s.instructor.getRegionId()!=region||instructor(i)!=null)continue;verifyCacheBindings();if(!Native950Mining.current(s.object)||!World.isFloorFree(0,s.instructor.getX(),s.instructor.getY(),1))throw new IllegalStateException("Canoe instructor anchor changed: "+s.name);if(Native950AuthoredSources.placeAuthored(NPC.createNative950Diagnostic(s.npc,s.instructor),null,0,"canoes"))count++;}return count;}
}
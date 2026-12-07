package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.security.MessageDigest;

/** Optional local Lumbridge introduction, deliberately separate from retail quest/varbit identities.
 * Successful native actions own the first four gates; the real quest registry owns the last one.
 * No starter gifts, bonus XP, teleports, quest points or custom cache quest are manufactured. */
public final class Native950Tutorial {
    public static final int GUIDE=945, FEATURE_TAG=12;
    public static final WorldTile ANCHOR=new WorldTile(3229,3218,0);
    static final int UNSEEN=0, ACTIVE=1, PAUSED=2, SKIPPED=3, COMPLETE=4;
    static final int LOG=0, FIRE=1, ORES=2, BRONZE=3, COOK=4, DONE=5;
    private static Object verifiedStore;
    private Native950Tutorial(){}
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected cache required");
        try{
            byte[] raw=Cache.STORE.getIndexes()[18].getFile(GUIDE>>>7,GUIDE&127);
            if(raw==null)throw new IllegalStateException("Tutorial guide missing");
            StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            NPCDefinitions d=NPCDefinitions.decodeStrict947(GUIDE,raw,null);
            if(!"996da4ba51a25e30b246a11678707cc70feaa4d6589d479072de8e362e54393f".equals(hash.toString())||!"RuneScape guide".equals(d.name)||d.transformTo!=null||!"Talk to".equals(d.menuOptions[0]))throw new IllegalStateException("Changed tutorial guide");
            Native950CooksAssistant.verifyCacheBindings();
        }catch(Exception e){throw new IllegalStateException("Tutorial binding verification failed",e);}verifiedStore=Cache.STORE;
    }
    /** True when this exact (id, tile) is the guide {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        return npcId==GUIDE&&plane==ANCHOR.getPlane()&&x==ANCHOR.getX()&&y==ANCHOR.getY();
    }
    /** Custom placement on current Lumbridge ground; this is not a claimed retail Reginald spawn. */
    public static int populateRegion(int region){
        if(region!=ANCHOR.getRegionId())return 0;verifyCacheBindings();
        for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==GUIDE&&n.getPlane()==0&&n.withinDistance(ANCHOR,4))return 0;
        if(!World.isFloorFree(0,ANCHOR.getX(),ANCHOR.getY()))throw new IllegalStateException("Tutorial anchor blocked");
        return Native950AuthoredSources.placeAuthored(NPC.createNative950Diagnostic(GUIDE,ANCHOR),null,0,"tutorial")?1:0;
    }
    static final class State{
        final int status,stage,ores;
        State(int status,int stage,int ores){this.status=status;this.stage=stage;this.ores=ores;}
    }
    static State decode(byte[] b){
        if(b==null)return new State(UNSEEN,LOG,0);
        if(b.length!=4||b[0]!=1)return null;
        int status=b[1],stage=b[2],ores=b[3];
        if(status<0||status>COMPLETE||stage<0||stage>DONE||ores<0||ores>2)return null;
        if((status==COMPLETE)!=(stage==DONE)||(stage!=ORES&&ores!=0)||(status==UNSEEN&&(stage!=LOG||ores!=0)))return null;
        return new State(status,stage,ores);
    }
    static byte[] encode(State s){
        if(s==null||s.status<0||s.status>COMPLETE||s.stage<0||s.stage>DONE||s.ores<0||s.ores>2)throw new IllegalArgumentException("Invalid tutorial state");
        byte[] b={(byte)1,(byte)s.status,(byte)s.stage,(byte)s.ores};
        if(decode(b)==null)throw new IllegalArgumentException("Invalid tutorial state");return s.status==UNSEEN?null:b;
    }
    static State read(Player p){return decode(Native950FeatureState.stored(p).get(FEATURE_TAG));}
    private static boolean put(Player p,State s){
        try{Native950FeatureState.put(p,FEATURE_TAG,encode(s));return true;}
        catch(IllegalArgumentException full){p.sendMessage("Your tutorial progress could not be saved. Please try again later.");return false;}
    }
    private static boolean participant(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead();}
    private static void advance(Player p,int expected){
        if(!participant(p))return;State s=read(p);if(s==null||s.status!=ACTIVE||s.stage!=expected)return;
        if(put(p,new State(ACTIVE,expected+1,0))){p.sendMessage("Lumbridge tutorial: "+instruction(read(p)));tick(p);}
    }
    public static void woodcut(Player p,int log){if(log==1511)advance(p,LOG);}
    public static void lit(Player p,int log){if(log==1511)advance(p,FIRE);}
    public static void mined(Player p,int ore){
        if(!participant(p)||(ore!=436&&ore!=438))return;State s=read(p);if(s==null||s.status!=ACTIVE||s.stage!=ORES)return;
        int bits=s.ores|(ore==436?1:2);if(bits==s.ores)return;
        if(put(p,new State(ACTIVE,bits==3?BRONZE:ORES,bits==3?0:bits)))p.sendMessage("Lumbridge tutorial: "+instruction(read(p)));
    }
    public static void produced(Player p,int skill,Item[] inputs,Item[] outputs){
        if(skill!=Skills.SMITHING||inputs==null||outputs==null)return;boolean copper=false,tin=false,bronze=false;
        for(Item i:inputs)if(i!=null&&i.getAmount()>0){copper|=i.getId()==436;tin|=i.getId()==438;}
        for(Item i:outputs)if(i!=null&&i.getAmount()>0)bronze|=i.getId()==2349;
        if(copper&&tin&&bronze)advance(p,BRONZE);
    }
    /** Cheap no-cache path for every nonparticipant. Also recognises an already completed real quest. */
    public static void tick(Player p){
        if(!participant(p))return;State s=read(p);if(s==null||s.status!=ACTIVE||s.stage!=COOK)return;
        if(Native950QuestRegistry.status(p,Native950CooksAssistant.QUEST_KEY)!=2)return;
        if(put(p,new State(COMPLETE,DONE,0)))p.sendMessage("Lumbridge tutorial complete! You have gathered resources, lit a fire, smelted bronze and completed Cook's Assistant. Enjoy exploring.");
    }
    static String instruction(State s){
        if(s==null)return "Your saved tutorial is unavailable.";
        switch(s.stage){
            case LOG:return "Chop a normal tree to gather logs. There are trees around Lumbridge; your bronze hatchet is already on your tool belt. Leave a backpack slot free.";
            case FIRE:return "Light normal logs on clear ground using their Light option or a tinderbox. Your tool belt has a tinderbox. Adding logs to a bonfire does not complete this task.";
            case ORES:return "Mine "+(s.ores==1?"tin ore":s.ores==2?"copper ore":"one copper ore and one tin ore")+" from rocks in the mine south of Lumbridge, by the swamp. Your tool belt has a bronze pickaxe; ores can go into an ore box.";
            case BRONZE:return "Use a furnace to smelt one copper ore and one tin ore into a bronze bar. Lumbridge's furnace is north of the castle. Select bronze and start smelting; stored metal-bank ore also works.";
            case COOK:return "Complete Cook's Assistant. Talk to the cook in Lumbridge Castle's ground-floor kitchen. Gather ordinary milk, an egg and flour; Gillie Groats and Millie Miller explain the milk and mill.";
            default:return "You have completed this introduction. Continue exploring Lumbridge and the rest of Gielinor.";
        }
    }
    public static boolean handles(NPC n,int option){return n!=null&&n.isNative950()&&n.getId()==GUIDE&&n.getPlane()==0&&n.withinDistance(ANCHOR,4)&&option==1&&"Talk to".equals(n.getNative950MenuOption(option));}
    static boolean ready(Player p,NPC n){return participant(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getNextWorldTile()==null&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&!p.hasWalkSteps()
        &&handles(n,1)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)
        &&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    public static void interact(Player p,NPC n,int option){if(!handles(n,option)||!ready(p,n))return;verifyCacheBindings();tick(p);p.getDialogueManager().startDialogue(new Guide(n));}
    static final class Guide extends Dialogue{
        final NPC npc;WorldTile origin;Object controller;boolean speech;
        Guide(NPC npc){this.npc=npc;}
        @Override public void start(){origin=new WorldTile(player);controller=player.getControlerManager().getControler();menu();}
        private void menu(){speech=false;State s=read(player);String primary=s==null?"Tutorial unavailable":s.status==UNSEEN?"Start the optional tutorial":s.status==ACTIVE?"Continue my tutorial":s.status==COMPLETE?"Review my completed tutorial":"Resume my tutorial";
            sendOptionsDialogue("Optional Lumbridge tutorial",primary,"What is my current task?","Pause my tutorial","Skip for now","Goodbye");}
        private void say(String message){speech=true;sendNPCDialogue(GUIDE,CALM,message);}
        @Override public void run(int face,int component){
            if(!ready(player,npc)||!origin.matches(player)||controller!=player.getControlerManager().getControler()){end();return;}
            if(speech){if(face==1184&&component==15)menu();return;}
            if(face!=1188||component<8||component>28||(component-8)%5!=0)return;
            int option=(component-8)/5;if(option==4){end();return;}State s=read(player);
            if(s==null){say(instruction(null));return;}
            if(option==0){if(s.status!=COMPLETE&&put(player,new State(ACTIVE,s.stage,s.ores)))tick(player);say(instruction(read(player)));return;}
            if(option==1){say((s.status==UNSEEN?"This optional local introduction starts when you choose Start. ":s.status==PAUSED||s.status==SKIPPED?"Progress is paused. Choose Resume to continue. ":"")+instruction(s));return;}
            if(s.status==COMPLETE){say(instruction(s));return;}
            if(put(player,new State(option==2?PAUSED:SKIPPED,s.stage,s.ores)))say("Your tutorial is "+(option==2?"paused":"skipped for now")+". You can play freely and resume here whenever you like; your completed tasks are saved.");
        }
        @Override public void finish(){}
    }
}
package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Earned Glouron lesson; the dated 6 May 2025 update takes precedence for the level-114 fourth tree. */
public final class Native950FarmingSpiritTrees {
    static final int TAG=215, NPC_ID=19881, LESSON_BIT=25045, FAMILY_BIT=25152, LAMP=32282;
    private Native950FarmingSpiritTrees() { }
    static int flags(Player p){byte[] b=Native950FeatureState.stored(p).get(TAG);return b==null?0:b.length==2&&((b[0]==1&&(b[1]&255)<=1)||(b[0]==2&&(b[1]&255)<=7&&((b[1]&4)==0||(b[1]&2)!=0)))?b[1]:-1;}
    static boolean learned(Player p){int f=flags(p);return f>=0&&(f&1)!=0;}
    static boolean familyClaimed(Player p){int f=flags(p);return f>=0&&(f&4)!=0;}
    static boolean familyGrown(Player p){
        int found=0;for(Native950Farming.Plot row:Native950Farming.snapshot(p)){
            int bit=row.objectId==8338?1:row.objectId==8382?2:row.objectId==8383?4:row.objectId==114572?8:0;
            if(bit==0||row.plane!=0||row.seedId!=5317||!Native950Farming.valid(row)||!row.grown()||!row.checked())continue;
            WorldTile tile=new WorldTile(row.x,row.y,row.plane);World.getRegion(tile.getRegionId(),true);
            com.rs.game.WorldObject o=World.getObjectWithId(tile,row.objectId);
            if(o!=null&&Native950Farming.isPatch(o))found|=bit;
        }return found==15;
    }
    static boolean familyRequirements(Player p){return prisoner(p)&&Native950QuestRegistry.status(p,204)==2&&familyGrown(p);}
    static boolean familyAvailable(Player p){int f=flags(p);return f>=0&&(f&6)==2&&familyRequirements(p);}
    /** Recorded only by the actual Prifddinas greeting's Continue, after four owned checked trees. */
    static void heardTree(Player p,com.rs.game.WorldObject o){
        int f=flags(p);if(f<0||(f&6)!=0||o==null||o.getId()!=92994||o.getType()!=10||o.getRotation()!=3||o.getX()!=2267||o.getY()!=3368||o.getPlane()!=1
            ||!Native950Mining.current(o)||!familyRequirements(p))return;
        try{Native950FeatureState next=Native950FeatureState.stored(p).with(TAG,new byte[]{2,(byte)(f|2)});
            if(Native950FarmingPlanterPurchase.saveFits(p,next,TAG))Native950FeatureState.put(p,TAG,next.get(TAG));
        }catch(IllegalArgumentException full){p.sendMessage("Your character cannot save this conversation right now.");}
    }
    static boolean prisoner(Player p){return Native950QuestRegistry.status(p,12)==2;}
    static boolean canLearn(Player p){return prisoner(p)&&Native950QuestRegistry.status(p,204)==2&&p.getSkills().getLevelForXp(Skills.FARMING)>=89;}
    static int limit(Player p){
        int level=p.getSkills().getLevel(Skills.FARMING);
        if(level<83)return 0;
        // Fresh patch notes explicitly say Farming114 is the only fourth-tree requirement.
        if(level>=114)return 4;
        if(level>=89&&learned(p))return 3;
        return level>=86&&prisoner(p)?2:1;
    }
    static boolean sameObject(com.rs.game.WorldObject live,com.rs.game.WorldObject captured){return World.getRegion(live.getRegionId()).getObjectWithType(live.getPlane(),live.getXInRegion(),live.getYInRegion(),live.getType())==live&&live.getId()==captured.getId()&&live.getType()==captured.getType()&&live.getRotation()==captured.getRotation()&&live.matches(captured);}
    static boolean allowed(Player p,int patch){return Native950Farming.spiritTrees(p,patch)<limit(p);}
    static boolean actor(NPC n){return n!=null&&n.isNative950()&&n.getId()==NPC_ID&&n.getX()==2274&&n.getY()==3372&&n.getPlane()==1;}
    public static boolean handles(NPC n,int option){return option==1&&actor(n)&&"Talk to".equals(n.getNative950MenuOption(option));}
    static boolean ready(Player p,NPC n){return Native950Production.Recipe.ready(p)&&actor(n)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getNextWorldTile()==null&&!p.hasWalkSteps()&&p.getActionManager().getAction()==null
        &&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)&&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    public static void interact(Player p,NPC n,int option){if(!handles(n,option)||!ready(p,n))return;verify();if(flags(p)<0){p.sendMessage("Your spirit-tree lesson record is unavailable.");return;}p.getDialogueManager().startDialogue(new Talk(p,n));}
    static void publish(Player p){if(p==null||!p.isNative950()||!Cache.isFlatReadOnly()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;int value=flags(p);if(value<0)return;verify();Native950ArchaeologyUi.varbit(p,LESSON_BIT,value&1);Native950ArchaeologyUi.varbit(p,FAMILY_BIT,(value>>>2)&1);}
    static void popup(Player p,String text,boolean warning){Native950GatheringPopups.centre(p,text,warning);}
    static final class Talk extends Dialogue {
        final Player actor;final NPC npc;final WorldTile origin;final Channel channel;final Object controller;final Thread thread;final int index;
        byte[] saved;int page,back;boolean busy;
        Talk(Player p,NPC n){actor=p;npc=n;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();thread=Thread.currentThread();index=n.getIndex();saved=Native950FeatureState.stored(p).get(TAG);}
        boolean live(){return player==actor&&thread==Thread.currentThread()&&player.getDialogueManager().getDialogue()==this&&ready(player,npc)&&origin.matches(player)&&channel==player.getRealChannel()
            &&controller==player.getControlerManager().getControler()&&World.getNPCs().get(index)==npc&&Arrays.equals(saved,Native950FeatureState.stored(player).get(TAG));}
        @Override public void start(){if(!live()){end();return;}if(!prisoner(player)){page=-1;sendNPCDialogue(NPC_ID,NORMAL,"Not now, not now, I'm busy.");return;}
            if(familyAvailable(player)){page=5;sendNPCDialogue(NPC_ID,NORMAL,"Huh, the spirit tree seems to think you deserve this lamp...");return;}
            if(!learned(player)&&canLearn(player)){page=1;sendNPCDialogue(NPC_ID,NORMAL,lesson());return;}menu(false);}
        void menu(boolean sub){page=sub?3:2;if(sub)sendOptionsDialogue("Select an Option","What do the elves have to do with Arposandra?","Can I see Arposandra?","What are your plans?","I'd like to talk about something else.");
            else sendOptionsDialogue("Select an Option","Who are you?","About this tree.","About Arposandra.","About the elves.","That's all for now.");}
        @Override public void run(int face,int component){if(busy||!live()){if(!busy)end();return;}busy=true;try{
            if(page==-1&&face==1184&&component==15){popup(player,"You must complete <br>Prisoner of Glouphrie to talk <br>to this gnome.",true);end();return;}
            if(page==1&&face==1184&&component==15){if(!canLearn(player)||learned(player)){end();return;}try{Native950FeatureState next=Native950FeatureState.stored(player).with(TAG,new byte[]{2,(byte)(flags(player)|1)});if(!Native950FarmingPlanterPurchase.saveFits(player,next,TAG)){end();return;}Native950FeatureState.put(player,TAG,next.get(TAG));}catch(IllegalArgumentException unavailable){end();return;}
                saved=Native950FeatureState.stored(player).get(TAG);publish(player);popup(player,"<col=00ff00>You can now plant an additional spirit tree.</col>",false);menu(false);return;}
            if(page==5&&face==1184&&component==15){claim();return;}
            if(page==6&&face==1184&&component==15){menu(false);return;}
            if(page==4&&face==1184&&component==15){menu(back==3);return;}
            if((page!=2&&page!=3)||face!=1188||component<8||component>28||(component-8)%5!=0)return;int choice=(component-8)/5;
            if(page==2){if(choice==4){end();return;}if(choice==2){menu(true);return;}back=2;page=4;
                sendNPCDialogue(NPC_ID,NORMAL,choice==0?"I am Glouron, I am watching over this spirit tree.":choice==1?"This tree has stood here since the first city. She has plenty to say now that she has company.":"I am working with the Crwys elves to repair diplomatic relations with Arposandra.");}
            else{if(choice==3){menu(false);return;}if(choice>3)return;back=3;page=4;sendNPCDialogue(NPC_ID,NORMAL,choice==0?"Arposandra is a gnome city. I am here to help improve its relations with Prifddinas.":choice==1?"You cannot visit Arposandra.":"We have no plans to discuss.");}
        }finally{busy=false;}}
        void claim(){
            if(!familyAvailable(player)){end();return;}final Native950FeatureState before=Native950FeatureState.stored(player),next;
            try{next=before.with(TAG,new byte[]{2,(byte)(flags(player)|4)});if(!Native950FarmingPlanterPurchase.saveFits(player,next,TAG)){player.sendMessage("Your character cannot save this reward right now.");end();return;}}
            catch(IllegalArgumentException full){player.sendMessage("Your character cannot save this reward right now.");end();return;}
            final java.util.List<Native950Farming.Plot> trees=Native950Farming.snapshot(player);
            boolean granted=Native950QuestExchange.exchange(player,new com.rs.game.item.Item[0],new com.rs.game.item.Item[]{new com.rs.game.item.Item(LAMP)},()->flags(player),
                ()->live()&&familyAvailable(player)&&trees.equals(Native950Farming.snapshot(player))&&Native950FeatureState.stored(player)==before&&Native950FarmingPlanterPurchase.saveFits(player,next,TAG),
                ()->Native950FeatureState.put(player,TAG,next.get(TAG)));
            if(!granted){if(live()){player.sendMessage("You need room in your backpack and unchanged farm progress to receive the lamp.");end();}return;}
            saved=Native950FeatureState.stored(player).get(TAG);publish(player);page=6;
            sendNPCDialogue(NPC_ID,NORMAL,"If you lose it, I don't have another. So don't lose it.");
        }
        @Override public void finish(){}
    }
    /** Reuse the supplied transcript line, rather than inventing a lesson speech. */
    static String lesson(){try(java.io.BufferedReader r=new java.io.BufferedReader(new java.io.InputStreamReader(Native950FarmingSpiritTrees.class.getResourceAsStream("/native950/npc-transcripts-950.tsv"),java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null){String[] f=line.split("\t");if(f.length>=4&&f[0].equals("Glouron")&&f[2].equals("Glouron"))return f[3];}}catch(java.io.IOException bad){throw new IllegalStateException(bad);}throw new IllegalStateException("Missing Glouron lesson transcript");}
    public static void verify(){Native950QuestPinFile.verify("/native950/farming-spirit-trees-950.properties");NPCDefinitions n=NPCDefinitions.getNPCDefinitions(NPC_ID);if(!"Glouron".equals(n.name))throw new IllegalStateException("Changed Glouron actor");}
}

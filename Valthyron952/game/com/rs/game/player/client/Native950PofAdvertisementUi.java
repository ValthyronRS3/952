package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** The native869 buyer noticeboard and its authored three dropdowns.
 * Script16138 is a stub in this cache, so the server initializes the existing controls
 * with the generic10428 dropdown and the board's own16524..16535 enums. */
public final class Native950PofAdvertisementUi {
    public static final int FACE=869,OBJECT=121377;
    static final int[] BUTTONS={14,12,10};
    static final int[][] SPECIES={{0,1,2,3},{0,4,5,6},{0,7,8,9},{0,11,24},{0,12,13},{0,14,15,16,17,18,19,20,21,22,23}};
    private static final Object KEY=new Object();
    private Native950PofAdvertisementUi(){}
    static final class View {
        final WorldObject object;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;final int farm;
        final long opened=System.nanoTime();int dropdown=-1,settle=2;long shownSecond=-1;boolean busy;
        long[] selectedFarm;
        View(Player p,WorldObject o,int farm){object=o;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();this.farm=farm;}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static int farm(WorldObject o){if(o==null||o.getId()!=OBJECT||o.getPlane()!=0||o.getType()!=10)return -1;
        if(o.getX()==2639&&o.getY()==3348&&o.getRotation()==2)return 0;
        if(o.getX()==5209&&o.getY()==2380&&o.getRotation()==0)return 1;
        return -1;
    }
    public static boolean accepts(WorldObject o,int option){return option==1&&farm(o)>=0;}
    static boolean near(Player p,WorldObject o){return Native950Production.Recipe.ready(p)&&farm(o)>=0&&Native950Mining.inReach(p,o)&&World.getObjectWithSlot(o,2)==o;}
    static boolean stateValid(Player p){byte[] raw=Native950FeatureState.stored(p).get(70);try{if(raw!=null)Native950PofState.decode(raw);Native950PofState s=Native950PofState.of(p);if(s.tutorial<Native950PofTutorial.DONE)return false;for(int z=0;z<6;z++)if(!eligible(z,s.advertised[z])||!eligible(z,s.buyerSpecies[z]))return false;return true;}catch(Exception bad){return false;}}
    static boolean eligible(int z,int species){for(int value:SPECIES[z])if(value==species)return true;return false;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&near(p,v.object)&&v.origin.matches(p)&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()&&stateValid(p)&&Native950InventionScreens.isOpen(p,FACE);}
    public static void open(Player p,WorldObject o){if(!near(p,o))return;if(!stateValid(p)){p.sendMessage("Complete Granny Potterington's farm tutorial before placing an advert.");return;}
        verify();close(p);p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950InventionScreens.openCentral(p,FACE,512,332);View v=new View(p,o,farm(o));p.getTemporaryAttributtes().put(KEY,v);
        for(int c:BUTTONS)send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2));send(p,Native950Packets.interfaceEvents(FACE,7,-1,-1,2));
        render(p,v,true);
    }
    static long[] buyer(Native950PofState s,int z){return new long[]{s.buyerPeriod[z],s.buyerSpecies[z],s.buyerLeft[z],s.advertised[z],s.tutorial};}
    static int ordinal(int z,int species){for(int i=0;i<SPECIES[z].length;i++)if(SPECIES[z][i]==species)return i;return 0;}
    static int npc(int z,int species){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(Native950PofData.BUYER_NPCS[z]);return d.transformTo!=null&&species>=0&&species<d.transformTo.length-1?d.transformTo[species]:-1;}
    static long remaining(int z,long now){long period=86400000L*Native950PofData.BUYER_RESET_DAYS[z%3];return period-Math.floorMod(now,period);}
    static String duration(long millis){long seconds=Math.max(0,(millis+999)/1000);return String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);}
    static void render(Player p,View v,boolean controls){Native950PofState s=Native950Pof.farm(p);Native950Pof.commit(p,s);long now=Native950Pof.now();
        if(controls)send(p,Native950Packets.runClientScript(16115,v.farm+1));
        for(int row=0;row<3;row++){int z=v.farm*3+row,id=npc(z,s.buyerSpecies[z]);if(id<0)continue;
            int quota=Native950PofData.BUYER_QUOTA[row]*Native950PofGuild.quotaMultiplier(s.guildRank,row+1),left=s.buyerLeft[z];quota=Math.max(quota,left);
            send(p,Native950Packets.runClientScript(16120,row+1,id,-1,NPCDefinitions.getNPCDefinitions(id).name,Native950PofData.species(s.buyerSpecies[z]).plural,quota-left,quota,duration(remaining(z,now)),left==0?2:0));
            if(controls)send(p,Native950Packets.runClientScript(10428,(FACE<<16)|(BUTTONS[row]-1),(FACE<<16)|BUTTONS[row],16524+z*2,-1,"Select an option",ordinal(z,s.advertised[z]),0));
        }v.shownSecond=now/1000;
    }
    public static boolean handle(Player p,InterfaceAction a){View v=view(p);if(v==null)return false;if(!current(p,v)){close(p);return a.interfaceId()==FACE;}
        boolean choice=a.interfaceId()==1477&&a.componentId()==897&&v.dropdown>=0;
        if(a.interfaceId()!=FACE&&!choice){if(v.dropdown>=0)cancelDropdown(p,v);return false;}
        if(v.busy||a.option()!=1||a.itemId()!=-1)return true;
        if(choice){int row=v.dropdown,z=v.farm*3+row;long[] selected=v.selectedFarm;cancelDropdown(p,v);
            if(a.slot()<0||a.slot()>=SPECIES[z].length||!Arrays.equals(selected,buyer(Native950PofState.of(p),z))){render(p,v,true);return true;}
            Native950FeatureState envelope=Native950FeatureState.stored(p);byte[] before=Native950PofState.of(p).encode();v.busy=true;
            boolean allowed=p.getControlerManager().processButtonClick(a.interfaceId(),a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET);
            if(allowed&&current(p,v)&&Native950FeatureState.stored(p)==envelope&&Arrays.equals(before,Native950PofState.of(p).encode())){
                Native950PofState s=Native950PofState.of(p);int old=s.advertised[z];s.advertised[z]=SPECIES[z][a.slot()];
                try{Native950FeatureState after=envelope.with(70,s.encode());if(!Native950FarmingPlanterPurchase.saveFits(p,after,70))throw new IllegalArgumentException("Full character save");Native950Pof.commit(p,s);}
                catch(IllegalArgumentException full){s.advertised[z]=old;p.sendMessage("Your farm advertisement cannot be saved right now.");}
            }v.busy=false;if(current(p,v))render(p,v,true);return true;
        }
        if(a.slot()!=-1)return true;
        if(a.componentId()==7){close(p);return true;}
        for(int row=0;row<3;row++)if(a.componentId()==BUTTONS[row]){
            v.dropdown=row;v.selectedFarm=buyer(Native950PofState.of(p),v.farm*3+row);send(p,Native950Packets.interfaceEvents(1477,897,0,SPECIES[v.farm*3+row].length-1,2));return true;
        }return true;
    }
    static void cancelDropdown(Player p,View v){v.dropdown=-1;v.selectedFarm=null;send(p,Native950Packets.runClientScript(10444));}
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v,true);else if(!v.busy&&Native950Pof.now()/1000!=v.shownSecond)render(p,v,false);}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(!current(p,v)){close(p);return false;}if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(v.dropdown>=0&&Native950InventionScreens.isOpen(p,FACE))cancelDropdown(p,v);Native950InventionScreens.closeCentral(p,FACE);}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    public static void verify(){Native950PofActors.verify();Native950QuestPinFile.verify("/native950/pof-advertisement-ui-950.properties");}
}

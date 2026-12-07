package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Animal Breeding Log: native collection screen656, table83 row2633 and its23 groups.
 * The115 native flags represent births, never possession of a bought animal. */
public final class Native950PofBreedingLogUi implements Native950ArchaeologyUi.Screen {
    static final int FACE=656,BOOK=43962,CATEGORY=2633,GROUPS=23;
    static final class Row {
        int category,row,species,item,varbit;int[] breeds;boolean shiny;String name;
        boolean earned(Native950PofState s){for(int b:breeds)if(s.bred(b))return true;return shiny&&s.shinyBred(species);}
    }
    static final List<Row> ROWS=new ArrayList<>();
    private static boolean verified;
    static synchronized void verify(){if(verified)return;Native950QuestPinFile.verify("/native950/pof-breeding-log-ui-950.properties");catalogue();verified=true;}
    /** Pure resource catalogue also serves offline-safe reward validation. */
    static synchronized void catalogue(){if(!ROWS.isEmpty())return;
        List<Row> rows=new ArrayList<>();
        try(BufferedReader in=new BufferedReader(Native950ArchaeologyAssets.reader("pof-breeding-log-ui-950.tsv"))){
            for(String line;(line=in.readLine())!=null;){if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\t",-1);Row r=new Row();
                r.category=Integer.parseInt(f[0]);r.row=Integer.parseInt(f[1]);r.species=Integer.parseInt(f[2]);r.item=Integer.parseInt(f[3]);r.varbit=Integer.parseInt(f[4]);
                String[] b=f[5].isEmpty()?new String[0]:f[5].split(",");r.breeds=new int[b.length];for(int i=0;i<b.length;i++)r.breeds[i]=Integer.parseInt(b[i]);
                r.shiny="1".equals(f[6]);r.name=f[7];rows.add(r);
            }
        }catch(Exception e){throw new IllegalStateException("Animal breeding log catalogue",e);}
        if(rows.size()!=115||rows.get(rows.size()-1).category!=22)throw new IllegalStateException("Animal breeding log size");ROWS.addAll(rows);
    }
    static Row row(int category,int slot){for(Row r:ROWS)if(r.category==category&&slot--==0)return r;return null;}
    static boolean validState(Player p){byte[] raw=Native950FeatureState.stored(p).get(70);return raw==null||Native950PofState.validSaved(raw);}
    static boolean plain(Item i){try{return i!=null&&i.getId()==BOOK&&i.getAmount()==1&&Native950ItemState.capture(i).isEmpty();}catch(IllegalArgumentException bad){return false;}}
    final Item book;final NPC npc;final int slot;final boolean worn;final Object controller,channel;final WorldTile origin;
    boolean busy;long low=Long.MIN_VALUE,high;int shiny,favourite;
    private Native950PofBreedingLogUi(Player p,int slot,boolean worn,NPC npc){this.slot=slot;this.worn=worn;this.npc=npc;book=slot<0?null:worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);}
    boolean context(Player p){if(!Native950Production.Recipe.ready(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||!origin.matches(p)||!validState(p))return false;
        if(book!=null)return plain(book)&&book==(worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot));
        return npc!=null&&(npc.getId()==Native950PofData.SAM||npc.getId()==Native950PofData.STAN)&&(Native950PofActors.nativeDefinition(npc)||npc.isNative950DiagnosticDefinition()&&((npc.getId()==Native950PofData.SAM&&npc.getX()==2647&&npc.getY()==3356)||(npc.getId()==Native950PofData.STAN&&npc.getX()==5199&&npc.getY()==2373)))&&npc.getPlane()==0&&!npc.isDead()&&!npc.hasFinished()&&!npc.isCantInteract()&&World.getNPCs().get(npc.getIndex())==npc&&p.withinDistance(npc,3);
    }
    static Native950PofBreedingLogUi active(Player p){Native950ArchaeologyUi.View v=Native950ArchaeologyUi.view(p);return v!=null&&v.screen instanceof Native950PofBreedingLogUi?(Native950PofBreedingLogUi)v.screen:null;}
    boolean current(Player p){return active(p)==this&&context(p)&&Native950ArchaeologyUi.isOpen(p,FACE)&&p.getVarsManager().getValue(9212)==CATEGORY;}
    public static void item(Player p,int slot,boolean worn){if(slot<0||slot>=(worn?19:28))return;Native950PofBreedingLogUi selected=new Native950PofBreedingLogUi(p,slot,worn,null);if(!selected.context(p))return;
        Native950FeatureState before=Native950FeatureState.stored(p);byte[] farm=Native950PofState.of(p).encode();
        if(!p.getControlerManager().processButtonClick(worn?1462:1473,worn?31:5,slot,BOOK,worn?PacketRepository.ACTION_BUTTON2_PACKET:PacketRepository.ACTION_BUTTON1_PACKET))return;
        if(selected.context(p)&&Native950FeatureState.stored(p)==before&&Arrays.equals(farm,Native950PofState.of(p).encode()))open(p,selected);
    }
    public static void npc(Player p,NPC npc){Native950PofBreedingLogUi selected=new Native950PofBreedingLogUi(p,-1,false,npc);if(!selected.context(p))return;
        Native950FeatureState before=Native950FeatureState.stored(p);byte[] farm=Native950PofState.of(p).encode();
        if(p.getControlerManager().processNPCClick1(npc)&&selected.context(p)&&Native950FeatureState.stored(p)==before&&Arrays.equals(farm,Native950PofState.of(p).encode()))open(p,selected);
    }
    static void open(Player p,Native950PofBreedingLogUi screen){if(!screen.context(p)){if(!validState(p))p.sendMessage("Your saved breeding log is unavailable.");return;}verify();
        if(screen.npc!=null)Native950PofBreedingRewards.claim(p);
        p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();Native950Beasts.closeOverlay(p);Native950ArchaeologyUi.open(p,screen);
    }
    public int face(){return FACE;}public int width(){return 650;}public int height(){return 450;}public int host(){return 731;}public int wrapper(){return 729;}public int closeComponent(){return 27;}
    public void publish(Player p,Native950ArchaeologyUi.View v){Native950PofState s=Native950PofState.of(p);if(v.selected<0)v.selected=s.logFavourite<0?0:s.logFavourite;
        sync(p,s);Native950ArchaeologyUi.varp(p,9212,CATEGORY);Native950ArchaeologyUi.varp(p,9213,v.selected);
        v.write(Native950Packets.interfaceEvents(FACE,31,0,GROUPS-1,2));v.write(Native950Packets.interfaceEvents(FACE,20,0,10,1024));v.write(Native950Packets.interfaceEvents(FACE,12,-1,-1,2));
        v.write(Native950Packets.runClientScript(14772,1));
    }
    void sync(Player p,Native950PofState s){for(Row r:ROWS)Native950ArchaeologyUi.varbit(p,r.varbit,r.earned(s)?1:0);Native950ArchaeologyUi.varbit(p,46030,s.logFavourite<0?63:s.logFavourite);low=s.bredLog[0];high=s.bredLog[1];shiny=s.shinyLog;favourite=s.logFavourite;}
    /** Own-view dispatch precedes the boss collection handler, which also uses656. */
    public static boolean handle(Player p,InterfaceAction a){Native950PofBreedingLogUi own=active(p);if(own==null||a.interfaceId()!=FACE)return false;
        if(!own.current(p)){retire(p,own);return true;}if(a.componentId()==27&&(a.option()!=1||a.slot()!=-1||a.itemId()!=-1))return true;return Native950ArchaeologyUi.handle(p,a);
    }
    static void retire(Player p,Native950PofBreedingLogUi own){if(active(p)!=own)return;
        // A same-face replacement owns the host now: forget only our controller, not its window.
        if(p.getVarsManager().getValue(9212)!=CATEGORY){Native950ArchaeologyUi.forget(p,own);return;}
        Native950ArchaeologyUi.close(p);
    }
    public boolean button(Player p,Native950ArchaeologyUi.View v,InterfaceAction a){if(busy||!current(p))return true;
        boolean category=a.componentId()==31&&a.option()==1&&a.itemId()==-1&&a.slot()>=0&&a.slot()<GROUPS;
        boolean star=a.componentId()==12&&a.option()==1&&a.slot()==-1&&a.itemId()==-1;
        Row entry=a.componentId()==20&&a.option()==10?row(v.selected,a.slot()):null;
        if(!category&&!star&&entry==null)return true;if(entry!=null&&a.itemId()!=-1&&a.itemId()!=entry.item)return true;
        Native950FeatureState envelope=Native950FeatureState.stored(p);byte[] before=Native950PofState.of(p).encode();busy=true;
        try{boolean allowed=p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),Native950ActionRouter.packetIdFor(a.option()));
            if(!allowed||!current(p)||Native950FeatureState.stored(p)!=envelope||!Arrays.equals(before,Native950PofState.of(p).encode()))return true;
            if(category){v.selected=a.slot();Native950ArchaeologyUi.varp(p,9213,v.selected);v.write(Native950Packets.runClientScript(14773,1));v.write(Native950Packets.runClientScript(14775));}
            else if(star){Native950PofState s=Native950PofState.of(p);int old=s.logFavourite;s.logFavourite=old==v.selected?-1:v.selected;
                try{Native950FeatureState after=envelope.with(70,s.encode());if(!Native950FarmingPlanterPurchase.saveFits(p,after,70))throw new IllegalArgumentException();Native950PofState.save(p,s);sync(p,s);v.write(Native950Packets.runClientScript(14775));}
                catch(IllegalArgumentException full){s.logFavourite=old;p.sendMessage("Your favourite breeding-log category cannot be saved right now.");}
            }else p.sendMessage(entry.name+": "+(entry.earned(Native950PofState.of(p))?"Bred.":"Not yet bred."));
        }finally{busy=false;}return true;
    }
    public void tick(Player p,Native950ArchaeologyUi.View v){if(!current(p)){retire(p,this);return;}
        Native950PofState s=Native950PofState.of(p);if(low!=s.bredLog[0]||high!=s.bredLog[1]||shiny!=s.shinyLog||favourite!=s.logFavourite){sync(p,s);v.write(Native950Packets.runClientScript(14772,1));}
    }
}

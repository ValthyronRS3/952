package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.BufferedReader;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Native694 Inspect: DB89 restoration/lore, actual stored materials and earned collection flags. */
public final class Native950ArchaeologyArtefactUi implements Native950ArchaeologyUi.Screen {
    static final int FACE=694,SELECTED=9294,CLOSE=43;
    static final Map<Integer,Integer> ITEMS=new LinkedHashMap<>(),COMPLETED=new LinkedHashMap<>();
    private static Object verified;
    private static boolean loaded;
    final int item;
    Native950ArchaeologyArtefactUi(int item){this.item=item;}
    static synchronized void load(){
        if(loaded)return;
        try(BufferedReader in=new BufferedReader(Native950ArchaeologyAssets.reader("archaeology-artefact-ui-950.tsv"))){
            for(String line=in.readLine();line!=null;line=in.readLine()){
                if(line.isEmpty()||line.charAt(0)=='#')continue;String[] f=line.split("\t");
                int row=Integer.parseInt(f[1]);
                if(f[0].equals("A")){for(int n=2;n<4;n++){int id=Integer.parseInt(f[n]);if(id>0)ITEMS.put(id,row);}}
                else if(f[0].equals("C"))COMPLETED.put(row,Integer.parseInt(f[2]));
            }
        }catch(Exception e){throw new IllegalStateException("Artefact information identities unavailable",e);}
        // Native14960 explicitly gives all four compass pieces the damaged-artefact view;
        //14686 resolves their7211 override to the shared tetracompass DB89 row.
        for(int id=49952;id<=49955;id++){
            int row=ItemDefinitions.getItemDefinitions(id).getCSOpcode(7211,-1);
            if(row>=0)ITEMS.put(id,row);
        }
        loaded=true;
    }
    static boolean handles(int id,String option){
        if(!"Inspect".equals(option)||Cache.STORE==null)return false;load();return ITEMS.containsKey(id);
    }
    static int inspectOption(int id){
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        if(d.inventoryOptions!=null)for(int n=0;n<d.inventoryOptions.length;n++)if("Inspect".equals(d.inventoryOptions[n]))return n+1;
        return -1;
    }
    static boolean open(Player p,int slot,int itemId){
        if(!Native950ArchaeologyUi.live(p)||!handles(itemId,"Inspect")||slot<0||slot>=28)return false;
        Item selected=p.getInventory().getItem(slot);int option=inspectOption(itemId);
        if(selected==null||selected.getId()!=itemId||option<1)return false;
        Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();WorldTile tile=new WorldTile(p);
        if(!p.getControlerManager().processButtonClick(1473,5,slot,itemId,Native950ActionRouter.packetIdFor(option)))return false;
        if(!Native950ArchaeologyUi.live(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()
                ||p.getInventory().getItem(slot)!=selected||selected.getId()!=itemId||!p.matches(tile))return false;
        verify();boolean opened=Native950ArchaeologyUi.open(p,new Native950ArchaeologyArtefactUi(itemId));
        if(opened&&itemId==49741)Native950ArchaeologyTutorial.inspected(p,slot,selected);return opened;
    }
    public int face(){return FACE;} public int width(){return 650;} public int height(){return 450;}
    public int host(){return 731;} public int wrapper(){return 729;} public int closeComponent(){return CLOSE;}
    static final class State {int[] materials;int level;byte[] collections;}
    public void publish(Player p,Native950ArchaeologyUi.View v){
        State s=new State();v.data=s;
        publishMaterials(p,v,s);syncCollections(p);
        s.collections=Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_COLLECTIONS);
        s.level=p.getSkills().getLevel(Skills.ARCHAEOLOGY);
        Native950ArchaeologyUi.varp(p,SELECTED,item);
        v.write(Native950Packets.runClientScript(14916,item));
        // Info cards14921 and their close14922 are authored client-local actions.
        // No server-side restore, contribute or quantity operation is enabled here.
    }
    public boolean button(Player p,Native950ArchaeologyUi.View v,Native950Actions.InterfaceAction a){return true;}
    public void tick(Player p,Native950ArchaeologyUi.View v){
        State s=(State)v.data;if(s==null)return;
        if(!Arrays.equals(s.materials,Native950Archaeology.materials(p)))publishMaterials(p,v,s);
        int level=p.getSkills().getLevel(Skills.ARCHAEOLOGY);
        if(level!=s.level){s.level=level;v.write(Native950Packets.runClientScript(14915));}
        byte[] now=Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_COLLECTIONS);
        if(!Arrays.equals(s.collections,now)){s.collections=now;syncCollections(p);v.write(Native950Packets.runClientScript(14920,ITEMS.get(item)));}
    }
    static void publishMaterials(Player p,Native950ArchaeologyUi.View v,State s){
        int[] stock=Native950Archaeology.materials(p),ids=new int[45],amounts=new int[45];Arrays.fill(ids,-1);
        RS3ClientScriptMap nativeOrder=RS3ClientScriptMap.getMap(14058);
        for(int n=2;n<47;n++){
            int id=nativeOrder.getIntValue(n),slot=Native950Archaeology.materialSlot(id);
            if(slot<0)throw new IllegalStateException("Missing material storage identity "+id);
            if(stock[slot]>0){ids[n-2]=id;amounts[n-2]=stock[slot];}
        }
        s.materials=stock.clone();v.write(Native950Packets.inventoryFull(885,false,ids,amounts));
    }
    static void syncCollections(Player p){
        load();Native950ArchaeologyCollectionsUi.load();
        Map<Integer,Native950ArchaeologyState.CollectionRow> saved=Native950ArchaeologyState.collections(p);
        for(Native950ArchaeologyCollections.Collection c:Native950ArchaeologyCollections.all()){
            Native950ArchaeologyCollectionsUi.Row row=Native950ArchaeologyCollectionsUi.rows.get(c.id);
            if(row==null)continue;Native950ArchaeologyState.CollectionRow state=saved.get(c.id);
            for(int n=0;n<c.artefacts.length;n++){
                Integer bit=row.varbits.get(c.artefacts[n]);
                if(bit!=null)Native950ArchaeologyUi.varbit(p,bit,state!=null&&(state.mask&(1<<n))!=0?1:0);
            }
            Integer bit=COMPLETED.get(c.id);
            if(bit!=null)Native950ArchaeologyUi.varbit(p,bit,state!=null&&state.completions>0?1:0);
        }
        // The tutorial collection reads the real tutorial progress46463; never synthesize it.
    }
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Artefact information requires paired950 cache");
        try(InputStream in=Native950ArchaeologyArtefactUi.class.getResourceAsStream("/native950/archaeology-artefact-ui-950.properties")){
            if(in==null)throw new IllegalStateException("Missing artefact UI pins");Properties pins=new Properties();pins.load(in);
            int count=Integer.parseInt(pins.getProperty("count"));if(pins.size()!=count+1)throw new IllegalStateException("Invalid artefact UI pins");
            for(String key:pins.stringPropertyNames()){
                if(key.equals("count"))continue;String[] f=key.split("\\.");
                byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing artefact asset "+key);StringBuilder h=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(h.toString()))throw new IllegalStateException("Changed artefact asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Artefact information cache verification failed",e);}
        verified=Cache.STORE;
    }
}

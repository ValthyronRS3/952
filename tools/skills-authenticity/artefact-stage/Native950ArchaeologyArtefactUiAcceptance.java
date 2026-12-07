package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRow;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real Inspect packets, DB-backed detail state and uninterrupted excavation. No game listener/accounts. */
public final class Native950ArchaeologyArtefactUiAcceptance {
    static int checks,inspected;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Artefact Information694: "+checks+" checks; "+inspected+" real Inspect controls, materials, earned collections, excavation and stale-state refusals");System.exit(0);
    }
    static int nativeOption(int option){return option<=3?option:option==4?7:8;}
    static void inspect(Native950QuestTestFixture f,int id){
        f.run(1); // The preceding inventory publication must finish its ordinary tick guard.
        int option=Native950ArchaeologyArtefactUi.inspectOption(id);check(option>0,"Authored Inspect "+id);
        f.itemOption(f.slot(id),nativeOption(option));
        check(Native950ArchaeologyUi.isOpen(f.player,694),"Actual Inspect opens694 for "+id);
        check(f.player.getVarsManager().getValue(9294)==id,"Selected artefact variable "+id);
        check(Native950FarmingBinUiAcceptance.script(f,14916,id),"Exact one-argument initializer "+id);
        check(!f.player.getNative950Dialogues().isOpen(1188),"No dialogue substitute "+id);inspected++;
    }
    static boolean inventory(Native950QuestTestFixture f,int[] ids,int[] amounts){
        byte[] expected=Native950Packets.inventoryFull(885,false,ids,amounts).payload();
        for(Native950QuestTestFixture.Frame frame:f.frames)if(frame.kind==Native950Protocol.ServerPacket.UPDATE_INV_FULL&&Arrays.equals(frame.body,expected))return true;
        return false;
    }
    static void run()throws Exception{
        Native950ArchaeologyArtefactUi.verify();Native950ArchaeologyArtefactUi.load();
        Native950QuestTestFixture f=new Native950QuestTestFixture("artefact-ui",new WorldTile(3361,3396,0));WorldObject hotspot=null;
        try{
            int eligible=0;
            for(Map.Entry<Integer,Integer> entry:Native950ArchaeologyArtefactUi.ITEMS.entrySet()){
                int id=entry.getKey();ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
                check(d.loaded,"Every native artefact exists "+id);
                Object[] restored=DBRow.getDBRow(entry.getValue()).getDataInIndex(6);
                check(restored!=null&&restored.length==1,"Every selected item resolves a restoration DBrow "+id);
                if(Native950ArchaeologyArtefactUi.inspectOption(id)<1)continue;
                eligible++;f.clearInventory();f.give(id,1);f.run(1);double xp=f.xp(Skills.ARCHAEOLOGY);
                inspect(f,id);check(f.amount(id)==1&&f.xp(Skills.ARCHAEOLOGY)==xp,"Read-only inventory and XP "+id);
                f.button(694,43,1,-1,-1);check(!Native950ArchaeologyUi.isOpen(f.player,694),"Native close "+id);
            }
            check(eligible>450,"All artefact families including compass pieces are exercised");
            f.clearInventory();f.give(49686,1);f.run(1);
            int[] ids=new int[45],amounts=new int[45];Arrays.fill(ids,-1);
            int[] stock=new int[64];RS3ClientScriptMap order=RS3ClientScriptMap.getMap(14058);
            for(int n=2;n<47;n++){int id=order.getIntValue(n);stock[Native950Archaeology.materialSlot(id)]=n*7;ids[n-2]=id;amounts[n-2]=n*7;}
            Native950Archaeology.restoreMaterials(f.player,stock);inspect(f,49686);check(inventory(f,ids,amounts),"All45 stored materials use the actual native enum order");
            Arrays.fill(stock,0);Native950Archaeology.restoreMaterials(f.player,stock);f.run(1);Arrays.fill(ids,-1);Arrays.fill(amounts,0);check(inventory(f,ids,amounts),"Changed storage republished while info stays open");
            f.button(694,41,1,0,49687);f.button(694,13,1,-1,-1);check(f.amount(49686)==1&&Native950ArchaeologyUi.isOpen(f.player,694),"Forged Info/close-detail never performs economic action");
            Map<Integer,Native950ArchaeologyState.CollectionRow> saved=new TreeMap<>();
            int completeCount=0;
            for(Native950ArchaeologyCollections.Collection c:Native950ArchaeologyCollections.all()){
                Native950ArchaeologyState.CollectionRow s=new Native950ArchaeologyState.CollectionRow();s.mask=1;s.completions=3;saved.put(c.id,s);
            }
            Native950ArchaeologyState.storeCollections(f.player,saved);byte[] before=Native950FeatureState.stored(f.player).get(81);f.run(1);
            for(Native950ArchaeologyCollections.Collection c:Native950ArchaeologyCollections.all()){
                Integer bit=Native950ArchaeologyArtefactUi.COMPLETED.get(c.id);
                if(bit!=null){check(f.player.getVarsManager().getBitValue(bit)==1,"Earned completion tick "+c.id);completeCount++;}
                Native950ArchaeologyCollectionsUi.Row r=Native950ArchaeologyCollectionsUi.rows.get(c.id);
                if(r!=null)for(int n=0;n<c.artefacts.length;n++){Integer b=r.varbits.get(c.artefacts[n]);if(b!=null)check(f.player.getVarsManager().getBitValue(b)==(n==0?1:0),"Individual donated flag "+c.id+"/"+n);}
            }
            check(completeCount==78,"All78 native first-completion flags");check(Arrays.equals(before,Native950FeatureState.stored(f.player).get(81)),"Inspect does not mutate collections");
            Native950ArchaeologyState.storeCollections(f.player,Collections.emptyMap());f.run(1);
            for(int bit:Native950ArchaeologyArtefactUi.COMPLETED.values())check(f.player.getVarsManager().getBitValue(bit)==0,"Cleared completion state does not retain a stale tick");
            f.input.walking();check(!Native950ArchaeologyUi.isOpen(f.player,694),"Walking closes owned info view");
            for(int mode=0;mode<3;mode++){
                f.clearInventory();f.give(49686,1);f.run(2);final int m=mode,slot=f.slot(49686);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int i,int c,int s,int id,int packet){if(m==0)return false;if(m==1)player.getInventory().items.set(slot,new Item(id,1));if(m==2)player.getControlerManager().forceStop();return true;}});
                f.itemOption(slot,nativeOption(Native950ArchaeologyArtefactUi.inspectOption(49686)));check(!Native950ArchaeologyUi.isOpen(f.player,694),"Controller veto/replacement refuses stale Inspect "+mode);f.player.getControlerManager().forceStop();
            }
            f.clearInventory();f.give(49686,1);f.give(49539,1);f.level(Skills.ARCHAEOLOGY,120);f.run(1);
            hotspot=new WorldObject(117101,10,0,f.player.getX()+1,f.player.getY(),0);World.spawnObject(hotspot);f.objectClick(hotspot,1,hotspot.getId());f.run(2);
            Action action=f.player.getActionManager().getAction();check(action!=null,"Actual excavation starts");inspect(f,49686);f.run(1);check(f.player.getActionManager().getAction()==action,"Inspect retains actual excavation action");
            Native950ArchaeologyUi.close(f.player);f.player.getActionManager().forceStop();
            f=f.relog("artefactsave");inspect(f,49686);check(Native950ArchaeologyUi.isOpen(f.player,694),"Inspect binds new relog channel");
        }finally{if(hotspot!=null)World.removeObject(hotspot);f.close();}
    }
}

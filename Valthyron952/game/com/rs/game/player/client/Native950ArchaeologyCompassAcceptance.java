package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.hitbar.impl.MiningHitBar;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real encrypted Observe/Excavate, independent item custody, timed powering and native moving-compass publication. */
public final class Native950ArchaeologyCompassAcceptance {
    static final int P=49957,U=49956,C=49958;static int checks,inputs;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Tetracompass996: "+checks+" checks, "+inputs+" encrypted inputs;71targets, item/save/bank custody, powering, blue excavation and stale refusals");System.exit(0);
    }
    static void put(Native950QuestTestFixture f,int slot,int index){f.player.getInventory().items.set(slot,Native950ArchaeologyTetracompass.powered(index));f.player.getInventory().refresh();}
    static boolean packet(Native950QuestTestFixture f,Native950Packets.Packet expected){for(Native950QuestTestFixture.Frame frame:f.frames)if(frame.kind==expected.type()&&Arrays.equals(frame.body,expected.payload()))return true;return false;}
    static void observe(Native950QuestTestFixture f,int slot){f.run(2);f.frames.clear();f.itemOption(slot,1);check(Native950ArchaeologyCompassUi.isOpen(f.player),"Observe opens actual996, target "+f.player.getInventory().getItem(slot).getCharges());}
    static void action(Native950QuestTestFixture f,String name){check(f.player.getActionManager().getAction()!=null&&f.player.getActionManager().getAction().getClass().getSimpleName().equals(name),"Actual "+name+" action entered before testing cancellation/custody");}
    static void run()throws Exception{
        Native950ArchaeologyCompassUi.verify();check(Native950ArchaeologyTetracompass.locations().size()==71,"All71 Wiki destinations");
        check("Observe".equals(ItemDefinitions.getItemDefinitions(P).inventoryOptions[0])&&"Excavate".equals(ItemDefinitions.getItemDefinitions(P).inventoryOptions[2]),"Actual item options");
        Native950QuestTestFixture f=new Native950QuestTestFixture("tetra-ui",new WorldTile(3361,3396,0));WorldObject monolith=null;
        try{
            f.level(Skills.ARCHAEOLOGY,120);
            for(int n=1;n<=71;n++){
                f.clearInventory();put(f,0,n);observe(f,0);int[] t=Native950ArchaeologyTetracompass.locations().get(n-1);
                check(packet(f,Native950Packets.varc(1323,(t[0]<<14)|t[1])),"Packed target "+n);
                check(f.player.getVarsManager().getBitValue(47024)==2,"Tetracompass mattock presentation "+n);
                check(packet(f,Native950Packets.runClientScript(3338,(996<<16)|5,(996<<16)|7)),"Authored moving arrow initializer "+n);
                check(!f.said("paces")&&!f.said("far away")&&!f.player.getNative950Dialogues().isOpen(1188),"No text-distance/dialogue substitute "+n);
            }
            f.clearInventory();put(f,0,1);put(f,1,2);observe(f,0);Item a=f.player.getInventory().getItem(0),b=f.player.getInventory().getItem(1);
            UUID aKey=Native950ItemState.capture(a).instanceId(),bKey=Native950ItemState.capture(b).instanceId();check(!aKey.equals(bKey),"Distinct item identities");
            observe(f,1);check(Native950ArchaeologyCompassUi.view(f.player).item==b,"Switching compasses uses selected item");
            f.move(3362,3396,0);f.run(1);check(Native950ArchaeologyCompassUi.isOpen(f.player),"Walking retains compass sidebar");
            f.button(1477,295,1,1,-1);check(!Native950ArchaeologyCompassUi.isOpen(f.player),"Authored dynamic frame close");
            f.button(996,0,1,-1,-1);check(f.amount(P)==2&&f.amount(C)==0,"Closed forged excavate cannot consume");
            observe(f,0);Native950Containers containers=Native950Skilling.containers(f.player);
            check(containers.deposit(0,P,1).moved==1&&containers.deposit(1,P,1).moved==1,"Bank preserves two independent compasses");f.run(1);
            check(!Native950ArchaeologyCompassUi.isOpen(f.player),"Banking observed item retires sidebar");
            inputs+=f.inputs;f=f.relog("tetrasave");containers=Native950Skilling.containers(f.player);
            for(int idx=0;idx<2;idx++){
                Item[] bank=f.player.getBank().bankTabs[0];int slot=-1;for(int s=0;s<bank.length;s++)if(bank[s]!=null&&bank[s].getId()==P){slot=s;break;}
                check(slot>=0&&containers.withdraw(slot,P,1).moved==1,"Real bank withdrawal after relog "+idx);
            }
            Set<Integer> indices=new HashSet<>();Set<UUID> keys=new HashSet<>();for(Item item:f.player.getInventory().items.getItems())if(item!=null&&item.getId()==P){indices.add(item.getCharges());keys.add(Native950ItemState.capture(item).instanceId());}
            check(indices.equals(new HashSet<>(Arrays.asList(1,2)))&&keys.contains(aKey)&&keys.contains(bKey),"Targets and UUIDs survive bank/save/withdraw");
            f.clearInventory();f.give(P,1);f.give(P,1);Native950ArchaeologyState.Field legacy=new Native950ArchaeologyState.Field();int[] first=Native950ArchaeologyTetracompass.locations().get(3);
            legacy.tetraX=first[0];legacy.tetraY=first[1];legacy.bench.put(49686,2);Native950ArchaeologyState.storeField(f.player,legacy);byte[] oldField=Native950FeatureState.stored(f.player).get(84);
            observe(f,0);observe(f,1);check(f.player.getInventory().getItem(0).getCharges()==4&&f.player.getInventory().getItem(1).getCharges()==4,"Legacy shared destinations migrate without reroll");
            check(Arrays.equals(oldField,Native950FeatureState.stored(f.player).get(84)),"Migration leaves research/bench and legacy bytes intact");
            f.clearInventory();f.give(P,1);Native950FeatureState.put(f.player,84,new byte[]{99,1,2});f.run(2);f.itemOption(0,1);
            check(!Native950ArchaeologyCompassUi.isOpen(f.player)&&f.player.getInventory().getItem(0).getCharges()==0,"Unknown legacy state cannot reroll an unassigned item");
            check(Arrays.equals(new byte[]{99,1,2},Native950FeatureState.stored(f.player).get(84)),"Unknown state preserved");Native950ArchaeologyState.storeField(f.player,new Native950ArchaeologyState.Field());
            f.clearInventory();put(f,0,72);f.run(2);f.itemOption(0,1);check(!Native950ArchaeologyCompassUi.isOpen(f.player)&&f.player.getInventory().getItem(0).getCharges()==72,"Unknown item target refused unchanged");
            // Actual power input, exact ten-tick completion and cancellation/replaced object refusal.
            f.clearInventory();f.move(3361,3396,0);f.give(U,1);f.run(2);double xp=f.xp(Skills.ARCHAEOLOGY);f.itemOption(0,1);f.run(12);check(f.amount(U)==1&&f.xp(Skills.ARCHAEOLOGY)==xp&&f.said("next to the mysterious monolith"),"No monolith, no power/XP");
            monolith=new WorldObject(Native950ArchaeologyRelics.MONOLITH,10,0,f.player.getX()+1,f.player.getY(),0);World.spawnObject(monolith);f.run(2);f.itemOption(0,1);
            f.run(9);check(f.amount(U)==1&&f.amount(P)==0&&f.xp(Skills.ARCHAEOLOGY)==xp,"No debit or XP before tenth tick");f.run(1);
            check(f.amount(U)==0&&f.amount(P)==1&&f.xp(Skills.ARCHAEOLOGY)==xp+970,"Tenth tick gives compass and970XP");check(f.player.getInventory().getItem(0).getCharges()>=1,"New powered item owns destination immediately");
            f.clearInventory();f.give(U,1);f.run(2);f.itemOption(0,1);action(f,"Power");f.run(4);f.input.walking();f.run(10);check(f.amount(U)==1&&f.amount(P)==0,"Walking cancels powering without debit");
            f.run(2);f.itemOption(0,1);action(f,"Power");f.run(3);World.removeObject(monolith);f.run(10);check(f.amount(U)==1&&f.amount(P)==0,"Removed monolith cancels powering");World.spawnObject(monolith);
            for(int mode=0;mode<3;mode++){
                f.clearInventory();f.give(U,1);f.run(2);final int m=mode;xp=f.xp(Skills.ARCHAEOLOGY);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){if(id!=P)return true;if(m==0)return false;if(m==1)player.getInventory().items.set(0,new Item(U,1));if(m==2)player.getControlerManager().forceStop();return true;}});
                f.itemOption(0,1);action(f,"Power");f.run(10);check(f.amount(U)==1&&f.amount(P)==0&&f.xp(Skills.ARCHAEOLOGY)==xp,"Power custody refusal "+mode);f.player.getControlerManager().forceStop();
            }
            // Same-position duplicate compasses are consumed in inventory order, independently of selected lower item.
            f.clearInventory();put(f,0,1);put(f,1,1);put(f,2,2);f.give(49554,1);int[] target=Native950ArchaeologyTetracompass.locations().get(0);
            f.move(target[0]+1,target[1],0);check(!Native950ArchaeologyTetracompass.startDig(f.player),"Adjacent tile is not native X target");
            f.move(target[0],target[1],1);check(!Native950ArchaeologyTetracompass.startDig(f.player),"Wrong plane refuses");f.move(target[0],target[1],0);observe(f,1);
            Item second=f.player.getInventory().getItem(1),other=f.player.getInventory().getItem(2);f.itemOption(1,3);
            check(f.player.getNextHitBars().stream().anyMatch(bar->bar instanceof MiningHitBar&&bar.getType()==MiningHitBar.PROGRESS),"Actual excavation starts native blue progress bar");
            f.run(59);check(f.amount(C)==0&&f.amount(P)==3,"No casket before60ticks");f.run(1);
            check(f.amount(C)==1&&f.amount(P)==2&&f.player.getInventory().getItem(1)==second&&f.player.getInventory().getItem(2)==other,"Consumes first matching item, preserves selected duplicate and unrelated target");
            check(Native950ArchaeologyCompassUi.isOpen(f.player),"Selected surviving duplicate keeps compass open");f.button(996,0,1,-1,-1);f.run(60);
            check(f.amount(C)==2&&f.amount(P)==1&&!Native950ArchaeologyCompassUi.isOpen(f.player),"Native Excavate completes second, closes consumed observation");
            f.clearInventory();put(f,0,1);f.give(49554,1);f.run(2);f.itemOption(0,3);action(f,"Dig");f.run(12);f.player.getInventory().items.set(0,Native950ItemState.copy(f.player.getInventory().getItem(0)));f.run(60);
            check(f.amount(P)==1&&f.amount(C)==0,"Equal-copy replacement cancels active dig");
            for(int mode=0;mode<3;mode++){
                f.clearInventory();put(f,0,1);f.give(49554,1);f.run(2);final int m=mode;
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){if(id!=C)return true;if(m==0)return false;if(m==1)player.getInventory().items.set(0,Native950ItemState.copy(player.getInventory().getItem(0)));if(m==2)player.getControlerManager().forceStop();return true;}});
                f.itemOption(0,3);action(f,"Dig");f.run(60);check(f.amount(P)==1&&f.amount(C)==0,"Excavation final transaction refusal "+mode);f.player.getControlerManager().forceStop();
            }
            f.clearInventory();put(f,0,1);f.run(2);f.player.getInterfaceManager().registerNativeOpen(736,1477,291);f.itemOption(0,1);
            check(!Native950ArchaeologyCompassUi.isOpen(f.player)&&f.player.getInterfaceManager().getInterfaceParentId(736)==((1477<<16)|291),"Existing contract sidebar not replaced");f.player.getInterfaceManager().unregisterNativeOpen(736);
            inputs+=f.inputs;
        }finally{if(monolith!=null)World.removeObject(monolith);f.close();}
    }
}

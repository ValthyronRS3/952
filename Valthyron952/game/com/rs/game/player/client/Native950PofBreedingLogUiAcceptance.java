package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950PofState.Animal;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real Read/NPC routes, native collection flags and the saved birth record. */
public final class Native950PofBreedingLogUiAcceptance {
    static int checks;
    static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Animal Breeding Log656: "+checks+" checks;23 categories/115 cards, actual births, four native access routes, favourite, v1-v3 persistence and strict farm custody");System.exit(0);
    }
    static void opened(Native950QuestTestFixture f){check(Native950PofBreedingLogUi.active(f.player)!=null&&Native950ArchaeologyUi.isOpen(f.player,656),"Native656 mounted at1477:731");check(!f.player.getNative950Dialogues().isOpen(),"Breeding log has no chat substitute");check(f.player.getVarsManager().getValue(9212)==2633,"Correct Animal collection DB row");}
    static void book(Native950QuestTestFixture f){f.input.walking();f.player.getControlerManager().forceStop();f.clearInventory();f.give(43962,1);f.run(2);f.frames.clear();f.itemOption(f.slot(43962),1);f.drain();opened(f);}
    static Native950PofState state(Native950QuestTestFixture f){return Native950PofState.of(f.player);}
    static Native950PofState birth(boolean shiny){Native950PofState s=new Native950PofState();s.pens[6].animals.add(Native950PofAcceptance.animal(0,true,3));s.pens[6].animals.add(Native950PofAcceptance.animal(0,false,3));s.pens[6].fails=5;
        Native950PofFarm.breed(s,6,Native950Pof.now(),new Random(7){public double nextDouble(){return shiny?0:0.999;}public int nextInt(int bound){return bound-1;}},new ArrayList<Native950PofFarm.Event>());return s;
    }
    static void run()throws Exception{
        Native950PofBreedingLogUi.verify();Native950PofActorsAcceptance.population();check(Native950PofBreedingLogUi.ROWS.size()==115,"All cache log cards loaded");
        Native950PofState ordinary=birth(false),shiny=birth(true);check(ordinary.bred(0)&&!ordinary.shinyBred(2),"Actual ordinary rabbit birth only marks ordinary");check(shiny.bred(0)&&shiny.shinyBred(2)&&shiny.pens[6].animals.get(2).shiny,"Actual shiny birth records native Jackalope flag");
        Native950PofState callia=birth(false);callia.beans=100;callia.farmhands=1<<Native950PofFarmhands.CALLIA;callia.hands[6][0]=Native950PofFarmhands.CALLIA+1;
        Native950PofFarm.breed(callia,6,Native950Pof.now(),new Random(){public double nextDouble(){return 0;}public int nextInt(int n){return n-1;}},new ArrayList<Native950PofFarm.Event>());
        check(callia.shinyBred(2)&&Native950PofFarmhands.stored(callia)==0&&callia.pens[6].animals.size()==4,"Callia leaves shiny newborn in pen with earned record");
        callia.pens[6].animals.remove(3);callia.bredLog[0]=0;callia.pens[6].fails=5;
        Native950PofFarm.breed(callia,6,Native950Pof.now(),new Random(){public double nextDouble(){return 0.999;}public int nextInt(int n){return n-1;}},new ArrayList<Native950PofFarm.Event>());
        check(callia.bred(0)&&Native950PofFarmhands.stored(callia)==1&&callia.pens[6].animals.size()==3,"Callia-collected ordinary newborn still earns its record");
        Native950PofState historical=new Native950PofState();historical.markBred(35);historical.markBred(51);check(Native950PofBreedingLogUi.ROWS.stream().filter(r->r.shiny&&r.earned(historical)).count()==2,"Explicit historical Araxyte/Royal breed bits remain evidence; no invented other shiny credit");
        int extension=14;for(Native950PofState.Pen pen:shiny.pens)extension+=pen.cowMuck.length;
        byte[] v4=shiny.encode(),v3=Arrays.copyOf(v4,v4.length-extension);v3[0]=3;byte[] v2=Arrays.copyOf(v3,v3.length-5);v2[0]=2;byte[] v1=Arrays.copyOf(v2,v2.length-2*Native950PofData.PENS);v1[0]=1;
        for(byte[] old:new byte[][]{v1,v2}){Native950PofState migrated=Native950PofState.decode(old);check(migrated.bred(0)&&migrated.shinyLog==0&&migrated.logFavourite==-1,"Old save preserves ordinary breeds without inferring shiny from its animals");}
        check(Native950PofState.decode(v3).shinyBred(2),"v3 shiny round trip");byte[] bad=v3.clone();bad[bad.length-5]|=(byte)0x80;check(!Native950PofState.validSaved(bad),"Unknown shiny bits rejected");bad=v3.clone();bad[bad.length-1]=24;check(!Native950PofState.validSaved(bad),"Out-of-range favourite rejected");
        Native950QuestTestFixture f=new Native950QuestTestFixture("breedlog",new WorldTile(3211,3211,0));
        try{
            Native950PofState.save(f.player,shiny);book(f);check(Native950FarmingBinUiAcceptance.script(f,14772,1),"Exact native initializer argument");
            for(Native950PofBreedingLogUi.Row r:Native950PofBreedingLogUi.ROWS)check(f.player.getVarsManager().getBitValue(r.varbit)==(r.earned(shiny)?1:0),"Published earned flag "+r.item);
            check(f.player.getVarsManager().getBitValue(41848)==1&&f.player.getVarsManager().getBitValue(41847)==1,"Separate shiny and ordinary rabbit cards");
            for(int group=0;group<23;group++){f.button(656,31,1,group,-1);check(f.player.getVarsManager().getValue(9213)==group,"Native category row "+group);}
            check(Native950FarmingBinUiAcceptance.script(f,14773,1),"Exact native selected-grid redraw");
            f.button(656,31,2,0,-1);f.button(656,31,1,23,-1);f.button(656,31,1,0,43962);check(f.player.getVarsManager().getValue(9213)==22,"Forged category op/slot/item do not change selection");
            f.button(656,12,1,-1,-1);check(state(f).logFavourite==22&&f.player.getVarsManager().getBitValue(46030)==22,"Favourite stores native ordinal");
            f.button(656,27,2,-1,-1);opened(f);f.button(656,27,1,-1,-1);check(!Native950ArchaeologyUi.isOpen(f.player,656),"Actual Close button closes");
            book(f);check(f.player.getVarsManager().getValue(9213)==22,"Favourite reopened category");
            f=f.relog("breedrelog");book(f);check(state(f).shinyBred(2)&&state(f).logFavourite==22&&f.player.getVarsManager().getValue(9213)==22,"Actual character codec retains birth/favourite");
            f.button(656,12,1,-1,-1);check(state(f).logFavourite==-1&&f.player.getVarsManager().getBitValue(46030)==63,"Unfavourite sentinel");
            f.button(656,31,1,0,-1);f.button(656,20,10,3,43734);check(f.said("Jackalope: Bred"),"Native grid Examine selects exact card");
            f.input.walking();check(Native950PofBreedingLogUi.active(f.player)==null,"Walking relinquishes log");
            f.itemOption(f.slot(43962),2);f.run(2);check(f.player.getEquipment().getItem(17)!=null&&f.player.getEquipment().getItem(17).getId()==43962,"Native Put in pocket equips book");
            f.button(1462,31,2,17,43962);opened(f);f.input.walking();
            for(int id:new int[]{Native950PofData.SAM,Native950PofData.STAN}){NPC n=Native950PofActorsAcceptance.actor(id);f.move(n.getX(),n.getY()-2,n.getPlane());f.approachNpc(n);f.sync();f.npcClick(n,1);f.run(2);opened(f);f.input.walking();}
            NPC sam=Native950PofActorsAcceptance.actor(Native950PofData.SAM);
            for(int mode=0;mode<3;mode++){f.input.walking();f.player.getControlerManager().forceStop();f.move(sam.getX(),sam.getY()-2,0);f.approachNpc(sam);final int m=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processNPCClick1(NPC n){if(m==0)return false;if(m==1)player.setLocation(new WorldTile(player.getX()+2,player.getY(),0));if(m==2)Native950FeatureState.put(player,234,new byte[]{5});return true;}});f.npcClick(sam,1);f.run(2);check(Native950PofBreedingLogUi.active(f.player)==null,"Sheepdog callback refuses veto/movement/save mutation "+mode);}
            f.player.getControlerManager().forceStop();
            f.move(3211,3211,0);book(f);int slot=f.slot(43962);f.player.getInventory().items.set(slot,new Item(43962));f.button(656,31,1,1,-1);check(Native950PofBreedingLogUi.active(f.player)==null,"Equivalent replacement book ends old view custody");
            for(int mode=0;mode<6;mode++){
                book(f);f.input.walking();final int m=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int item,int packet){if(face!=1473)return true;if(m==0)return false;if(m==1)player.getInventory().items.set(slot,new Item(43962));if(m==2)player.setLocation(new WorldTile(player.getX()+1,player.getY(),0));if(m==3)player.getControlerManager().forceStop();if(m==4)Native950FeatureState.put(player,234,new byte[]{2});if(m==5)Native950PofState.of(player).beans++;return true;}});
                f.itemOption(f.slot(43962),1);check(Native950PofBreedingLogUi.active(f.player)==null,"Read callback veto/replacement/movement/controller/save/farm mutation "+mode);
            }
            for(int mode=0;mode<4;mode++){
                book(f);f.input.walking();final int m=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int item,int packet){if(face!=656)return true;if(m==0)return false;if(m==1)Native950ArchaeologyUi.close(player);if(m==2)player.getInventory().items.set(player.getInventory().items.lookupSlot(43962),new Item(43962));if(m==3)Native950FeatureState.put(player,234,new byte[]{3});return true;}});
                f.itemOption(f.slot(43962),1);opened(f);int old=state(f).logFavourite;f.button(656,12,1,-1,-1);check(state(f).logFavourite==old,"Favourite callback cannot mutate after veto/custody loss "+mode);
            }
            book(f);Native950ArchaeologyUi.varp(f.player,9212,2631);f.button(656,31,1,1,-1);check(Native950PofBreedingLogUi.active(f.player)==null&&f.player.getInterfaceManager().getInterfaceParentId(656)==(1477<<16|731),"Foreign same-face owner survives old log retirement");
            book(f);byte[] before=Native950FeatureState.stored(f.player).get(70),future={99,9,7};Native950FeatureState.put(f.player,70,future);f.button(656,12,1,-1,-1);check(Arrays.equals(future,Native950FeatureState.stored(f.player).get(70))&&Native950PofBreedingLogUi.active(f.player)==null,"Future farm prevents log mutation, preserving opaque bytes");
            f.itemOption(f.slot(43962),1);check(Arrays.equals(future,Native950FeatureState.stored(f.player).get(70))&&Native950PofBreedingLogUi.active(f.player)==null,"Read future farm never reinitializes");Native950FeatureState.put(f.player,70,before);
            custody(f);
        }finally{f.close();}
    }
    static void custody(Native950QuestTestFixture f)throws Exception{
        byte[] good=Native950FeatureState.stored(f.player).get(70);Native950Save base=Native950Skilling.containers(f.player).saveSnapshot(f.player.getUsername(),f.player.getX(),f.player.getY(),f.player.getPlane());Native950Save valid=Native950PlayerBinder.capture(f.player,base,1234);
        Path directory=Files.createTempDirectory(Paths.get("temp/skills-authenticity-gathering"),"farm-custody48-");Native950SaveStore store=new Native950SaveStore(directory);
        StringBuilder name=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(valid.username().getBytes("US-ASCII")))name.append(String.format("%02x",b&255));Path profile=directory.resolve(name+".950");
        for(byte[] bad:new byte[][]{new byte[]{1,2,3},new byte[]{3},new byte[]{99,9,7}}){
            Native950FeatureState.put(f.player,70,bad);Native950Save corrupt=Native950PlayerBinder.capture(f.player,base,1234);byte[] bytes=Native950SaveStore.encode(corrupt);Files.write(profile,bytes);
            boolean refused=false;try{store.load(valid.username());}catch(IOException expected){refused=true;}check(refused&&Arrays.equals(bytes,Files.readAllBytes(profile)),"Actual file load refuses unusable farm and preserves original bytes v"+(bad[0]&255));
            refused=false;try{store.save(valid);}catch(IOException expected){refused=true;}check(refused&&Arrays.equals(bytes,Files.readAllBytes(profile)),"Actual checkpoint cannot replace rejected farm with fresh state");
        }
        Native950FeatureState envelope=Native950FeatureState.EMPTY.with(70,new byte[]{99,9,7});ByteArrayOutputStream out=new ByteArrayOutputStream();envelope.encode(new DataOutputStream(out));check(Arrays.equals(new byte[]{99,9,7},Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(out.toByteArray()))).get(70)),"Standalone bounded future feature remains opaque");
        Native950FeatureState.put(f.player,70,good);
    }
}

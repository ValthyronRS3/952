package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual encrypted784 wheels/log/favourites plus charge, equipment and persisted-custody boundaries. */
public final class Native950FairyRingUiAcceptance {
    static int checks,inputs;
    static void check(boolean value,String text){checks++;if(!value)throw new AssertionError(text);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();worn();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native Fairy Ring784: "+checks+" checks / "+inputs+" encrypted inputs; wheels, log, favourites, sorting, staff, charges, saved custody, cancellation and equipment");System.exit(0);
    }
    static void button(Native950QuestTestFixture f,int component,int slot){f.run(1);f.button(784,component,1,slot,-1);inputs++;f.run(1);}
    static void open(Native950QuestTestFixture f){f.run(2);f.itemOption(f.slot(41076),1);inputs++;f.run(2);check(Native950InventionScreens.isOpen(f.player,784)&&Native950FairyRingUi.view(f.player)!=null,"Actual Teleport opens784");check(!f.player.getNative950Dialogues().isOpen(1188),"No letter-choice dialogue");}
    static Item ring(Native950QuestTestFixture f){return f.player.getInventory().getItem(f.slot(41076));}
    static void charged(Native950QuestTestFixture f,int charges){f.clearInventory();f.give(41076,1);Native950InventionSupportDevices.setCharged(f.player,f.slot(41076),41076,charges);f.run(2);}
    static void run()throws Exception{
        Native950FairyRingUi.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("fairy-ui",new WorldTile(3217,3258,0));
        try{
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(772,1));f.give(41075,3);f.run(2);f.itemOption(f.slot(41075),1);inputs++;f.run(2);
            check(f.amount(41075)==2&&f.amount(41076)==1&&ring(f).getCharges()==10,"Activation preserves two stack members");UUID uuid=Native950ItemState.capture(ring(f)).instanceId();
            open(f);check(Native950FarmingBinUiAcceptance.script(f,15515,(784<<16)|43,(784<<16)|44,(784<<16)|45,(784<<16)|46,(784<<16)|47,(784<<16)|48)&&Native950HunterMarkShopAcceptance.script(f,964),"Authored log/wheel scripts");
            for(int dial=0;dial<3;dial++){
                int clockwise=new int[]{8,17,26}[dial],anti=new int[]{7,16,25}[dial];
                for(int i=1;i<=4;i++){button(f,clockwise,-1);check(f.player.getVarsManager().getBitValue(12072+dial)==(i&3),"Clockwise native index "+dial+"/"+i);}
                button(f,anti,-1);check(f.player.getVarsManager().getBitValue(12072+dial)==3,"Anticlockwise wraps "+dial);button(f,clockwise,-1);
            }
            for(int a=0;a<4;a++)for(int b=0;b<4;b++)for(int c=0;c<4;c++){
                Native950FairyRingUi.View v=Native950FairyRingUi.view(f.player);v.dials[0]=a;v.dials[1]=b;v.dials[2]=c;
                Native950FairyRingUi.Row r=Native950FairyRingUi.row(v.code());check(r!=null&&r.ordinal==a*16+b*4+c,"Cache letter order "+v.code());check(r.key==(a+b+c==0?444:a*100+b*10+c),"Native log code "+v.code());
            }
            Native950FairyRingUi.view(f.player).select(Native950FairyRingUi.row("AIQ"));button(f,23,-1);f.run(2);
            check(f.player.matches(Native950FairyRings.NODES.get("AIQ").arrival)&&ring(f).getCharges()==9,"Wheel travel and exact charge");
            check(uuid.equals(Native950ItemState.capture(ring(f)).instanceId()),"Teleport retains ring UUID");check(Native950FairyRingUi.state(f.player).visited(Native950FairyRingUi.row("AIQ")),"Actual travel earns log row");
            open(f);button(f,44,3);check(Native950FairyRingUi.state(f.player).favourites[0]==3&&f.player.getVarsManager().getBitValue(48975)==3,"Native star adds favourite");
            byte[] saved=Native950FeatureState.stored(f.player).get(210);button(f,44,2);check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(210)),"Unvisited row cannot become favourite");
            for(int i=0;i<3;i++){button(f,70,-1);f.button(1477,897,1,i,-1);inputs++;f.run(1);check(Native950FairyRingUi.state(f.player).sort==i&&f.player.getVarsManager().getBitValue(12077)==i,"Saved native sorting "+i);}
            f.button(1477,897,1,0,-1);inputs++;check(Native950FairyRingUi.state(f.player).sort==2,"Unarmed dropdown refused");
            button(f,48,3);check(Native950FairyRingUi.view(f.player).code().equals("AIQ")&&ring(f).getCharges()==9,"Log Select configures without teleport by default");
            button(f,59,-1);check(Native950FairyRingUi.state(f.player).immediate,"Autoteleport checkbox saved");button(f,48,3);f.run(2);check(ring(f).getCharges()==8&&Native950FairyRingUi.view(f.player)==null,"Immediate log travel consumes exactly one charge");
            open(f);f.button(784,42,1,-1,-1);inputs++;f.run(2);check(ring(f).getCharges()==7,"Favourite keyboard operation teleports");
            f=f.relog("fairy-relog");check(ring(f).getCharges()==7&&uuid.equals(Native950ItemState.capture(ring(f)).instanceId()),"Real save/relog keeps exact charged item");
            check(Native950FairyRingUi.state(f.player).sort==2&&Native950FairyRingUi.state(f.player).immediate&&Native950FairyRingUi.state(f.player).favourites[0]==3,"Real save/relog retains log preferences");
            open(f);button(f,44,3);check(Native950FairyRingUi.state(f.player).favourites[0]==0,"Remove favourite");button(f,57,-1);int before=ring(f).getCharges();f.button(784,23,1,-1,-1);inputs++;f.run(1);check(ring(f).getCharges()==before,"Closed screen cannot teleport");
            open(f);f.move(f.player.getX()+1,f.player.getY(),f.player.getPlane());f.button(784,23,1,-1,-1);inputs++;check(ring(f).getCharges()==before&&Native950FairyRingUi.view(f.player)==null,"Walking cancels without charge");
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);Native950FairyRingUi.open(f.player,f.slot(41076));check(Native950FairyRingUi.view(f.player)==null,"Staff required before Fairy Tale III");check(!Native950FairyRingUi.travel(f.player,f.slot(41076),"AIQ")&&ring(f).getCharges()==before,"Direct travel also enforces staff");
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(9084,1));open(f);button(f,57,-1);
            // Known destination gates are the same fields read by the cache's travel log.
            Native950ArchaeologyUi.varbit(f.player,18021,224);check(!Native950FairyRingUi.travel(f.player,f.slot(41076),"AIS")&&ring(f).getCharges()==before,"Quest-locked destination preserves charge");
            if(Native950FairyRings.NODES.containsKey("AIS")){Native950ArchaeologyUi.varbit(f.player,18021,225);check(Native950FairyRingUi.travel(f.player,f.slot(41076),"AIS"),"Unlocked Naragi destination");f.run(2);before--;}
            check(Native950FairyRingUi.travel(f.player,f.slot(41076),"AKR"),"Unused combination still teleports");f.run(2);before--;check(f.player.matches(Native950FairyRings.INVALID_LANDING)&&ring(f).getCharges()==before,"Invalid code lands beside Zanaris and costs one");
            open(f);final int selected=f.slot(41076);final Item source=ring(f);f.player.getInventory().items.set(selected,Native950ItemState.copy(source));button(f,23,-1);check(ring(f).getCharges()==before&&Native950FairyRingUi.view(f.player)==null,"Equal-copy replacement invalidates session");
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemTeleport(WorldTile t){return false;}});open(f);button(f,23,-1);check(ring(f).getCharges()==before,"Teleport refusal preserves charge");Native950FairyRingUi.close(f.player);f.player.getControlerManager().forceStop();
            final int at=f.slot(41076);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemTeleport(WorldTile t){player.getInventory().items.set(at,Native950ItemState.copy(player.getInventory().getItem(at)));return true;}});
            open(f);button(f,23,-1);check(ring(f).getCharges()==before,"Teleport callback replacement cannot debit/teleport");Native950FairyRingUi.close(f.player);f.player.getControlerManager().forceStop();
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int id,int packet){Native950FairyRingUi.close(player);return true;}});open(f);saved=Native950FeatureState.stored(f.player).get(210);button(f,59,-1);check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(210)),"Callback window closure cannot change saved settings");f.player.getControlerManager().forceStop();
            Native950FeatureState known=Native950FeatureState.stored(f.player);
            for(byte[] bad:new byte[][]{{2},{1},new byte[33]}){Native950FeatureState.put(f.player,210,bad);Native950FairyRingUi.open(f.player,f.slot(41076));check(Native950FairyRingUi.view(f.player)==null&&!Native950FairyRingUi.travel(f.player,f.slot(41076),"AIP")&&Arrays.equals(bad,Native950FeatureState.stored(f.player).get(210)),"Future/malformed history remains opaque");}known.commit(f.player);
            Native950FeatureState full=known.with(210,null);for(int t=60000;t<60500;t++){try{full=full.with(t,new byte[]{1});}catch(IllegalArgumentException cap){break;}}full.commit(f.player);check(!Native950FairyRingUi.travel(f.player,f.slot(41076),"AIP")&&ring(f).getCharges()==before,"Unsavable travel cannot spend charge");known.commit(f.player);
            charged(f,1);open(f);button(f,23,-1);f.run(2);check(f.amount(41076)==0&&f.player.matches(Native950FairyRings.HUB.arrival),"Final charge crumbles only after accepted travel");
            f.clearInventory();f.give(41075,2);f.give(1511,27);f.run(2);int inactive=f.slot(41075);check(!Native950FairyRingUi.activate(f.player,inactive,41075,41076)&&f.amount(41075)==2,"Full backpack preserves stack on activation refusal");
            f.player.getInventory().items.set(inactive,new Item(41075,1));check(Native950FairyRingUi.activate(f.player,inactive,41075,41076)&&f.amount(41076)==1&&f.amount(1511)==27,"Final stack member may reuse its slot");
            Native950FairyRingUi.State seeded=new Native950FairyRingUi.State();List<Native950FairyRingUi.Row> available=new ArrayList<>();
            for(Native950FairyRingUi.Row r:Native950FairyRingUi.ROWS)if(Native950FairyRingUi.accessible(f.player,r)){seeded.visit(r);available.add(r);}
            check(available.size()>10,"More than ten ordinary unlocked log destinations");Native950FeatureState.put(f.player,210,seeded.encode());open(f);
            for(int i=0;i<10;i++){button(f,44,available.get(i).ordinal);check(Native950FairyRingUi.state(f.player).favourites[i]==available.get(i).key,"Favourite slot "+i);}
            saved=Native950FeatureState.stored(f.player).get(210);button(f,44,available.get(10).ordinal);check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(210)),"Eleventh favourite preserves ten entries");button(f,57,-1);
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);Native950QuestCatalog.Quest third=null;for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if(q.name.contains("Fairy Tale III"))third=q;
            check(third!=null,"Native Fairy Tale III catalogue identity");int completion=Integer.MAX_VALUE;for(int[] variable:third.varbits)completion=Math.min(completion,variable[2]);for(int[] variable:third.varps)completion=Math.min(completion,variable[2]);check(completion<Integer.MAX_VALUE,"Cache quest completion threshold");
            Native950QuestProgress.set(f.player,third.key,completion,0);check(Native950FairyRingUi.staff(f.player),"Earned Fairy Tale III removes staff requirement");open(f);button(f,57,-1);
        }finally{f.close();}
    }
    static void worn()throws Exception{
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            f.clear();f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(772,1));f.give(41076,1);Native950InventionSupportDevices.setCharged(f.player,f.slot(41076),41076,2);f.run(2);
            com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(41076);int wear=-1;for(int i=0;i<5;i++)if("Wear".equalsIgnoreCase(d.inventoryOptions[i]))wear=i+1;
            check(wear>0,"Native ring Wear option");f.button(41076,wear);f.run(2);int slot=-1;for(int i=0;i<19;i++){Item item=f.player.getEquipment().getItem(i);if(item!=null&&item.getId()==41076)slot=i;}
            check(slot>=0,"Actual native ring equipment transaction");int option=-1;String[] wornOptions=d.getEquipmentOptions();for(int i=0;i<wornOptions.length;i++)if("Teleport".equalsIgnoreCase(wornOptions[i]))option=i+1;
            check(option>0,"Native worn Teleport option");int hash=(1462<<16)|31;io.netty.buffer.ByteBuf bytes=io.netty.buffer.Unpooled.buffer(10);int[] opcodes={18,122,89,100,81,126,49,66,31,59};bytes.writeByte((opcodes[option-1]+f.clientCipher.getAsInt())&255);bytes.writeMedium(41076);bytes.writeByte(hash>>>16);bytes.writeByte(hash>>>24);bytes.writeByte(hash);bytes.writeByte(hash>>>8);bytes.writeShort(slot);f.send(bytes);inputs++;f.run(2);
            check(Native950InventionScreens.isOpen(f.player,784),"Encrypted worn Teleport opens784");check(Native950FairyRingUi.travel(f.player,slot+100,"AIP"),"Worn ring travels");f.run(2);check(f.player.getEquipment().getItem(slot).getCharges()==1,"Worn travel debits same equipped item");
            check(Native950FairyRingUi.travel(f.player,slot+100,"AIQ"),"Final worn charge accepted");f.run(2);check(f.player.getEquipment().getItem(slot)==null,"Empty worn ring removed");
        }
    }
}

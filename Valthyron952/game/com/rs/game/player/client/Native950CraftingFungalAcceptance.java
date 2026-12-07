package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
/** Encrypted use of exact flakes on web: no chooser, one receipt, shared five-use thread and callback custody. */
public final class Native950CraftingFungalAcceptance {
    static int checks;
    static void check(boolean b,String text){checks++;if(!b)throw new AssertionError(text);}
    static void setup(Native950ProductionUiAcceptance.Fixture f,int[] row,int count){f.player.getControlerManager().removeControlerWithoutCheck();f.clear();f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);Native950FeatureState.put(f.player,203,null);f.level(Skills.CRAFTING,row[4]);f.give(row[0],count);f.give(row[1],row[3]*count);f.give(1734,1);f.run(2);}
    static void use(Native950ProductionUiAcceptance.Fixture f,int[] row,boolean reverse){f.use(row[reverse?0:1],row[reverse?1:0]);check(!f.menu().isOpen()&&!f.player.getDialogueManager().hasDialogue(),"Documented direct use has no chooser");}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950CraftingFungal.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            for(int[] row:Native950CraftingFungal.ROWS){
                setup(f,row,2);double xp=f.xp(Skills.CRAFTING);use(f,row,false);f.run(row[6]-1);check(f.amount(row[2])==0&&f.xp(Skills.CRAFTING)==xp,"No early receipt "+row[2]);f.run(1);
                check(f.amount(row[2])==1&&f.amount(row[0])==1&&f.amount(row[1])==row[3]&&f.xp(Skills.CRAFTING)==xp+row[5],"Exact one piece, materials and XP "+row[2]);
                check(f.amount(1734)==1&&Native950CraftingAction.threadLeft(f.player)==4,"One of five spool uses "+row[2]);f.run(20);check(f.amount(row[2])==1,"One use never starts an automatic batch");
                use(f,row,true);f.run(row[6]);check(f.amount(row[2])==2&&f.amount(row[0])==0&&f.amount(row[1])==0,"Reverse item order performs one next piece");
                setup(f,row,1);f.level(Skills.CRAFTING,row[4]-1);use(f,row,false);f.run(row[6]+2);check(f.amount(row[2])==0&&f.amount(row[0])==1,"Below level refuses");
                setup(f,row,1);f.level(Skills.CRAFTING,row[4]-1);f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,row[4]);use(f,row,false);f.run(row[6]);check(f.amount(row[2])==1,"Current Crafting boost works");
                setup(f,row,1);for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);f.run(2);use(f,row,false);f.run(row[6]);check(f.amount(row[2])==1,"Full backpack replaces selected web");
            }
            int[] row=Native950CraftingFungal.ROWS[8];setup(f,row,5);double xp=f.xp(Skills.CRAFTING);
            for(int n=0;n<5;n++){use(f,row,false);f.run(row[6]+2);check(f.amount(row[2])==n+1&&f.amount(1734)==(n==4?0:1),"Five manually selected ponchos use one whole spool "+n);
                if(n==1){ByteArrayOutputStream out=new ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new DataOutputStream(out));Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(out.toByteArray()))).commit(f.player);check(Native950CraftingAction.threadLeft(f.player)==3,"Saved checkpoint retains exact spool remainder");}}
            check(f.xp(Skills.CRAFTING)==xp+5000&&Native950FeatureState.stored(f.player).get(203)==null,"Five pieces exact5000XP and empty spool field");
            setup(f,row,1);Native950Toolbelt.state(f.player).remove(1733);use(f,row,false);f.run(7);check(f.amount(row[2])==0,"Needle absent from backpack and belt refuses");f.give(1733,1);f.run(2);use(f,row,false);f.run(5);check(f.amount(row[2])==1,"Backpack needle works");Native950Toolbelt.state(f.player).put(1733,1733);
            setup(f,row,1);f.level(Skills.CRAFTING,99);f.player.getInventory().items.set(f.slot(1734),null);f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9780,1));f.run(2);use(f,row,false);f.run(5);check(f.amount(row[2])==1&&Native950FeatureState.stored(f.player).get(203)==null,"Actual cape supplies thread without changing spool state");
            setup(f,row,2);use(f,row,false);f.run(2);f.input.walking();f.run(6);check(f.amount(row[2])==0&&f.amount(row[0])==2&&Native950CraftingAction.threadLeft(f.player)==0,"Walking preserves all materials and spool uses");
            setup(f,row,1);Native950FeatureState.put(f.player,203,new byte[]{2,5});use(f,row,false);f.run(7);check(f.amount(row[2])==0&&Arrays.equals(Native950FeatureState.stored(f.player).get(203),new byte[]{2,5}),"Unknown thread version preserved and refused");
            setup(f,row,1);Native950FeatureState full=Native950FeatureState.EMPTY;for(int tag=1000;tag<1128;tag++)full=full.with(tag,new byte[]{1});full.commit(f.player);use(f,row,false);f.run(7);check(f.amount(row[2])==0&&Native950FeatureState.stored(f.player)==full,"Full envelope refuses before consuming first spool use");Native950FeatureState.EMPTY.commit(f.player);
            for(int mode=0;mode<11;mode++){
                setup(f,row,1);if(mode==9)f.level(Skills.CRAFTING,99);final int m=mode;xp=f.xp(Skills.CRAFTING);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(m==4)player.getActionManager().forceStop();return true;}
                    public boolean canAddInventoryItem(int id,int n){if(id!=row[2])return true;if(m==0)return false;if(m==1)player.getInventory().items.set(f.slot(row[0]),new Item(row[0],1));
                        if(m==2)player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,row[4]-1);if(m==3)player.getActionManager().setAction(new Native950RunecraftingBowAcceptance.Replacement());
                        if(m==5)Native950FeatureState.put(player,203,new byte[]{1,2});if(m==6)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                        if(m==7){player.getActionManager().getAction().processWithDelay(player);return false;}if(m==8)player.getControlerManager().removeControlerWithoutCheck();
                        if(m==9)player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9780,1));if(m==10)player.getInventory().items.set(f.slot(row[1]),new Item(row[1],row[3]));return true;}});
                use(f,row,false);f.run(row[6]);check(f.amount(row[2])==0&&f.amount(row[0])==1&&f.amount(row[1])==row[3]&&f.amount(1734)==1&&f.xp(Skills.CRAFTING)==xp,"Refused callback preserves exact resources/XP "+mode);
                if(mode==3)check(f.player.getActionManager().getAction() instanceof Native950RunecraftingBowAcceptance.Replacement,"Replacement action survives");
                check(Native950CraftingAction.threadLeft(f.player)==(mode==5?2:0),"No obsolete spool debit "+mode);
            }
            setup(f,row,2);int first=f.slot(row[0]),second=-1;for(int n=first+1;n<28;n++)if(f.player.getInventory().getItem(n)!=null&&f.player.getInventory().getItem(n).getId()==row[0])second=n;
            Item original=f.player.getInventory().getItem(first);int flakeSlot=f.slot(row[1]),hash=1473<<16|5;io.netty.buffer.ByteBuf packet=io.netty.buffer.Unpooled.buffer(19);packet.writeByte((69+f.clientCipher.getAsInt())&255);
            packet.writeByte(flakeSlot>>>8);packet.writeByte(flakeSlot+128);packet.writeByte(row[1]>>>16);packet.writeByte(row[1]);packet.writeByte(row[1]>>>8);packet.writeByte(hash>>>8);packet.writeByte(hash);packet.writeByte(hash>>>24);packet.writeByte(hash>>>16);packet.writeShort(second);packet.writeByte(hash>>>8);packet.writeByte(hash);packet.writeByte(hash>>>24);packet.writeByte(hash>>>16);packet.writeMediumLE(row[0]);f.send(packet);f.run(row[6]);
            check(f.amount(row[2])==1&&f.player.getInventory().getItem(first)==original,"Native pair consumes exact selected second web");
            setup(f,row,1);Native950FeatureState.put(f.player,203,new byte[]{1,1});double fifthXp=f.xp(Skills.CRAFTING);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){return id!=1734;}});use(f,row,false);f.run(5);
            check(f.amount(row[2])==0&&f.amount(row[0])==1&&f.amount(row[1])==row[3]&&f.amount(1734)==1&&f.xp(Skills.CRAFTING)==fifthXp&&Native950CraftingAction.threadLeft(f.player)==1,"Refused fifth-use thread debit preserves every resource and the last use");f.player.getControlerManager().removeControlerWithoutCheck();use(f,row,false);f.run(5);check(f.amount(row[2])==1&&f.amount(1734)==0&&Native950CraftingAction.threadLeft(f.player)==0,"Successful retry spends the fifth thread use once");
            setup(f,row,1);int web=f.slot(row[0]),flakes=f.slot(row[1]);check(!Native950CraftingFungal.use(f.player,web,flakes,()->f.player.getInventory().items.set(web,new Item(row[0],1))),"Cleanup cannot replace selected web");
            setup(f,row,1);check(!Native950CraftingFungal.use(f.player,f.slot(row[0]),f.slot(row[1]),()->Native950InventionScreens.openCentral(f.player,848,480,280)),"Cleanup foreign modal remains untouched");Native950InventionScreens.closeCentral(f.player,848);
            setup(f,row,1);WorldObject crafter=f.station(106594);Native950PortableCrafter.attune(f.player,crafter);xp=f.xp(Skills.CRAFTING);use(f,row,false);f.run(5);check(Math.abs(f.xp(Skills.CRAFTING)-xp-1100)<0.001,"Existing attuned portable bonus applies once to direct creation");
        }return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: direct fungal armour "+checks+" checks");
    }
}

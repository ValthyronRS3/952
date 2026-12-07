package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.dialogue.Dialogue;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted inventory/Make-X routes, exact Wiki timing and adversarial material custody. */
public final class Native950CraftingBowMaterialsAcceptance {
    static int checks;
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static Native950Production.Recipe recipe(int id){return Native950CraftingBowMaterials.recipe(id);}
    static void supplies(Native950ProductionUiAcceptance.Fixture f,int id,int n){f.clear();f.level(Skills.CRAFTING,90);for(Item i:recipe(id).consumed())f.give(i.getId(),i.getAmount()*n);f.run(2);}
    static void menu(Native950ProductionUiAcceptance.Fixture f,int id,int n){
        check(f.menu().isNativeOpen(),"Authored native Make-X available "+id);Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());int ordinal=-1;
        for(int i=0;i<category.displayIds.length;i++)if(category.displayIds[i]==id)ordinal=i;
        check(ordinal>=0,"Exact cache card retained "+id);f.nativeButton(1371,22,1+4*ordinal,id);check(f.menu().maximumQuantity()>=n,"Bounded materials quantity");f.nativeButton(1371,20,n-1,-1);f.response(1370,30);
    }
    static void empty(Native950ProductionUiAcceptance.Fixture f,int slot){int hash=(1473<<16)|5;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((49+f.clientCipher.getAsInt())&255);b.writeMedium(58142);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);}
    static final class ReplacementDialogue extends Dialogue {public void start(){sendOptionsDialogue("Other action","Continue");}public void run(int a,int b){}public void finish(){}}
    public static void main(String[]args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950CraftingBowMaterials.verify();
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            for(int id=58142;id<=58144;id++){supplies(f,id,1);double xp=f.xp(Skills.CRAFTING);f.button(id-1,1);check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==0,"Unearned gate shows authentic native fallback "+id);check(f.amount(id)==0&&f.xp(Skills.CRAFTING)==xp,"No unearned product or XP");}
            f.input.walking();Native950FletchQuestAcceptance.earned(f);
            for(int id=58142;id<=58144;id++){
                supplies(f,id,2);double xp=f.xp(Skills.CRAFTING);f.button(id-1,1);check(!f.menu().isOpen(),"Ready inventory Craft directly starts one "+id);
                if(id==58144){check(f.amount(id)==0&&f.xp(Skills.CRAFTING)==xp,"Composite waits its exact one tick");f.run(1);}
                check(f.amount(id)==1&&f.xp(Skills.CRAFTING)==xp+10,"Wiki0/0/1 exact first output and10XP "+id);
                check(f.player.getInterfaceManager().containsInterface(1189),"Actual item result dialogue "+id);f.response(1189,20);f.response(1189,20);f.run(2);
                check(f.amount(id)==1&&f.amount(id-1)==1&&f.xp(Skills.CRAFTING)==xp+10,"One direct craft and duplicate Continue has no cost");
                supplies(f,id,3);xp=f.xp(Skills.CRAFTING);Item[] inputs=recipe(id).consumed();f.use(inputs[0].getId(),inputs[1].getId());menu(f,id,3);
                if(id==58144){check(f.amount(id)==0,"Make-X composite waits first tick");for(int tick=1;tick<=3;tick++){f.run(1);check(f.amount(id)==tick&&f.xp(Skills.CRAFTING)==xp+tick*10,"Exact one-tick repeated composite "+tick);}}
                else check(f.amount(id)==3&&f.xp(Skills.CRAFTING)==xp+30,"Zero-tick bounded Make-X batch "+id);
                for(Item in:inputs)check(f.amount(in.getId())==0,"Exact ordinary recipe material spent "+in.getId());
                supplies(f,id,1);f.player.getInventory().items.set(f.slot(inputs[1].getId()),null);f.run(2);f.button(id-1,1);check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==0,"Missing material opens native fallback "+id);
                supplies(f,id,1);f.level(Skills.CRAFTING,89);f.button(id-1,1);check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==0,"Drained level refuses "+id);f.input.walking();f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,90);f.button(id-1,1);if(id==58144)f.run(1);check(f.amount(id)==1,"Boosted90 accepted "+id);
                supplies(f,id,1);while(f.player.getInventory().getFreeSlots()>0)f.give(1511,1);f.run(2);f.button(id-1,1);if(id==58144)f.run(1);check(f.amount(id)==1,"Full backpack replacing ingredients "+id);
                supplies(f,id,2);int first=f.slot(id-1),second=-1;Item original=f.player.getInventory().getItem(first);for(int s=first+1;s<28;s++){Item i=f.player.getInventory().getItem(s);if(i!=null&&i.getId()==id-1){second=s;break;}}
                check(second>=0,"Second exact primary exists");f.nativeButton(1473,5,second,id-1);if(id==58144)f.run(1);check(f.amount(id)==1&&f.player.getInventory().getItem(first)==original,"Clicked primary is consumed, earlier lookalike is preserved");
                for(int mode=0;mode<7;mode++){
                    supplies(f,id,1);final int product=id,m=mode;double before=f.xp(Skills.CRAFTING);
                    f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int output,int n){if(output!=product)return true;
                        if(m==0)return false;if(m==1)player.getInventory().items.set(f.slot(product-1),new Item(product-1));if(m==2)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                        if(m==3)player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,89);if(m==4)Native950FeatureState.put(player,205,null);
                        if(m==5)player.getActionManager().setAction(new Native950CraftingBowProjectsAcceptance.Replacement());if(m==6)player.getDialogueManager().startDialogue(new ReplacementDialogue());return true;}});
                    f.button(id-1,1);if(id==58144)f.run(1);check(f.amount(id)==0&&f.amount(id-1)==1&&f.xp(Skills.CRAFTING)==before,"Callback refusal conserves costs/XP "+id+"/"+mode);
                    if(mode==5)check(f.player.getActionManager().getAction() instanceof Native950CraftingBowProjectsAcceptance.Replacement,"Replacement action kept");
                    if(mode==6)check(f.player.getDialogueManager().getDialogue() instanceof ReplacementDialogue,"Replacement dialogue kept");
                    f.player.getControlerManager().removeControlerWithoutCheck();if(mode==4){f.input.walking();Native950FletchQuestAcceptance.earned(f);}
                }
                supplies(f,id,1);final int product=id;boolean[] nested={true};f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int out,int n){if(out==product)nested[0]=recipe(product).complete(player);return true;}});
                f.button(id-1,1);if(id==58144)f.run(1);check(!nested[0]&&f.amount(id)==1,"Nested completion cannot duplicate outputs "+id);f.player.getControlerManager().removeControlerWithoutCheck();
                supplies(f,id,1);int slot=f.slot(id-1);Native950CraftingBowMaterials.item(f.player,slot,"Craft",()->f.player.getInventory().items.set(slot,new Item(product-1)));check(f.amount(id)==0&&!f.menu().isOpen(),"Pre-cleanup primary snapshot preserved "+id);
                supplies(f,id,1);int source=f.slot(id-1),target=f.slot(recipe(id).consumed()[1].getId());Native950CraftingBowMaterials.use(f.player,source,target,()->f.player.getInventory().items.set(source,new Item(product-1)));check(f.amount(id)==0&&!f.menu().isOpen(),"Pair cleanup cannot substitute a lookalike source "+id);
                supplies(f,id,1);Item[] material=recipe(id).consumed();f.use(material[0].getId(),material[1].getId());f.player.getInventory().items.set(f.slot(id-1),new Item(id-1));f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(2);check(f.amount(id)==0,"Make-X exact material replacement refuses "+id);
                supplies(f,id,1);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int in,int n){Native950FeatureState.put(player,205,null);return true;}});
                double before=f.xp(Skills.CRAFTING);check(!recipe(id).complete(f.player)&&f.amount(id)==0&&f.amount(id-1)==1&&f.xp(Skills.CRAFTING)==before,"Direct recipe completion also rechecks achievement after callback");f.player.getControlerManager().removeControlerWithoutCheck();Native950FletchQuestAcceptance.earned(f);
            }
            supplies(f,58144,1);f.button(58143,1);f.input.walking();f.run(2);check(f.amount(58144)==0&&f.amount(58143)==1,"Composite movement before first tick cancels");
            f.clear();f.give(58142,2);f.run(2);int first=f.slot(58142),second=first+1;Item original=f.player.getInventory().getItem(first);empty(f,second);check(f.amount(58142)==1&&f.amount(1925)==1&&f.player.getInventory().getItem(first)==original,"Exact selected glue Empty returns bucket");
            f.clear();f.give(58142,1);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});empty(f,f.slot(58142));check(f.amount(58142)==1&&f.amount(1925)==0,"Empty refusal conserves source");f.player.getControlerManager().removeControlerWithoutCheck();
            supplies(f,58142,1);WorldObject portable=f.station(Native950PortableCrafter.FIRST);Native950PortableCrafter.attune(f.player,portable);double before=f.xp(Skills.CRAFTING);f.button(58141,1);check(f.amount(58142)==1&&f.xp(Skills.CRAFTING)==before+11,"Existing portable10percent Crafting boost retained");
            supplies(f,58142,1);f.player.setLocation(new WorldTile(portable.getX()-1,portable.getY(),portable.getPlane()));f.player.resetMasks();f.run(2);f.object(portable,1);f.run(2);menu(f,58142,1);check(f.amount(58142)==1,"Actual portable native card uses the guarded instant path");
        }return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" native bow-material direct/fallback/zero-or-one-tick/custody checks");
    }
}

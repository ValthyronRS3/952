package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Three authored backpack Craft cards; exact five-tick receipts and all-or-nothing inputs. */
public final class Native950RunecraftingArmourAcceptance {
    static int checks;static byte[] earned;
    static void check(boolean b,String text){checks++;if(!b)throw new AssertionError(text);}
    static void setup(Native950ProductionUiAcceptance.Fixture f,Native950RunecraftingArmour.Row row,int count){
        f.player.getControlerManager().removeControlerWithoutCheck();f.clear();Native950FeatureState.put(f.player,212,earned);f.level(Skills.RUNECRAFTING,90);
        for(Item input:row.inputs)f.give(input.getId(),input.getAmount()*count);f.run(2);
    }
    static void open(Native950ProductionUiAcceptance.Fixture f,Native950RunecraftingArmour.Row row,int max){
        f.button(row.source,1);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==(row.requirement==323?8599:11201),"Actual native armour category "+row.product);
        check(f.menu().selectedDisplayId()==row.product&&f.menu().maximumQuantity()==max,"Exact card and material maximum "+row.product);
        check(!f.player.getDialogueManager().hasDialogue(),"No chat selector substitution");
    }
    static void make(Native950ProductionUiAcceptance.Fixture f,int n){f.nativeButton(1371,20,n-1,-1);f.response(1370,30);}
    static void conserved(Native950ProductionUiAcceptance.Fixture f,Native950RunecraftingArmour.Row row,int n,double xp,String why){
        check(f.amount(row.product)==0&&f.xp(Skills.RUNECRAFTING)==xp,"No output or XP "+why);for(Item in:row.inputs)check(f.amount(in.getId())==n*in.getAmount(),"Exact input conserved "+why+":"+in.getId());
    }
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950RunecraftingArmour.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950CraftingMasterworkAcceptance.earned(f);earned=Native950FeatureState.stored(f.player).get(212);
            for(Native950RunecraftingArmour.Row row:Native950RunecraftingArmour.ROWS){
                setup(f,row,3);double xp=f.xp(Skills.RUNECRAFTING),magic=f.xp(Skills.MAGIC);open(f,row,3);f.run(10);conserved(f,row,3,xp,"opening");
                check(f.player.getVarsManager().getBitValue(row.requirement==323?58098:60840)==1,"Native earned requirement is published");
                f.response(1188,8);f.nativeButton(1370,30,-1,-1);check(f.menu().isNativeOpen(),"Old dialogue and wrong ordinary Make packets cannot submit");
                make(f,2);f.run(4);conserved(f,row,3,xp,"before fifth tick");f.run(1);check(f.amount(row.product)==1&&f.xp(Skills.RUNECRAFTING)==xp+10,"Fifth tick gives one product and ten RC XP");
                for(Item in:row.inputs)check(f.amount(in.getId())==in.getAmount()*2,"Exact single receipt costs "+in.getId());
                check(Native950ItemState.capture(f.player.getInventory().getItem(f.slot(row.product))).isEmpty()&&f.xp(Skills.MAGIC)==magic,"Unimbued item is ordinary; later Magic progress/XP is absent");
                f.run(4);check(f.amount(row.product)==1,"Next receipt waits another full five ticks");f.run(1);check(f.amount(row.product)==2&&f.xp(Skills.RUNECRAFTING)==xp+20,"Exact requested repeat");
                f.response(1370,30);f.run(12);check(f.amount(row.product)==2,"Stale Make cannot consume spare ingredients");
                setup(f,row,1);open(f,row,1);f.nativeButton(1370,32,-1,-1);make(f,1);f.run(6);check(f.amount(row.product)==0,"Native close cancels selection");
                setup(f,row,1);open(f,row,1);f.input.walking();make(f,1);f.run(6);check(f.amount(row.product)==0,"Walking cancels native selection");
                setup(f,row,1);open(f,row,1);f.player.getInventory().items.set(f.slot(row.source),new Item(row.source,1));make(f,1);f.run(6);check(f.amount(row.product)==0,"Equal-copy source replacement refuses");
                setup(f,row,1);f.level(Skills.RUNECRAFTING,89);open(f,row,0);make(f,1);f.run(6);check(f.amount(row.product)==0,"Low level refuses");
                setup(f,row,1);f.level(Skills.RUNECRAFTING,89);f.player.getSkills().setLevelWithoutRefresh(Skills.RUNECRAFTING,90);open(f,row,1);make(f,1);f.run(5);check(f.amount(row.product)==1,"Current boost permits90");
                setup(f,row,1);Native950FeatureState.put(f.player,212,null);open(f,row,0);make(f,1);f.run(6);check(f.amount(row.product)==0,"Possession alone cannot grant earned permission");
                setup(f,row,1);Native950FeatureState.put(f.player,212,Native950CraftingMasterwork.encode(row.requirement==323?992:31));open(f,row,0);check(f.menu().maximumQuantity()==0,"Opposite achievement cannot bypass required set");
                setup(f,row,1);Native950FeatureState.put(f.player,212,new byte[]{2,4,5});open(f,row,0);make(f,1);f.run(6);check(f.amount(row.product)==0&&Native950FeatureState.stored(f.player).get(212)[0]==2,"Future saved version remains opaque and locked");
                setup(f,row,1);for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);f.run(2);open(f,row,1);make(f,1);f.run(5);check(f.amount(row.product)==1,"Full backpack reuses consumed slot");
                setup(f,row,2);int first=f.slot(row.source),last=-1;for(int n=first+1;n<28;n++)if(f.player.getInventory().getItem(n)!=null&&f.player.getInventory().getItem(n).getId()==row.source)last=n;
                Item original=f.player.getInventory().getItem(first);check(last>=0,"Two distinct source objects");f.nativeButton(1473,5,last,row.source);make(f,1);f.run(5);
                check(f.amount(row.product)==1&&f.player.getInventory().getItem(first)==original,"Actual selected second instance consumed; first untouched");
                setup(f,row,1);open(f,row,1);make(f,1);f.run(2);f.level(Skills.RUNECRAFTING,89);f.run(5);check(f.amount(row.product)==0&&f.amount(row.source)==1,"Mid-action drain conserves source");
            }
            Native950RunecraftingArmour.Row row=Native950RunecraftingArmour.ROWS[0];
            for(int mode=0;mode<10;mode++){
                setup(f,row,2);final int m=mode;double xp=f.xp(Skills.RUNECRAFTING);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(m==4)player.getActionManager().forceStop();return true;}
                    public boolean canAddInventoryItem(int id,int n){if(id!=row.product)return true;if(m==0)return false;
                        if(m==1)player.getInventory().items.set(f.slot(row.source),new Item(row.source,1));
                        if(m==2)player.getSkills().setLevelWithoutRefresh(Skills.RUNECRAFTING,89);
                        if(m==3)player.getActionManager().setAction(new Native950RunecraftingBowAcceptance.Replacement());
                        if(m==5)Native950FeatureState.put(player,212,null);
                        if(m==6)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                        if(m==7){Native950RunecraftingArmour.open(player,f.slot(row.source),null);return false;}
                        if(m==8)player.getControlerManager().removeControlerWithoutCheck();
                        if(m==9){player.getActionManager().getAction().processWithDelay(player);return false;}return true;}});
                open(f,row,2);make(f,1);f.run(7);conserved(f,row,2,xp,"callback"+mode);
                if(mode==3)check(f.player.getActionManager().getAction() instanceof Native950RunecraftingBowAcceptance.Replacement,"Replacement action survives refused old action");
            }
            setup(f,row,1);int slot=f.slot(row.source);check(!Native950RunecraftingArmour.open(f.player,slot,()->f.player.getInventory().items.set(slot,new Item(row.source,1))),"Cleanup same-ID replacement refuses");
            setup(f,row,1);check(!Native950RunecraftingArmour.open(f.player,f.slot(row.source),()->Native950InventionScreens.openCentral(f.player,848,480,280)),"Cleanup foreign modal is preserved");Native950InventionScreens.closeCentral(f.player,848);
            setup(f,row,1);f.player.getInventory().getItem(f.slot(row.source)).setAmount(2);f.run(2);f.button(row.source,1);make(f,1);f.run(6);check(f.amount(row.product)==0,"Malformed nonstackable amount refuses");
        }return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: native armour Runecrafting "+checks+" checks");
    }
}

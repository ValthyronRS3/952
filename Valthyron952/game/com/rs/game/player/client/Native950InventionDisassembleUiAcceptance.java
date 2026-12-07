package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real encrypted component-pouch drag and native848 augmented-item warning. */
public final class Native950InventionDisassembleUiAcceptance {
    static int checks,inputs;
    static final class Replacement extends com.rs.game.player.actions.Action {
        public boolean start(com.rs.game.player.Player p){return true;}
        public boolean process(com.rs.game.player.Player p){return true;}
        public int processWithDelay(com.rs.game.player.Player p){return 20;}
        public void stop(com.rs.game.player.Player p){}
    }
    static void check(boolean v,String message){checks++;if(!v)throw new AssertionError(message);}
    static boolean shown(Native950InventionP2Fixture f){return Native950InventionConfirmUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,848);}
    static Item setup(Native950InventionP2Fixture f){
        Native950InventionScreens.closeAll(f.player);f.player.getControlerManager().removeControlerWithoutCheck();f.player.getActionManager().forceStop();f.clearInventory();
        Native950Invention.restoreMaterials(f.player,new int[Native950Invention.MATERIAL_SLOTS]);
        Item item=Native950InventionPerksAcceptance.augmented(4151,28761,new int[]{Native950InventionPerks.PRECISE,3});
        f.player.getInventory().items.set(0,item);f.player.getInventory().refresh();f.run(2);f.reset();return item;
    }
    static void open(Native950InventionP2Fixture f,Item item){
        f.drag(1473,5,0,item.getId(),Native950InventionUi.HASH>>>16,Native950InventionUi.HASH&65535,Native950InventionUi.SLOT,-1);inputs++;
        check(shown(f)&&f.opened(848)&&!f.player.getDialogueManager().hasDialogue(),"Actual component-pouch drag opens native848");
    }
    static void response(Native950InventionP2Fixture f,int face,int child,int slot){Native950InventionConfirmUiAcceptance.response(f,face,child,slot);inputs++;}
    static int materialCount(Native950InventionP2Fixture f){int sum=0;for(int n:Native950Invention.materials(f.player))sum+=n;return sum;}
    static double xp(Native950InventionP2Fixture f){return f.player.getSkills().getXp(Skills.INVENTION);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("disassemble-native848")){run(f);}return null;}).get(150,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" native augmented-disassembly checks / "+inputs+" encrypted inputs; exact XP/materials/gizmo returns, native warning and adversarial custody");System.exit(0);
    }
    static void run(Native950InventionP2Fixture f)throws Exception{
        f.inventor();Native950InventionDiscovery.discoverAll(f.player);
        Item item=setup(f);double before=xp(f);Native950ItemState state=Native950ItemState.capture(item);open(f,item);
        Native950InventionP2Fixture.Script render=f.last(3960);
        Native950InventionP2Fixture.Script size=f.last(11145);
        check(size!=null&&size.i(0)==448&&size.i(1)==200&&size.i(4)==((848<<16)|2),"Authored warning root uses proven448-wide native geometry");
        check(render!=null&&render.s(0).equals("Disassemble")&&render.s(2).equals("DISASSEMBLE")&&render.s(3).equals("Cancel"),"Authentic warning title and positive/cancel controls");
        check(render.s(1).contains("level 9")&&render.s(1).contains("4x materials")&&render.s(1).contains("recover any installed gizmos"),"Warning reflects selected item's actual level/material/gizmo effects");
        response(f,1188,8,-1);response(f,848,22,-1);response(f,848,21,0);f.button(848,21,-1,-1,1);inputs++;
        check(shown(f)&&f.player.getInventory().getItem(0)==item&&xp(f)==before&&materialCount(f)==0,"Wrong dialogue/hidden child/slot/ordinary button cannot destroy item");
        response(f,848,12,-1);check(!shown(f)&&f.player.getInventory().getItem(0)==item&&state.equals(Native950ItemState.capture(item)),"Cancel preserves exact item/perks/XP");
        open(f,item);response(f,848,21,-1);
        double expected=Native950Invention.disassembly(4151).getXp()+Native950InventionAugmented.extraXp(9,Native950InventionAugmented.tier(item));
        check(!shown(f)&&f.amount(item.getId())==0&&f.amount(36720)==1,"Positive destroys selected equipment and returns level9 gizmo");
        check(Math.abs(xp(f)-before-expected)<.0001,"Positive awards exact tier-scaled equipment plus ordinary XP once");
        check(materialCount(f)>=4*Native950Invention.disassembly(4151).getMaterialCount()&&Native950Invention.materials(f.player)[Native950Invention.JUNK_SLOT]==0,"Level9 gives quadruple materials and no junk");
        Item gizmo=f.player.getInventory().getItem(f.slot(36720));check(gizmo.getInventionData().getGizmos()[0].getPerks()[0].getId()==Native950InventionPerks.PRECISE,"Returned gizmo retains actual perk");
        int[] stock=Native950Invention.materials(f.player);double after=xp(f);response(f,848,21,-1);check(Arrays.equals(stock,Native950Invention.materials(f.player))&&xp(f)==after&&f.amount(36720)==1,"Replayed positive cannot duplicate materials/XP/gizmo");
        for(int mode=0;mode<6;mode++){
            item=setup(f);before=xp(f);open(f,item);Item replacement=null;
            if(mode==0){replacement=Native950ItemState.copy(item);f.player.getInventory().items.set(0,replacement);}
            if(mode==1)item.getInventionData().setXp(item.getInventionData().getXp()+1);
            if(mode==2){f.button(848,32,-1,-1,1);inputs++;}
            if(mode==3)f.input.walking();
            if(mode==4){f.closeModal();inputs++;check(shown(f),"Fresh settling close echo preserves new native owner");Thread.sleep(850);f.closeModal();inputs++;}
            if(mode==5)f.player.getControlerManager().startControler(new Controller(){public void start(){}});
            response(f,848,21,-1);
            check(!shown(f)&&f.amount(item.getId())==1&&f.amount(36720)==0&&materialCount(f)==0&&xp(f)==before,"Stale/canceled warning does not commit "+mode);
            if(mode==0)check(f.player.getInventory().getItem(0)==replacement,"Equal-copy replacement retained");
        }
        for(int mode=0;mode<6;mode++){
            final Item original=setup(f);final int test=mode;final boolean[] called={false};
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){
                if(called[0])return true;called[0]=true;
                if(test==0)return false;
                if(test==1)player.getInventory().items.set(0,Native950ItemState.copy(original));
                if(test==2)Native950InventionScreens.openCentral(player,848,400,240);
                if(test==3){check(!Native950InventionDisassembleUi.open(player,0,original.getId()),"Reentrant warning open refused");response(f,848,21,-1);}
                if(test==4)player.getControlerManager().removeControlerWithoutCheck();
                if(test==5)player.getActionManager().setAction(new Replacement());
                return true;
            }});
            before=xp(f);open(f,original);response(f,848,21,-1);check(called[0],"Deletion callback reached "+mode);
            if(mode==3){check(f.amount(original.getId())==0&&f.amount(36720)==1&&xp(f)>before,"Reentrant input results in exactly one committed disassembly");}
            else check(f.amount(original.getId())==1&&f.amount(36720)==0&&materialCount(f)==0&&xp(f)==before,"Callback invalidation preserves items/materials/XP "+mode);
            if(mode==2)check(Native950InventionScreens.isOpen(f.player,848),"Replacement same-interface modal survives stale warning cleanup");
            if(mode==5)check(f.player.getActionManager().getAction() instanceof Replacement,"Replacement action survives refusal");
        }
        check(f.transport.unhandledFrameCount()==0,"All encrypted controls mapped");
    }
}

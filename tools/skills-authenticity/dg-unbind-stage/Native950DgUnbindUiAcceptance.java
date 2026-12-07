package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import java.util.Arrays;
import io.netty.buffer.Unpooled;

/** Extends the actual earned-bind, generated input and save/relogin lifecycle fixture. */
public final class Native950DgUnbindUiAcceptance {
    static void check(boolean ok,String reason){Native950DgRewardsAcceptance.check(ok,reason);}
    public static void main(String[] args){Native950DgRewardsAcceptance.main(args);}
    static void open(Native950BossSeamAcceptance.Client a,int id){Native950DgRewardsAcceptance.trash(a,id);}
    static void answer(Native950BossSeamAcceptance.Client a,int component){Native950DgRewardsAcceptance.reply(a,component);}
    static void cases(Native950BossSeamAcceptance.Client a,int id){Player p=a.player;
        byte[] state=Native950DgRewardState.read(p).encode();int held=Native950DgBinds.held(p,id);
        open(a,id);answer(a,6);check(Arrays.equals(state,Native950DgRewardState.read(p).encode())&&Native950DgBinds.held(p,id)==held,"Unoffered All cannot unbind");
        open(a,id);Native950BAraxxorAcceptance.reply(a,8);Native950DgRewardsAcceptance.tick(1);answer(a,7);
        check(Arrays.equals(state,Native950DgRewardState.read(p).encode()),"Legacy options reply cancels without unbinding");
        open(a,id);WorldTile origin=new WorldTile(p);p.setLocation(origin.transform(1,0,0));Native950DgRewardsAcceptance.tick(1);answer(a,7);
        check(Arrays.equals(state,Native950DgRewardState.read(p).encode()),"Moving one tile cancels native confirmation");p.setLocation(origin);Native950DgRewardsAcceptance.tick(2);
        open(a,id);int inv=-1,equip=-1;for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&item.getId()==id)inv=i;}
        for(int i=0;i<p.getEquipment().getItems().getItems().length;i++){Item item=p.getEquipment().getItems().get(i);if(item!=null&&item.getId()==id)equip=i;}
        check(inv>=0||equip>=0,"Earned bound item has an actual carried or worn copy");
        if(inv>=0)p.getInventory().items.set(inv,new Item(id));else p.getEquipment().getItems().set(equip,new Item(id));
        answer(a,7);check(Arrays.equals(state,Native950DgRewardState.read(p).encode()),"Equal-copy replacement cancels pending destruction");
        for(int mode=0;mode<7;mode++){final int m=mode;
            p.getControlerManager().startControler(new Controller(){public void start(){}
                boolean policy(){
                    if(m==0)return false;
                    if(m==1)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                    if(m==2){Native950DgRewardState s=Native950DgRewardState.read(player);s.selected=(s.selected+1)%4;s.prepare(player).commit(player);}
                    if(m==3){Native950DgUnbindUi.open(player,id);return false;}
                    if(m==4){Native950FeatureState.put(player,205,new byte[]{1,0,1});}
                    if(m==5){for(int i=0;i<28;i++){Item item=player.getInventory().getItem(i);if(item!=null&&item.getId()==id){player.getInventory().items.set(i,new Item(id));break;}}
                        for(int i=0;i<player.getEquipment().getItems().getItems().length;i++){Item item=player.getEquipment().getItems().get(i);if(item!=null&&item.getId()==id){player.getEquipment().getItems().set(i,new Item(id));break;}}}
                    if(m==6)Native950DestroyPrompt.shared(player).openGuarded(995,"Coins","Another action",()->true,()->{});
                    return true;
                }
                public boolean canDeleteInventoryItem(int item,int amount){return item!=id||policy();}
                public boolean canRemoveEquip(int slot,int item){return item!=id||policy();}
            });
            open(a,id);answer(a,7);check(Native950DgUnbindUi.known(Native950DgRewardState.read(p),id)&&Native950DgBinds.held(p,id)==held,"Callback mutation/refusal cannot destroy saved or physical binding mode"+mode);
            if(m==6){check(Native950DestroyPrompt.shared(p).isOpen(),"Callback-created replacement prompt survives obsolete confirmation");answer(a,8);}
            p.getControlerManager().removeControlerWithoutCheck();p.setLocation(origin);Native950DgRewardsAcceptance.tick(2);
        }
        open(a,id);Native950DestroyPrompt shared=Native950DestroyPrompt.shared(p);
        int[] replacement={0};shared.openGuarded(995,"Coins","Replacement warning",()->true,()->replacement[0]++);answer(a,7);
        check(replacement[0]==1&&Native950DgUnbindUi.known(Native950DgRewardState.read(p),id),"Replacement prompt owns callback; old bind stays intact");answer(a,7);check(replacement[0]==1,"Repeated pause cannot execute replacement twice");
        Native950DgPartyUi.closeCentral(p);Native950DgRewardsAcceptance.tick(2);
        int ammo=16091,ammoCount=Native950DgBinds.held(p,ammo),option=0;
        String[] options=Native950CacheItems.definition(ammo).inventoryOptions;for(int i=0;i<options.length;i++)if("Destroy".equalsIgnoreCase(options[i]))option=i+1;
        if(option==4)option=7;else if(option==5)option=8;
        check(option>0&&a.slot(ammo)>=0,"Actual bound ammunition backpack Destroy option exists");
        a.itemOption(a.slot(ammo),option);Native950DgRewardsAcceptance.tick(1);check(Native950DestroyPrompt.shared(p).isOpen(),"Backpack bound item shares original destroy confirmation");answer(a,8);
        check(Native950DgBinds.held(p,ammo)==ammoCount,"Backpack No preserves ammunition binding and copies");
        a.itemOption(a.slot(ammo),option);Native950DgRewardsAcceptance.tick(1);answer(a,7);
        check(Native950DgBinds.held(p,ammo)==0&&!Native950DgUnbindUi.known(Native950DgRewardState.read(p),ammo),"Backpack Yes permanently removes ammunition bind and all copies");
        a.give(17780,ammoCount);Native950DgRewardsAcceptance.tick(1);a.itemOption(a.slot(17780),3);Native950DgRewardsAcceptance.tick(2);
        check(Native950DgBinds.held(p,ammo)==ammoCount&&Native950DgUnbindUi.known(Native950DgRewardState.read(p),ammo),"Reobtaining and binding fresh ammunition restores it legitimately");
        // The preceding full lifecycle resumes and verifies confirmed deletion, floor reset and real relog.
    }
}

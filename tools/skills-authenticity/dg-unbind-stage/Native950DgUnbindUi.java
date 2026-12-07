package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.Arrays;

/** Original1183 destroy confirmation for native116's bin; no item-option dialogue substitute. */
final class Native950DgUnbindUi {
    private static final Object BUSY=new Object();
    private Native950DgUnbindUi() { }
    static final class Claim {
        final Player player;final int id;final Object channel,controller,run,dialogue,action,window;final WorldTile origin;
        final Native950Containers containers;final byte[] saved;
        final boolean fromSetup;
        final Item[][] items=new Item[2][];final int[][] ids=new int[2][],amounts=new int[2][];
        final Native950ItemState[][] states=new Native950ItemState[2][];boolean valid=true;
        Claim(Player p,int id){player=p;this.id=id;channel=p.getRealChannel();controller=p.getControlerManager().getControler();run=Native950Dungeoneering.run(p);origin=new WorldTile(p);
            dialogue=p.getDialogueManager().getDialogue();action=p.getActionManager().getAction();window=Native950DgPartyUi.existing(p);
            fromSetup=Native950DgBindsUi.opened(p);
            containers=Native950Skilling.containers(p);saved=Native950DgRewardState.read(p).encode();
            Item[][] source={p.getInventory().items.getItems(),p.getEquipment().getItems().getItems()};
            for(int c=0;c<2;c++){items[c]=source[c].clone();ids[c]=new int[source[c].length];amounts[c]=new int[source[c].length];states[c]=new Native950ItemState[source[c].length];
                for(int i=0;i<source[c].length;i++){Item item=source[c][i];ids[c][i]=item==null?-1:item.getId();amounts[c][i]=item==null?0:item.getAmount();try{states[c][i]=Native950ItemState.capture(item);}catch(IllegalArgumentException bad){valid=false;}}}
        }
        boolean current(){Player p=player;
            if(!valid||!Native950QuestExchange.ready(p)||p.isStunned()||!Native950DgBinds.inFloor(p)||run!=Native950Dungeoneering.run(p)
                    ||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||!origin.matches(p)||containers==null||containers!=Native950Skilling.containers(p)||!containers.ownsInventory(p)
                    ||dialogue!=p.getDialogueManager().getDialogue()||action!=p.getActionManager().getAction()||window!=Native950DgPartyUi.existing(p)
                    ||(fromSetup?!Native950DgBindsUi.opened(p):p.getInterfaceManager().containsInterfaceAtParent(1477,736)))return false;
            try{if(!Arrays.equals(saved,Native950DgRewardState.read(p).encode()))return false;}catch(IllegalArgumentException|IllegalStateException bad){return false;}
            Item[][] source={p.getInventory().items.getItems(),p.getEquipment().getItems().getItems()};
            for(int c=0;c<2;c++){if(source[c].length!=items[c].length)return false;for(int i=0;i<source[c].length;i++){Item item=source[c][i];
                try{if(item!=items[c][i]||(item==null?-1:item.getId())!=ids[c][i]||(item==null?0:item.getAmount())!=amounts[c][i]||!states[c][i].equals(Native950ItemState.capture(item)))return false;}catch(IllegalArgumentException bad){return false;}}}
            return true;
        }
    }
    static boolean known(Native950DgRewardState s,int id){for(int n:s.pool)if(n==id)return true;for(int n:s.ammo)if(n==id)return true;return false;}
    static void open(Player p,int id){
        if(p==null||p.getTemporaryAttributtes().containsKey(BUSY)||!Native950DgBinds.inFloor(p))return;
        Native950DestroyPrompt prompt=Native950DestroyPrompt.shared(p);if(prompt==null)return;
        try{if(!known(Native950DgRewardState.read(p),id))return;Claim claim=new Claim(p,id);if(!claim.current())return;
            String name=Native950Production.name(id);
            prompt.openGuarded(id,name,"Are you sure you want to destroy this item?<br>Destroying this item will also unbind it.",claim::current,()->commit(claim));
        }catch(IllegalArgumentException|IllegalStateException bad){p.sendMessage("Your saved bindings are unavailable; nothing has been destroyed.");}
    }
    static boolean commit(Claim claim){Player p=claim.player;if(p.getTemporaryAttributtes().containsKey(BUSY)||!claim.current())return false;
        Native950DestroyPrompt prompt=Native950DestroyPrompt.shared(p);if(prompt==null||prompt.isOpen())return false;
        Native950FeatureState all=Native950FeatureState.stored(p);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            for(int i=0;i<claim.items[0].length;i++){Item item=claim.items[0][i];if(item!=null&&item.getId()==claim.id&&!p.getControlerManager().canDeleteInventoryItem(claim.id,item.getAmount()))return false;}
            for(int i=0;i<claim.items[1].length;i++){Item item=claim.items[1][i];if(item!=null&&item.getId()==claim.id&&!p.getControlerManager().canRemoveEquip(i,claim.id))return false;}
            if(!claim.current()||all!=Native950FeatureState.stored(p)||prompt!=Native950DestroyPrompt.shared(p)||prompt.isOpen())return false;
            return Native950DgBinds.destroy(p,claim.id);
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
}

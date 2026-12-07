package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import java.util.Collections;

/** Wiki Transcript:Unwrapped masterwork staff grip36687271: genuine choice, then original Make-X. */
final class Native950RunecraftingGripUi {
    private Native950RunecraftingGripUi() { }
    static final class Claim {
        final Player player;final WorldObject altar;final WorldTile origin;final Object controller,channel;
        final Item[] items=new Item[28];final Native950ItemState[] states=new Native950ItemState[28];final int[] amounts=new int[28],ids=new int[28];
        boolean valid=true;
        Claim(Player p,WorldObject altar){player=p;this.altar=altar;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();
            for(int i=0;i<28;i++){items[i]=p.getInventory().getItem(i);amounts[i]=items[i]==null?0:items[i].getAmount();ids[i]=items[i]==null?-1:items[i].getId();try{states[i]=Native950ItemState.capture(items[i]);}catch(IllegalArgumentException bad){valid=false;}}}
        boolean current(){Player p=player;
            if(!valid||!Native950Production.Recipe.ready(p)||!Native950Runecrafting.stationary(p)||Native950Thieving.underCombat(p)
                    ||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!p.matches(origin)
                    ||Native950RunecraftingMasterwork.altarKey(altar)<0||com.rs.game.World.getObjectWithType(altar,altar.getType())!=altar||!Native950Mining.current(altar)||!Native950Mining.inReach(p,altar))return false;
            for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);try{if(item!=items[i]||(item==null?0:item.getAmount())!=amounts[i]||(item==null?-1:item.getId())!=ids[i]||!states[i].equals(Native950ItemState.capture(item)))return false;}catch(IllegalArgumentException bad){return false;}}return true;
        }
        String refusal(){if(!current())return "The altar or your selected materials have changed.";
            if(player.getSkills().getLevel(Skills.RUNECRAFTING)<110)return "You need a Runecrafting level of 110 to make a masterwork staff grip.";
            if(player.getInventory().getAmountOf(Native950RunecraftingMasterwork.INERT_STAFF)<10)return "You need 10 inert eternal magic staves to make a masterwork staff grip.";
            return null;}
        int maximum(){return refusal()==null?player.getInventory().getAmountOf(Native950RunecraftingMasterwork.INERT_STAFF)/10:0;}
    }
    static void choose(Player p,WorldObject altar){
        Claim claim=new Claim(p,altar);if(!claim.current())return;
        p.getDialogueManager().startDialogue(new Dialogue(){
            @Override public void start(){sendOptionsDialogue("What would you like to do with the eternal magic staff (inert)?","Imbue it.","Craft it into an unwrapped masterwork staff grip.");}
            @Override public void run(int face,int button){if(face!=1188||button!=OPTION_1&&button!=OPTION_2)return;
                boolean current=claim.current();end();if(!current||!claim.current())return;
                if(button==OPTION_1){Native950Runecrafting.Altar definition=Native950Runecrafting.definition(altar);
                    if(definition!=null)Native950RunecraftingEternal.use(p,altar,definition,Native950RunecraftingMasterwork.INERT_STAFF);
                    else p.sendMessage("Eternal magic weapons are not imbued at this altar.");
                }else open(claim);
            }
            @Override public void finish() { }
        });
    }
    static boolean open(Claim claim){
        Player p=claim.player;String refusal=claim.refusal();if(refusal!=null){p.sendMessage(refusal);return false;}
        Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(7925);
        if(category==null||!category.containsDisplay(Native950RunecraftingMasterwork.UNWRAPPED_GRIP)
                ||Native950ProductionUiCatalog.skill(Native950RunecraftingMasterwork.UNWRAPPED_GRIP)!=Skills.RUNECRAFTING)throw new IllegalStateException("Changed masterwork staff Make-X");
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;
        menu.openChoices("Runecrafting",Collections.singletonList(Native950ProductionMenu.Choice.nativeProduct("Unwrapped masterwork staff grip",Native950RunecraftingMasterwork.UNWRAPPED_GRIP,
                claim::maximum,claim::refusal,n->{if(n>0&&n<=claim.maximum())Native950RunecraftingMasterwork.startGrips(p,claim.altar,n);}))); 
        if(!menu.isNativeOpen()){menu.close();return false;}return true;
    }
}

package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

/** Original848 warning layout shown by Wiki Disassemble / Augmented disassemble.png. */
final class Native950InventionDisassembleUi {
    private Native950InventionDisassembleUi() { }

    static boolean open(Player p,int slot,int id) {
        if(p==null||slot<0||slot>=28)return false;
        if(Native950InventionTutorial.active(p)){p.sendMessage("Only Doc's parts can be disassembled during the Invention tutorial.");return false;}
        Item item=p.getInventory().getItem(slot);
        if(!Native950InventionAugmented.augmented(item)||item.getId()!=id)return false;
        if(Native950Invention.disassembly(item.getInventionData().getOriginalItemId())==null){
            p.sendMessage("The item this was augmented from has no disassembly data.");return false;
        }
        Native950QuestPinFile.verify("/native950/invention-disassemble-ui-950.properties");
        int level=Native950ChargePack.itemLevel(p,item);
        long xp=(long)Native950InventionAugmented.extraXp(level,Native950InventionAugmented.tier(item));
        StringBuilder body=new StringBuilder("Are you sure you want to disassemble your levellable item?<br><br>It is currently level ")
                .append(level).append(".<br><br>You will gain an extra ")
                .append(String.format(java.util.Locale.UK,"%,d",xp)).append(" Invention XP.<br>You will receive ")
                .append(Native950InventionAugmented.multiplier(level)).append("x materials.<br>");
        if(level>=4)body.append("You will not receive any junk material.<br>");
        if(level>=7)body.append("You will receive an extra uncommon material.<br>");
        if(level>=8)body.append("You will recover any installed gizmos.<br>");
        else if(level>=2)body.append("You have a 50% chance to recover installed gizmos.<br>");
        else body.append("Any installed gizmos will be destroyed.<br>");
        body.append("<br><col=ff0000>If you disassemble this, it will be completely destroyed.</col>");
        return Native950InventionConfirmUi.openSingle(p,slot,"Disassemble",body.toString(),"DISASSEMBLE",
                ()->p.getInventory().getItem(slot)==item&&Native950ChargePack.itemLevel(p,item)==level
                        &&!Native950InventionDisassembly.restricted(p),
                claim->Native950InventionAugmented.disassemble(p,slot,id,claim));
    }
}

package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.Pots;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;

/**1430:13 follows scripts11338/13899; the authored rotating overlay reads24939 in10590. */
final class Native950HeartControls {
    static final int COMPONENT=13,REGENERATE_VARBIT=24939;
    private Native950HeartControls(){}
    static void verify(){Native950QuestPinFile.verify("/native950/heart-controls-950.properties");}
    static boolean cureFirst(Player p){
        return Native950ActionBar.classic(p)||Native950GameSettings.get(p,4107)==1
                &&!Native950ArchaeologyRelicEffects.on(p,Native950ArchaeologyRelicEffects.PERSISTENT_RAGE)
                &&!Native950PuzzleBox.preventsDrain(p);
    }
    static void bootstrap(Player p){
        verify();Native950PuzzleBox.refresh(p);
        p.getRealChannel().write(Native950Packets.interfaceEvents(1430,COMPONENT,-1,-1,6));
        publish(p,Native950CombatGameplaySettings.regenerating(p)?1:0);
    }
    static void regenerate(Player p,boolean active){
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||Cache.STORE==null||!Cache.isFlatReadOnly())return;
        int value=active?1:0;if(p.getVarsManager().getBitValue(REGENERATE_VARBIT)==value)return;
        verify();publish(p,value);
    }
    private static void publish(Player p,int value){p.getVarsManager().setVarBit(REGENERATE_VARBIT,value);p.getRealChannel().write(Native950Packets.varbitSmall(REGENERATE_VARBIT,value));}
    static boolean handle(Player p,InterfaceAction a){
        if(a.interfaceId()!=1430||a.componentId()!=COMPONENT)return false;
        if(p==null||!p.isNative950()||!Native950Abilities.attached(p)||!Native950ActionBar.mounted(p)
                ||a.slot()!=-1||a.itemId()!=-1||a.option()<1||a.option()>2)return true;
        boolean cure=cureFirst(p);if(cure&&a.option()==2)return true;
        if(!cure&&a.option()==1){
            Native950UtilityAbilities.cast(p,Native950AbilityBook.byRow(4,1),1430,COMPONENT,-1,()->Native950ActionBar.mounted(p)&&!cureFirst(p));
            return true;
        }
        if(!p.getControlerManager().processButtonClick(1430,COMPONENT,-1,-1,a.option()==1?PacketRepository.ACTION_BUTTON1_PACKET:PacketRepository.ACTION_BUTTON2_PACKET))return true;
        if(!Native950Abilities.attached(p)||!Native950ActionBar.mounted(p)||cureFirst(p)!=cure)return true;
        if(!p.getPoison().isPoisoned()){p.sendMessage("You are not poisoned.");return true;}
        for(int slot=0;slot<28;slot++){
            Item item=p.getInventory().getItem(slot);Pots.Pot pot=item==null?null:Pots.getPot(item.getId());
            if(pot==null||!antipoison(pot.getEffect())||!Native950Potions.supports(item.getId()))continue;
            Native950Potions.Result result=Native950Potions.drink(p,Native950Skilling.containers(p),slot,item.getId());
            if(!result.accepted)p.sendMessage(result.reason);else p.getInventory().refresh();return true;
        }
        p.sendMessage("You need an antipoison potion in your backpack.");return true;
    }
    private static boolean antipoison(Pots.Effects effect){return effect==Pots.Effects.ANTIPOISON||effect==Pots.Effects.SUPER_ANTIPOISON||effect==Pots.Effects.ANTIPOISON_PLUS||effect==Pots.Effects.ANTIPOISON_PLUS_PLUS;}
}

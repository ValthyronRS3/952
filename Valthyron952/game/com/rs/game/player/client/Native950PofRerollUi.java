package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofState.Animal;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The Wiki's genuine name/trait choice and repeat-confirmation dialogues. */
public final class Native950PofRerollUi extends Dialogue {
    private final int toolSlot, tool, animalSlot, pen, index;
    private final NPC npc;
    private final Native950PofState farm;
    private Animal penAnimal;
    private Item animalItem, token;
    private Native950ItemState animalState, tokenState;
    private int tokenCount, oldName;
    private int[] oldTraits;
    private WorldTile at;
    private Object controller;
    private io.netty.channel.Channel channel;
    private boolean confirmation;
    private int[] shownSlots;

    private Native950PofRerollUi(int toolSlot, int tool, int animalSlot, NPC npc,
            Native950PofState farm, int pen, int index) {
        this.toolSlot=toolSlot; this.tool=tool; this.animalSlot=animalSlot;
        this.npc=npc; this.farm=farm; this.pen=pen; this.index=index;
    }

    static void inventory(Player p, int toolSlot, int tool, int animalSlot) {
        p.getDialogueManager().startDialogue(new Native950PofRerollUi(toolSlot,tool,animalSlot,null,null,-1,-1));
    }

    static void pen(Player p, NPC npc, Native950PofState farm, int pen, int index, int toolSlot, int tool) {
        if(farm.pens[pen].animals.get(index).stage==Native950PofData.EGG) {
            p.sendMessage("Pick up the egg before using a re-roller on it."); return;
        }
        p.getDialogueManager().startDialogue(new Native950PofRerollUi(toolSlot,tool,-1,npc,farm,pen,index));
    }

    @Override public void start() {
        at=new WorldTile(player); controller=player.getControlerManager().getControler(); channel=player.getRealChannel();
        if(tool!=Native950Pof.NAME_REROLLER&&tool!=Native950Pof.TRAIT_REROLLER||!capture()) {stop();return;}
        initial();
    }

    private Animal animal() {
        if(animalSlot>=0) return Native950PofItems.animal(player.getInventory().getItem(animalSlot));
        if(npc==null||!Native950Pof.nativeSlotDefinition(npc)||npc.hasFinished()||!player.withinDistance(npc,12)||Native950PofState.of(player)!=farm
                ||!farm.built(pen)||index>=farm.pens[pen].animals.size()) return null;
        Animal a=farm.pens[pen].animals.get(index);
        return a.stage==Native950PofData.EGG?null:a;
    }

    private boolean capture() {
        token=player.getInventory().getItem(toolSlot);
        Animal a=animal();
        if(token==null||token.getId()!=tool||token.getAmount()<1||!Native950ItemState.capture(token).isEmpty()||a==null) return false;
        tokenCount=token.getAmount(); tokenState=Native950ItemState.capture(token);
        if(animalSlot>=0) {animalItem=player.getInventory().getItem(animalSlot);animalState=Native950ItemState.capture(animalItem);}
        else penAnimal=a;
        oldTraits=a.traits.clone(); oldName=a.name; return true;
    }

    private boolean live() {
        if(player.getDialogueManager().getDialogue()!=this||!Native950Production.Recipe.ready(player)
                ||!at.matches(player)||controller!=player.getControlerManager().getControler()||channel!=player.getRealChannel()) return false;
        Item t=player.getInventory().getItem(toolSlot); Animal a=animal();
        if(t!=token||t==null||t.getAmount()!=tokenCount||!tokenState.equals(Native950ItemState.capture(t))||a==null
                ||a.name!=oldName||!Arrays.equals(a.traits,oldTraits)) return false;
        return animalSlot>=0?player.getInventory().getItem(animalSlot)==animalItem
                &&animalState.equals(Native950ItemState.capture(animalItem)):a==penAnimal;
    }

    private void initial() {
        confirmation=false;
        if(tool==Native950Pof.NAME_REROLLER) {
            sendOptionsDialogue("Are you sure?","Yes, pick a different name.","No, leave their name as is."); return;
        }
        List<String> labels=new ArrayList<>(); List<Integer> slots=new ArrayList<>(); Animal a=animal();
        for(int i=0;i<3;i++) if(a.traits[i]!=0) {labels.add(Native950PofData.trait(a.traits[i]).name);slots.add(i);}
        if(labels.isEmpty()) {player.sendMessage("That animal has no traits to re-roll.");stop();return;}
        shownSlots=new int[slots.size()];for(int i=0;i<slots.size();i++)shownSlots[i]=slots.get(i);
        labels.add("Cancel re-roll."); sendOptionsDialogue("Which trait would you like to re-roll?",labels.toArray(new String[0]));
    }

    @Override public void run(int face,int component) {
        if(face!=1188||component<8||component>28||(component-8)%5!=0) return;
        if(!live()) {stop();return;}
        int choice=(component-8)/5;
        if(confirmation) {if(choice==0)stop();else if(choice==1)initial();return;}
        if(tool==Native950Pof.NAME_REROLLER) {if(choice==0)roll(-1);else if(choice==1)stop();return;}
        if(choice==shownSlots.length)stop();else if(choice<shownSlots.length)roll(shownSlots[choice]);
    }

    /** Keep the established species/slot and incompatible-pair rules, but allow the Wiki's duplicate traits. */
    static List<Integer> candidates(Animal a,int slot) {
        List<Integer> fit=new ArrayList<>();
        for(Native950PofData.Trait t:Native950PofData.TRAITS) {
            if(t.id==Native950PofData.RAVENSWORN||t.id==a.traits[slot]||!t.allows(a.speciesDef().id,slot))continue;
            boolean clash=false;
            for(int i=0;i<3;i++) if(i!=slot&&a.traits[i]!=0&&a.traits[i]!=t.id&&Native950PofData.conflicts(a.traits[i],t.id))clash=true;
            if(!clash)fit.add(t.id);
        }
        return fit;
    }

    private void roll(int slot) {
        if(!live()) {stop();return;}
        Animal before=animal(), next=before.copy();
        if(slot<0) {int n=Native950Pof.random.nextInt(Native950PofData.NAMES-1);next.name=n>=before.name?n+1:n;}
        else {List<Integer> fit=candidates(before,slot);if(fit.isEmpty()){stop();return;}next.traits[slot]=fit.get(Native950Pof.random.nextInt(fit.size()));}
        Native950Containers containers=Native950Skilling.containers(player);
        if(containers==null||!containers.ownsInventory(player)){stop();return;}
        Native950Containers.EquipmentChange tx=containers.prepareItemExchange(new int[]{toolSlot},new int[]{tool},new int[]{1},new Item[0]);
        if(tx==null){stop();return;}
        Native950FeatureState features=Native950FeatureState.stored(player);byte[] farmBefore=null;
        if(animalSlot>=0) Native950PofItems.update(tx.nextInventory[animalSlot],next);
        else {
            try {
                byte[] saved=features.get(70);if(saved!=null)Native950PofState.decode(saved);
                farmBefore=farm.encode();Native950PofState planned=Native950PofState.decode(farmBefore);
                Animal target=planned.pens[pen].animals.get(index);target.name=next.name;System.arraycopy(next.traits,0,target.traits,0,3);
                features.with(70,planned.encode());
            } catch(Exception invalid) {stop();return;}
        }
        if(!player.getControlerManager().canDeleteInventoryItem(tool,1)||!live()
                ||animalSlot<0&&(features!=Native950FeatureState.stored(player)||!Arrays.equals(farmBefore,farm.encode()))) {stop();return;}
        if(tx.commit().moved==0){stop();return;}
        if(animalSlot>=0)player.getInventory().refresh(animalSlot);
        else {penAnimal.name=next.name;System.arraycopy(next.traits,0,penAnimal.traits,0,3);Native950Pof.commit(player,farm);}
        player.getInventory().refresh(toolSlot);
        String name=slot<0?Native950PofObjVars.name(next):Native950PofData.trait(next.traits[slot]).name;
        if(slot<0) {
            player.sendMessage("The animal is now called '"+name+"'!");
            String body="The animal is now called<br>'"+name+"'!";
            if(animalSlot>=0)Native950GatheringPopups.backpack(player,animalSlot,body,false);else Native950GatheringPopups.centre(player,body);
        }
        if(!capture()){stop();return;}
        confirmation=true;
        sendOptionsDialogue("Are you happy with "+name+(name.endsWith("?")?"":"?"),"Yes","No (re-roll)");
    }

    private void stop() { if(player.getDialogueManager().getDialogue()==this)end(); }
    @Override public void finish() { }
}

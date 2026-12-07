package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

/** Soul-forge creation and attunement at the actual City of Um dark portal. */
final class Native950NexusCrafting {
    private Native950NexusCrafting() { }
    static Native950Production.Recipe recipe() {
        return new Native950Production.Recipe("Craft deathwarden nexus",Skills.CRAFTING,55,115,-1,4,
                new Item[]{new Item(55610),new Item(2355),new Item(1607)},new Item[]{new Item(56141)});
    }
    static Native950ProductionMenu.Choice choice(Player p,WorldObject forge) {
        Native950Production.Recipe recipe=recipe();WorldObject station=new WorldObject(forge);
        return new Native950ProductionMenu.Choice(recipe,n->{
            if(!Native950NecromancyKili.questDone.test(p,Native950NecromancyKili.KILI_ROW)) {
                p.sendMessage("Complete Kili Row before crafting a deathwarden nexus.");return;
            }
            Native950Nexus.verify();Native950Necromancy.start(p,station,recipe,n);
        });
    }
    static boolean handles(int id,String option) {
        return id==56141&&"Attune".equalsIgnoreCase(option)||id==59358&&"Activate".equalsIgnoreCase(option);
    }
    static boolean atPortal(Player p) {
        WorldObject portal=World.getObjectWithId(Native950RunecraftingNecrotic.ENTRY,Native950RunecraftingNecrotic.ENTRY_PORTAL);
        return portal!=null&&Native950Necromancy.inReach(p,portal);
    }
    static void action(Player p,int slot,int id) {
        if(!Native950RunePouches.live(p)||slot<0||slot>=28)return;
        Item source=p.getInventory().getItem(slot);
        if(!Native950Nexus.ordinary(source)||source.getId()!=id||source.getAmount()!=1)return;
        if(!atPortal(p)){p.sendMessage("Your nexus draws you toward the Dark Portal above the City of Um.");return;}
        if(id==56141)attune(p,slot,source);
        else if(id==59358)p.getDialogueManager().startDialogue(new Confirmation(slot,source,new WorldTile(p)));
    }
    static boolean attune(Player p,int slot,Item expected) {
        if(!Native950RunePouches.live(p)||!atPortal(p)||slot<0||slot>=28||p.getInventory().getItem(slot)!=expected
                ||!Native950Nexus.ordinary(expected)||expected.getAmount()!=1)return false;
        int input=expected.getId(),output=input==56141?56142:input==59358?59360:-1;if(output<0)return false;
        Native950Nexus.verify();Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange plan=c.prepareItemExchange(new int[]{slot},new int[]{input},new int[]{1},new Item[]{new Item(output)});
        Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();WorldTile origin=new WorldTile(p);
        if(!p.getControlerManager().canDeleteInventoryItem(input,1)||!p.getControlerManager().canAddInventoryItem(output,1))return false;
        if(!Native950RunePouches.live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!origin.matches(p)
                ||p.getNextWorldTile()!=null||!atPortal(p)||Native950Skilling.containers(p)!=c||plan.commit().moved==0)return false;
        p.getInventory().refresh();Native950Nexus.tick(p);
        p.sendMessage("Your nexus attunes itself to the necromantic energy of the Dark Portal, connecting it to its own pocket of extra dimensional space.");return true;
    }
    private static final class Confirmation extends Dialogue {
        private final int slot;private final Item source;private final WorldTile origin;
        Confirmation(int slot,Item source,WorldTile origin){this.slot=slot;this.source=source;this.origin=origin;}
        public void start(){sendOptionsDialogue("Attuning this nexus will make it untradeable.","Attune the nexus.","Cancel.");}
        public void run(int interfaceId,int componentId){boolean yes=componentId==OPTION_1;end();if(yes&&origin.matches(player))attune(player,slot,source);}
        public void finish(){ }
    }
}


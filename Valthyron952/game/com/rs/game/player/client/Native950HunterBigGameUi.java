package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/** Original BGH Make-X products: wooden spear15266 and the three scorpion ammunition cards15268. */
public final class Native950HunterBigGameUi {
    private static Object verified;
    private Native950HunterBigGameUi(){}
    static boolean live(Player p,Native950HunterBigGame.Encounter e){return Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.hasWalkSteps()
        &&e!=null&&e.player==p&&Native950HunterBigGame.encounter(p)==e&&e.active&&!e.dead&&p.getPlane()==0&&p.withinDistance(Native950HunterBigGame.plateCentre(e.dino),Native950HunterBigGame.ARENA_RADIUS);}
    static final class Anchor {
        final Player player;final Native950HunterBigGame.Encounter encounter;final long generation;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;
        Anchor(Player p,Native950HunterBigGame.Encounter e){player=p;encounter=e;generation=e.generation;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
        boolean current(){return live(player,encounter)&&generation==encounter.generation&&origin.matches(player)&&controller==player.getControlerManager().getControler()&&channel==player.getRealChannel();}
    }
    static boolean log(Player p,int slot,Item item){return slot>=0&&slot<28&&p.getInventory().getItem(slot)==item&&item!=null&&item.getId()==47942&&item.getAmount()==1&&Native950QuestExchange.ordinary(item);}
    public static boolean fletch(Player p,int slot,int id,String option){if(!Native950HunterBigGame.handlesItem(id,option))return false;Native950HunterBigGame.Encounter e=Native950HunterBigGame.encounter(p);
        if(!live(p,e)){p.sendMessage("You can only fletch these during an active hunt.");return false;}if(slot<0||slot>=28)return false;Item selected=p.getInventory().getItem(slot);if(!log(p,slot,selected))return false;verify();Anchor a=new Anchor(p,e);
        if("Fletch-3".equalsIgnoreCase(option))return beginFletch(a,slot,selected,Math.min(3,p.getInventory().items.getNumberOf(47942)));
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;
        menu.openChoices("Wooden spears",Collections.singletonList(Native950ProductionMenu.Choice.nativeProduct("Wooden spear",47944,
            ()->a.current()&&log(p,slot,selected)?p.getInventory().items.getNumberOf(47942):0,
            ()->a.current()&&log(p,slot,selected)?null:"The selected jungle log or encounter has changed.",
            n->{if(a.current()&&log(p,slot,selected))beginFletch(a,slot,selected,n);})));
        return menu.isNativeOpen();
    }
    static boolean beginFletch(Anchor a,int slot,Item selected,int count){if(!a.current()||!log(a.player,slot,selected)||count<1||count>a.player.getInventory().items.getNumberOf(47942))return false;return Native950HunterBigGame.timed(a.player,new Fletch(a,slot,selected,count));}
    static final class Fletch extends Native950HunterBigGame.Timed {
        final Anchor anchor;int slot,remaining;Item item;
        Fletch(Anchor a,int slot,Item item,int count){super(a.encounter,4);anchor=a;this.slot=slot;this.item=item;remaining=count;}
        @Override boolean ready(Player p){return anchor.current()&&remaining>0&&log(p,slot,item);}
        @Override boolean done(Player p){if(!ready(p)||!Native950QuestExchange.exchangeSlot(p,slot,47942,new Item[]{new Item(47944)},()->anchor.generation,()->ready(p),()->p.getSkills().addXp(Skills.FLETCHING,10)))return false;
            if(--remaining<=0)return false;slot=Native950QuestExchange.findOrdinary(p,47942);item=slot<0?null:p.getInventory().getItem(slot);left=ticks;return ready(p);
        }
        @Override int repeat(Player p){return 0;}
    }
    static boolean trap(Anchor a,WorldObject object,int bit){return a.current()&&object!=null&&World.getObjectWithType(object,object.getType())==object&&Native950Mining.inReach(a.player,object)
        &&a.encounter.values.getOrDefault(bit,0)==Native950HunterBigGame.BUILT&&!a.encounter.armedWith.containsKey(bit);}
    static boolean ammunition(Player p,int colour){return colour>=0&&colour<3&&Native950QuestExchange.ordinaryHeld(p,47945+colour,1);}
    public static boolean arm(Player p,WorldObject object,Native950HunterBigGame.Encounter e,int bit,int requested){if(!live(p,e))return false;verify();Anchor a=new Anchor(p,e);if(!trap(a,object,bit))return false;
        int colours=0,only=-1;for(int i=0;i<3;i++)if(ammunition(p,i)){colours++;only=i;}
        if(requested>=0)return beginArm(a,object,bit,requested);
        if(colours==0){p.sendMessage("You need a poison-tipped spear to arm the scorpion.");return false;}if(colours==1)return beginArm(a,object,bit,only);
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;List<Native950ProductionMenu.Choice> choices=new ArrayList<>();int first=-1;
        for(int i=0;i<3;i++){final int colour=i;if(first<0&&ammunition(p,i))first=i;choices.add(Native950ProductionMenu.Choice.nativeProduct("Scorpion ("+Native950HunterBigGame.POISON_NAME[i]+")",47988+i,
            ()->trap(a,object,bit)&&ammunition(p,colour)?1:0,()->!trap(a,object,bit)?"The selected trap or encounter has changed.":ammunition(p,colour)?null:"You need the selected poison-tipped spear.",
            n->{if(n==1&&trap(a,object,bit))beginArm(a,object,bit,colour);}));
        }
        menu.openChoices("Arm scorpion",choices);if(first>=0)menu.preferNativeProduct(47988+first);return menu.isNativeOpen();
    }
    static boolean beginArm(Anchor a,WorldObject o,int bit,int colour){if(!trap(a,o,bit)||!ammunition(a.player,colour)||!Native950HunterBigGame.minimum(a.player))return false;return Native950HunterBigGame.timed(a.player,new Arm(a,o,bit,colour));}
    static final class Arm extends Native950HunterBigGame.Timed {
        final Anchor anchor;final WorldObject object;final int bit,colour;
        Arm(Anchor a,WorldObject o,int bit,int colour){super(a.encounter,Native950HunterMarkShop.ticks(a.player,10));anchor=a;object=o;this.bit=bit;this.colour=colour;}
        @Override boolean ready(Player p){return trap(anchor,object,bit)&&ammunition(p,colour)&&Native950HunterBigGame.levels(p,75,55);}
        @Override boolean done(Player p){if(!ready(p))return false;Native950QuestExchange.exchange(p,new Item[]{new Item(47945+colour)},new Item[0],()->anchor.generation,()->ready(p),()->{
            Native950HunterBigGame.publish(e,bit,Native950HunterBigGame.ARMED);e.armedWith.put(bit,colour);Native950HunterBoosts.award(p,250);p.sendMessage("You arm the scorpion.");});return false;
        }
    }
    public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/hunter-biggame-ui-950.properties");
        if(Native950ProductionUiCatalog.forProduct(47944).isEmpty())throw new IllegalStateException("Unmapped native wooden spear");
        for(int i=0;i<3;i++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(47988+i);if(!"Scorpion (armed)".equals(d.name)||d.getCSOpcode(2655,-1)!=47945+i||d.getCSOpcode(2665,0)!=1||Native950ProductionUiCatalog.forProduct(47988+i).isEmpty())throw new IllegalStateException("Unmapped original scorpion ammunition "+i);}
        verified=Cache.STORE;
    }
}

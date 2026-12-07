package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import static com.rs.game.player.client.Native950QTrollStronghold.*;

/** Installed-map gates, key exchanges and the stronghold's walking exit. */
final class Native950QTrollStrongholdRoute {
    static boolean at(WorldObject o,int id,int x,int y,int z){return o!=null&&o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==z;}
    static boolean west(WorldObject o){return at(o,34836,2912,3609,0)||at(o,34839,2912,3610,0);}
    static boolean north(WorldObject o){return at(o,34836,2927,3619,0)||at(o,34839,2928,3619,0);}
    static int key(WorldObject o){return at(o,3780,2848,10107,1)?PRISON_KEY:at(o,3767,2832,10078,0)?CELL_KEY_1:at(o,3765,2832,10082,0)?CELL_KEY_2:-1;}
    static WorldTile[] sides(WorldObject o){
        if(west(o))return new WorldTile[]{t(2912,3609,0),t(2913,3609,0)};
        if(north(o))return new WorldTile[]{t(2927,3618,0),t(2927,3619,0)};
        if(key(o)==PRISON_KEY)return new WorldTile[]{t(2847,10107,1),t(2848,10107,1)};
        if(at(o,3748,2846,3620,0))return new WorldTile[]{t(2848,3619,0),t(2848,3621,0)};
        if(at(o,35391,2900,3608,0))return new WorldTile[]{t(2899,3610,0),t(2901,3610,0)};
        return null;
    }
    static boolean handles(WorldObject o){if(o==null)return false;if(west(o)||north(o)||key(o)>0||sides(o)!=null)return true;
        if(at(o,34395,2910,3637,0)||at(o,34395,2920,3654,0)||at(o,34395,2847,3688,0)||at(o,3758,2906,10017,0)||at(o,3758,2906,10036,0)||at(o,3762,2829,3638,0)||at(o,3761,2823,10048,0))return true;
        return (o.getId()==3788||o.getId()==3789)&&o.getX()>=2840&&o.getX()<=2854&&o.getY()>=10049&&o.getY()<=10109;
    }
    static WorldTile approach(Player p,WorldObject o){WorldTile[] pair=sides(o);return pair==null?null:Native950QuestDoors.approach(p,pair[0],pair[1]);}
    static boolean ready(Native950QTrollStronghold q,Player p,WorldObject o){WorldTile[] pair=sides(o);return q.valid(p)&&Native950QuestReach.ready(p)&&Native950QuestReach.current(o)&&(pair==null?Native950QuestReach.beside(p,o):p.matches(pair[0])||p.matches(pair[1]));}
    static boolean boots(Player p){Item feet=p.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_FEET);return feet!=null&&(feet.getId()==BOOTS||feet.getId()==ROCK_BOOTS);}
    static void use(Native950QTrollStronghold q,Player p,WorldObject o){if(!handles(o)||!ready(q,p,o))return;
        if(key(o)>0){unlock(q,p,o,Native950QuestExchange.findOrdinary(p,key(o)));return;}
        WorldTile[] pair=sides(o);
        if(pair!=null){
            if(o.getId()==3748||o.getId()==35391){if(q.stage(p)==0){p.sendMessage("That looks dangerous. I'll need a good reason before I venture that way.");return;}if(!boots(p)){p.sendMessage("You'll need some climbing boots to go that way.");return;}if(p.getSkills().getLevel(Skills.AGILITY)<15){p.sendMessage("You need level 15 Agility to climb these rocks.");return;}}
            if(west(o)&&q.stage(p)==0){p.sendMessage("I should speak to Commander Denulth before entering the troll arena.");return;}
            if(north(o)&&!q.flag(p,DAD_DEFEATED)){p.sendMessage("No human pass through arena without defeating Dad!");Native950QTrollStrongholdEncounter.startDad(q,p);return;}
            Native950QuestDoors.pass(p,o,pair[0],pair[1],pl->q.valid(pl),null);return;
        }
        if(at(o,3762,2829,3638,0)){if(!q.flag(p,SECRET_OPEN)){p.sendMessage("You have not discovered how to open this entrance from outside.");return;}move(p,t(2824,10051,0));return;}
        if(at(o,3761,2823,10048,0)){if(!q.flag(p,PRISON_OPEN)){p.sendMessage("You have not found the prison yet.");return;}Native950QuestExchange.exchange(p,new Item[0],new Item[0],()->q.word(p),()->ready(q,p,o)&&q.flag(p,PRISON_OPEN),()->{q.set(p,q.stage(p),q.flags(p)|SECRET_OPEN);move(p,t(2831,3637,0));});return;}
        if(!q.flag(p,DAD_DEFEATED)){p.sendMessage("You must defeat the troll champion before entering the stronghold.");return;}
        if(at(o,34395,2910,3637,0)){move(p,t(2907,10020,0));return;}
        if(at(o,34395,2920,3654,0)){move(p,t(2907,10035,0));return;}
        if(at(o,3758,2906,10017,0)){move(p,t(2912,3636,0));return;}
        if(at(o,3758,2906,10036,0)){move(p,t(2919,3656,0));return;}
        if(at(o,34395,2847,3688,0)){move(p,t(2837,10090,2));return;}
        if(o.getId()==3788||o.getId()==3789){String refusal=Native950ObjectNavigation.use(p,o,1);if(refusal!=null)p.sendMessage(refusal);}
    }
    static void unlock(Native950QTrollStronghold q,Player p,WorldObject o,int slot){if(!ready(q,p,o)||q.stage(p)<STARTED||!q.flag(p,DAD_DEFEATED))return;int key=key(o);if(key<0)return;
        if(key==PRISON_KEY&&q.flag(p,PRISON_OPEN)){WorldTile[] pair=sides(o);Native950QuestDoors.pass(p,o,pair[0],pair[1],pl->q.flag(pl,PRISON_OPEN),null);return;}
        if(key!=PRISON_KEY&&!q.flag(p,PRISON_OPEN))return;
        if(key==CELL_KEY_1&&q.freed(p,GODRIC)||key==CELL_KEY_2&&q.freed(p,EADGAR)){p.sendMessage("The prisoner is already free.");return;}
        if(!q.active(p))return;
        if(slot<0){p.sendMessage(key==PRISON_KEY?"You need a key.":"You need a key to unlock this door.");return;}
        Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=key)return;
        final int who=key==CELL_KEY_1?GODRIC:EADGAR;final com.rs.game.npc.NPC prisoner=key==PRISON_KEY?null:Native950QTrollStrongholdEncounter.prisoner(p,who);if(key!=PRISON_KEY&&prisoner==null){p.sendMessage("The prisoner cannot leave just now. Try again in a moment.");return;}
        int stage=q.stage(p),flags=q.flags(p);int nextStage=key==CELL_KEY_1?GODRIC_FREE:stage,nextFlags=key==PRISON_KEY?flags|PRISON_OPEN:key==CELL_KEY_2?flags|EADGAR_FREE:flags;
        if(!q.legalRow(nextStage,nextFlags))return;
        Native950QuestExchange.exchangeSlot(p,slot,key,new Item[0],()->q.word(p),()->ready(q,p,o)&&q.active(p)&&q.stage(p)==stage&&q.flags(p)==flags&&(key==PRISON_KEY||Native950QTrollStrongholdEncounter.prisoner(p,who)==prisoner),()->{
            q.set(p,nextStage,nextFlags);p.sendMessage(key==PRISON_KEY?"You unlock the prison door.":"You unlock the cell door.");
            if(key==PRISON_KEY){WorldTile[] pair=sides(o);Native950QuestDoors.pass(p,o,pair[0],pair[1],pl->q.flag(pl,PRISON_OPEN),null);}else Native950QTrollStrongholdEncounter.released(p,key==CELL_KEY_1?GODRIC:EADGAR);
        });
    }
    static void move(Player p,WorldTile tile){World.getRegion(tile.getRegionId(),true);if(World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1))p.useStairs(-1,tile,0,1);else p.sendMessage("That passage cannot be used just now.");}
    static void moved(Native950QTrollStronghold q,Player p){if(q.valid(p)&&q.flag(p,DAD_DEFEATED)&&p.getNextWorldTile()==null&&p.getPlane()==2&&p.getX()==2838&&p.getY()==10090)move(p,t(2846,3690,0));}
}

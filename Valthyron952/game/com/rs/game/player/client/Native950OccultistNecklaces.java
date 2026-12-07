package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** NECROFEATURES: the two Necromancy necklace upgrades added by Dungeoneering Remastered (11 May 2026).
 * https://runescape.wiki/w/Occultist%27s_hex_necklace : Saradomin's hum + chaotic remnant, no skill, 1 tick.
 * https://runescape.wiki/w/Occultist%27s_blood_necklace : hex necklace + blood necklace shard, 80 Crafting, 200 XP.
 * The blood recipe matches the cache production params of 61114 (2645=80, 2655=61424, 2656=32692, 2697=2000). */
final class Native950OccultistNecklaces {
    static final int HUM=61117,REMNANT=31449,HEX=61424,SHARD=32692,BLOOD=61114;
    static final int BLOOD_LEVEL=80;static final double BLOOD_XP=200;
    private Native950OccultistNecklaces(){}

    static boolean pair(int a,int b){return a==HUM&&b==REMNANT||a==REMNANT&&b==HUM||a==HEX&&b==SHARD||a==SHARD&&b==HEX;}
    static boolean combine(Player p,int a,int b){
        if(a==HUM||b==HUM){
            if(!Native950Skilling.exchange(p,new Item[]{new Item(HUM,1),new Item(REMNANT,1)},new Item[]{new Item(HEX,1)}))return false;
            p.sendMessage("You combine the chaotic remnant with Saradomin's hum to create an occultist's hex necklace.");return true;
        }
        if(p.getSkills().getLevel(Skills.CRAFTING)<BLOOD_LEVEL){p.sendMessage("You need a Crafting level of "+BLOOD_LEVEL+" to make an occultist's blood necklace.");return false;}
        if(!Native950Skilling.exchange(p,new Item[]{new Item(HEX,1),new Item(SHARD,1)},new Item[]{new Item(BLOOD,1)}))return false;
        p.getSkills().addXp(Skills.CRAFTING,BLOOD_XP);
        p.sendMessage("You attach the blood necklace shard to create an occultist's blood necklace.");return true;
    }
}

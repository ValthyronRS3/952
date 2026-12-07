package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

/** One accepted combat activation owns one selected-spell rune bill. Current Magic37192856:
 * runes are required on every cast and consumed15% of the time, independently of spell procs. */
final class Native950CombatRuneCost {
    static final double CONSUMPTION_CHANCE=.15;
    private static final Item[] NOTHING=new Item[0];
    private Native950CombatRuneCost(){}
    static final class Bill {
        final Native950Magic.Spell spell;
        private final Item[] runes;
        private final Object owner;
        private final Player player;
        private final Native950Containers containers;
        private final double staffSavingChance;
        private final boolean graspingSaving;
        private boolean attempted;
        Bill(Player p,Native950Magic.Spell spell,Item[] runes){player=p;this.spell=spell;this.runes=runes;owner=p.getRealChannel();containers=Native950Skilling.containers(p);staffSavingChance=Native950StaffRuneSaving.chance(p);graspingSaving=Native950RunePouches.graspingEquipped(p);}
        boolean pay(Player p,Native950MeleeCombat.Rolls rolls){
            if(attempted)return false;attempted=true;
            if(p!=player||rolls==null||p.getRealChannel()!=owner||containers==null||Native950Skilling.containers(p)!=containers
                    ||(runes.length>0&&!Native950Skilling.canExchange(p,runes,NOTHING)))return false;
            // The no-debit roll never grants permission to cast without the required resources.
            if(rolls.unit()>=CONSUMPTION_CHANCE||runes.length==0)return true;
            // Only an eligible weapon and an otherwise payable cast need the independent saver
            // sample. Other weapons retain the established combat random-draw ordering.
            if(staffSavingChance>0&&rolls.unit()<staffSavingChance){
                p.sendMessage("Your spell draws its power completely from your weapon.");return true;
            }
            if(graspingSaving&&Native950RunePouches.graspingEquipped(p)&&rolls.unit()<.25)return true;
            return Native950Skilling.exchange(p,runes,NOTHING);
        }
    }
    static Bill capture(Player p,Native950Magic.Spell spell){
        if(p==null||spell==null||Native950Magic.costRefusal(p,spell)!=null)return null;
        Item[] runes=Native950Magic.cost(p,spell);
        // A fully supplied elemental spell has no inventory transaction. The container API
        // deliberately rejects no-op exchanges; that must not reject a legitimate free cast.
        return runes==null||(runes.length>0&&!Native950Skilling.canExchange(p,runes,NOTHING))?null:new Bill(p,spell,runes);
    }
    static boolean pay(Player p,Native950Magic.Spell spell,Native950MeleeCombat.Rolls rolls){
        Bill bill=capture(p,spell);return bill!=null&&bill.pay(p,rolls);
    }
    /** Surge is Agility movement; Golden Touch and Sanguine Offering are weapon-free utility.
     * Ground selection is only a targeting request and is charged on its admitted tile cast. */
    static boolean selfUsesRunes(Native950AbilityBook.Ability a){
        return a!=null&&a.book==Native950AbilityBook.MAGIC&&a.targetless&&Native950AbilityExpansion.weaponRequired(a);
    }
}

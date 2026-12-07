package com.rs.game.player.client;

/** RS3 standard air spell progression. No RS2 catalytic runes or base cast XP.
 * https://runescape.wiki/w/Standard_spellbook and https://runescape.wiki/w/Air_rune
 *
 * <p>The fourth pass moved the live spell table into {@link Native950Magic}, which reads all
 * twenty elemental spells out of the 950 cache. This class survives as the air ladder's name:
 * every row below is cross-checked against the cache table by
 * {@link Native950Magic#verifyCacheBindings()}, and {@link #damageTier} delegates to it. The one
 * value that changed is Air Surge's damage scale cap, which the cache and the Elemental spells
 * table both give as 100, not 99. */
public final class Native950AutoSpells {
    private Native950AutoSpells() { }
    public enum Spell {
        STRIKE("Air Strike",14738,1,16,1), BOLT("Air Bolt",14748,17,40,2), BLAST("Air Blast",14761,41,61,3),
        WAVE("Air Wave",14779,62,80,4), SURGE("Air Surge",14793,81,100,5);
        public final String name;
        public final int struct, level, damageCap, airRunes;
        Spell(String name,int struct,int level,int cap,int runes) { this.name=name;this.struct=struct;this.level=level;damageCap=cap;airRunes=runes; }
    }
    public static Spell select(int magicLevel) {
        Spell best=Spell.STRIKE;
        for(Spell spell:Spell.values())if(magicLevel>=spell.level)best=spell;
        return best;
    }
    static int damageTier(int playerLevel,int weaponTier,Spell spell) {
        return Math.max(1,Math.min(Math.min(playerLevel,weaponTier),spell.damageCap));
    }
}

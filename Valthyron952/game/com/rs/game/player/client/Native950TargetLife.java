package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/** Captures the combat life to which an already scheduled target effect belongs. */
final class Native950TargetLife {
    private final Native950MeleeCombat combat;
    private final NPC target;
    private final Native950MeleeCombat.Fighter fighter;
    private final int life;

    Native950TargetLife(Player player,NPC target){this(player==null?null:player.getNative950Combat(),target);}
    Native950TargetLife(Native950MeleeCombat combat,NPC target){
        this.combat=combat;this.target=target;
        fighter=combat==null?null:combat.fighters.get(target);life=fighter==null?0:fighter.life;
    }
    boolean matches(Native950MeleeCombat current){return sameEpoch(current)&&combat.fighters.get(target)==fighter;}
    /** A dead NPC may already be retired from the registry when its death-spread is processed. */
    boolean sameEpoch(Native950MeleeCombat current){
        if(current!=combat||fighter==null||fighter.life!=life)return false;
        Native950MeleeCombat.Fighter registered=combat.fighters.get(target);
        return registered==null||registered==fighter;
    }
}

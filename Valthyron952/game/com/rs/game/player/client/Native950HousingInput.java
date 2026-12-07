package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950HousingActions;

/** Per-input-batch arbitration for the native viewport's placement and ordinary walk notifications.
 * Alt bypasses the placement script and sends only a walk. WALK's one modifier bit is not
 * Alt (native input mask bits2 versus1), so blocking every walk during a preview breaks retail
 * Alt-click movement. A placement cancels earlier queued steps and suppresses later companion
 * world walks in this batch. Explicit minimap movement retains its ordinary semantics. */
public final class Native950HousingInput {
    private final Player player;
    private boolean placement;
    public Native950HousingInput(Player player){this.player=player;}
    public boolean handle(Native950Actions.Action action){
        if(action instanceof Native950HousingActions.Placement){
            placement|=Native950HousingUi.activePlacement(player);
            Native950HousingUi.place(player,(Native950HousingActions.Placement)action);
            return true;
        }
        return placement&&action instanceof Native950Actions.WalkRequest
                &&!((Native950Actions.WalkRequest)action).isMinimap();
    }
}

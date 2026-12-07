package com.rs.game.player.client;
import com.rs.game.player.Player;
/** Kree'arra (guest in the GWD1 family): the room, entrances and fight loop are the family's; Kree-only presentation lives here. */
final class Native950BKreeArra extends Native950BGwdGeneral { Native950BKreeArra(){super(2);Native950NexPreview.install();}
 /** BOSSAUTH zaros: legacy Kreearra.sendMagicAttack plays spot 1196 on the magic tornado's target (projectile 1198); the ranged
  * tornado (projectile 1197) has none. Both spots are 910=950 identical (player-effect-identities-950.properties). */
 static void tornadoImpact(Native950BossFight f,Player victim,int style){if(style==2)f.graphic(victim,1196);}
 /** BOSSAUTH zaros: legacy KreeArra.sendDeath: the death sequence 17398 (profiles.tsv) with spot 3350 (910=950 identical). */
 static void died(Native950BossFight f){f.graphic(3350);}
}

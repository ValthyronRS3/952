package com.rs.game.player.client;
import com.rs.game.WorldObject;
/** Theme scripts share lifecycle without treating unrelated bosses as profile-only fights. */
abstract class Native950DgMechanics{
 void playerDied(){}int attackDelay(){return 0;}boolean died(){return true;}void start(){}void tick(){}boolean hold(){return false;}boolean busy(){return false;}abstract void attack();
 void incoming(Native950BossFight.Incoming h){}int lethal(Native950BossFight.Incoming h){return 0;}
 void moved(int x,int y,int z){}void leave(){}void cleanup(){}boolean accepts(WorldObject o){return false;}void use(WorldObject o){}
}

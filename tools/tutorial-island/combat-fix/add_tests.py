from pathlib import Path
import shutil,json,hashlib
root=Path(__file__).resolve().parents[3]
paths=['Valthyron952/game/com/rs/game/player/client/Native950MeleeCombat.java','Valthyron952/tests/modern947/Native950MeleeCombatTest.java']
out=Path(__file__).parent
for rel in paths:
 p=root/rel
 for dest in [root/'backups/skills-authenticity-20260929/support'/rel,out/'before'/rel]:
  if not dest.exists():dest.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,dest)
p=root/paths[1];raw=p.read_bytes();crlf=b'\r\n' in raw;s=raw.decode('iso-8859-1').replace('\r\n','\n')
needle='    @Test public void blockedRespawnStaysDeadUntilOriginalTileBecomesClear(){'
addition='''    @Test public void ordinaryDeathClearsOnlyItsAttackerReferenceAndKeepsCooldowns(){
        combat.attack(player,npc);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);
        npc.setHitpoints(0);combat.npcDied(combat.fighters.get(npc),player);
        assertNull(player.getAttackedBy());assertNull(combat.engagedTarget(player));
        assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
    }
    @Test public void ordinaryDeathNeverClearsAnotherCreaturesAttackerReference(){
        NPC newer=NPC.createNative950(12353,new WorldTile(3217,3259,0),1);newer.setIndex(2);
        combat.attack(player,npc);player.setAttackedBy(newer);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);
        npc.setHitpoints(0);combat.npcDied(combat.fighters.get(npc),player);
        assertSame(newer,player.getAttackedBy());assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
    }
    @Test public void secondaryDeathClearsItsVictimsAndContributorsWithoutRetiringPrimary(){
        NPC secondary=NPC.createNative950(12353,new WorldTile(3218,3259,0),1);secondary.setIndex(2);
        access.npcs.add(secondary);combat.register(secondary,profile(50,10,3));combat.attack(player,npc);
        Native950MeleeCombat.Fighter f=combat.fighters.get(secondary);f.target=player;f.retaliating=true;
        player.setAttackedBy(secondary);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);
        EmbeddedChannel otherChannel=new EmbeddedChannel();
        try{Player other=Player.createNative950("splash-contributor",new WorldTile(3219,3259,0),otherChannel);other.setActive(true);other.setIndex(2);
            access.players.add(other);combat.attach(other);other.setAttackedBy(secondary);other.setAttackedByDelay(345678L);other.setAttackingDelay(456789L);
            f.credit(other,Native950CombatStyles.MELEE,1);secondary.setHitpoints(0);combat.npcDied(f,null);
            assertNull(player.getAttackedBy());assertNull(other.getAttackedBy());assertSame(npc,combat.engagedTarget(player));
            assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
            assertEquals(345678L,other.getAttackedByDelay());assertEquals(456789L,other.getAttackingDelay());combat.detach(other);
        }finally{otherChannel.finishAndReleaseAll();}
    }
    @Test public void cancelBeforeFirstSwingReleasesOnlyTheCancelledAttackerReference(){
        access.reachable=false;combat.attack(player,npc);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);
        combat.cancelAttack(player);assertNull(player.getAttackedBy());assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
        NPC newer=NPC.createNative950(12353,new WorldTile(3217,3259,0),1);newer.setIndex(2);
        combat.attack(player,npc);player.setAttackedBy(newer);combat.cancelAttack(player);assertSame(newer,player.getAttackedBy());
    }
    @Test public void secondaryLeashRetirementReleasesOnlyItsOwnAttackerReference(){
        NPC secondary=NPC.createNative950(12353,new WorldTile(3218,3259,0),1);secondary.setIndex(2);
        access.npcs.add(secondary);combat.register(secondary,profile(50,10,3));combat.attack(player,npc);
        Native950MeleeCombat.Fighter f=combat.fighters.get(secondary);f.target=player;f.retaliating=true;secondary.setLocation(3238,3259,0);
        player.setAttackedBy(secondary);player.setAttackedByDelay(123456L);player.setAttackingDelay(234567L);combat.beforeMovement();
        assertNull(player.getAttackedBy());assertSame(npc,combat.engagedTarget(player));assertEquals(123456L,player.getAttackedByDelay());assertEquals(234567L,player.getAttackingDelay());
        f.returning=false;f.target=player;f.retaliating=true;player.setAttackedBy(npc);combat.beforeMovement();assertSame(npc,player.getAttackedBy());
    }
'''
assert needle in s and 'ordinaryDeathClearsOnlyItsAttackerReference' not in s;s=s.replace(needle,addition+needle)
s=s.replace('assertTrue(npc.isNative950DeathVisible());assertEquals(100,player.getHitpoints());','assertTrue(npc.isNative950DeathVisible());assertEquals(100,player.getHitpoints());\n        assertNull("real lethal swing retires the dead attacker reference",player.getAttackedBy());')
p.write_bytes(s.replace('\n','\r\n').encode('iso-8859-1') if crlf else s.encode('iso-8859-1'))
print('Tests staged in main; combat runtime unchanged for frozen baseline')

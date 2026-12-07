from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[3];out=Path(__file__).parent
rel='Valthyron952/game/com/rs/game/player/client/Native950MeleeCombat.java';p=root/rel;raw=p.read_bytes();crlf=b'\r\n' in raw;s=raw.decode('iso-8859-1').replace('\r\n','\n')
old='    private void releaseRetaliation(Fighter f,Player leaving){\n        Player next=null;'
new='''    /** Retiring one creature must not erase a newer attacker or the post-combat timestamps. */
    private static void clearAttackerReference(Player player,NPC retired){
        if(player!=null&&player.getAttackedBy()==retired)player.setAttackedBy(null);
    }
    private void clearDeadAttackerReferences(Fighter f){
        clearAttackerReference(f.target,f.npc);
        for(Player p:f.creditedDamage.keySet())clearAttackerReference(p,f.npc);
        for(Map.Entry<Player,Fighter> e:targets.entrySet())if(e.getValue()==f)clearAttackerReference(e.getKey(),f.npc);
        // A cancelled attack or secondary splash retaliation need not remain in targets or the damage ledger.
        for(Player p:access.players())clearAttackerReference(p,f.npc);
    }
    private void releaseRetaliation(Fighter f,Player leaving){
        clearAttackerReference(leaving,f.npc);
        Player next=null;'''
assert old in s;s=s.replace(old,new,1)
old='        if(player!=null && targets.get(player)==fighter){stop(player);return;}\n        fighter.target=null;'
new='        if(player!=null && targets.get(player)==fighter){stop(player);return;}\n        clearAttackerReference(player,fighter.npc);\n        fighter.target=null;'
assert old in s;s=s.replace(old,new,1)
old='                    rewards.kill(credit.getKey(),npc,fighter.profile.hp,credit.getValue()[style],style);\n        fighter.creditedDamage.clear();'
new='                    rewards.kill(credit.getKey(),npc,fighter.profile.hp,credit.getValue()[style],style);\n        clearDeadAttackerReferences(fighter);\n        fighter.creditedDamage.clear();'
assert old in s;s=s.replace(old,new,1)
p.write_bytes(s.replace('\n','\r\n').encode('iso-8859-1') if crlf else s.encode('iso-8859-1'))
paths=[rel,'Valthyron952/tests/modern947/Native950MeleeCombatTest.java']
manifest=[dict(path=r,before=hashlib.sha256((out/'before'/r).read_bytes()).hexdigest(),after=hashlib.sha256((root/r).read_bytes()).hexdigest()) for r in paths]
(out/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
print('Published narrow identity cleanup; timestamps and Lodestone source unchanged')

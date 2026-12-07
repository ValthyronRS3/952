# r3/session - what actually leaves the socket during a native 950 admission (baseline evidence)

Measured on the round-3 baseline `6761b31`, before any change, with
`tools/SessionAdmissionProbe950.java` (new this round) against the read-only 950 cache:

```
source <project>/temp/top50/tools.sh
t5_probe session .../tools/SessionAdmissionProbe950.java SessionAdmissionProbe950 <outDir>
```

## Method

The probe installs one outbound recorder at the HEAD end of an `EmbeddedChannel` pipeline and
then calls the real `Native950World.attach` twice against the same isolated save store: once for
a brand new profile and once for the profile the first run left behind.

Netty runs outbound handlers from tail to head and `attachOnWorld` installs
`Native950GameTransport` with `addLast`, so once the transport exists it always sits between the
writer and this recorder. That makes the discriminator exact and needs no clock:

- a message that reaches the recorder as a `Native950Packets.Packet` was written while **no
  transport was in the pipeline**. It would leave the socket unframed, unsized and un-ciphered;
  on a real `NioSocketChannel` the write fails outright with "unsupported message type".
- a message that reaches it as a `ByteBuf` was framed and ISAAC-ciphered by the transport.

Each unframed write is recorded with its packet type, its payload bytes and the engine stack that
produced it, so the callers are named rather than guessed at.

The framed stream is split at the end of the **admission burst** - everything the single
`attachOnWorld` event-loop task wrote, up to and including the `SERVER_TICK_END` it finishes with.
That prefix comes from one ordered task and is deterministic; whatever the world tick writes after
it depends on how many ticks elapsed while the probe waited, so it is reported but never compared.

## Result (baseline 6761b31)

| | fresh profile | restored profile |
|---|---|---|
| admission burst | 5212 bytes, 3 frames, sha256 `a46d9c82b825ad74e22faebd220ab378ea16504c1ed86f9b3e0a5f7b7b07b49a` | 5212 bytes, 3 frames, same sha256 |
| burst frames | `REBUILD_NORMAL, PLAYER_INFO, SERVER_TICK_END` | identical |
| **unframed writes** | **0** | **11** |
| facade drops during admission | 4 (`sendConfig` id 10348) | 4 (`sendConfig` id 10348) |

The four facade drops are identical in both phases and are the id resolver refusing varp 10348
(`950 id resolver[ALLOW_LIST]` in the smoke's own report), **not** a transport-window drop. No
facade write was lost to "transport not attached" in this configuration.

## The eleven writes a returning player loses

All eleven come from one stack, and it is **not** only `varbitSmall` - seven of them are
`VARP_LARGE`:

```
Native950World.attachOnWorld:1114
  new Native950Session(...)                        <- Native950Session.<init>:137
    Native950PlayerBinder.restore(player, saved)   <- :74
      Native950SkillProgress.restore(p)            <- :179
        Native950SkillProgress$V5.restore(p)       <- :357
          Native950QuestRegistry.publish(p)        <- :109
            <each registered quest>.publish(p)
```

| # | packet | payload | writer |
|---|---|---|---|
| 1 | VARBIT_SMALL | `803634` | `Native950DruidicRitual.publish:64` (quest varbit) |
| 2 | VARBIT_SMALL | `803c34` | `Native950DruidicRitual.publish:65` (fish-visible varbit) |
| 3 | VARP_LARGE | `f30800000000` | `Native950SheepShearer.publish:53` |
| 4 | VARP_LARGE | `290900000000` | `Native950WitchsPotion.publish:45` |
| 5 | VARP_LARGE | `940900000000` | `Native950RestlessGhost.publish:42` |
| 6 | VARP_LARGE | `950900000000` | `Native950RestlessGhost.publish:43` (varbit parent varp) |
| 7 | VARP_LARGE | `910500000000` | `Native950RestlessGhost.publish:44` (quest points, varp 1297) |
| 8 | VARBIT_SMALL | `809324` | `Native950GoblinDiplomacy.publish:75` |
| 9 | VARP_LARGE | `910500000000` | `Native950GoblinDiplomacy.publish:76` (quest points) |
| 10 | VARBIT_SMALL | `80b725` | `Native950VampyreSlayer.publish:77` |
| 11 | VARP_LARGE | `910500000000` | `Native950VampyreSlayer.publish:78` (quest points) |

Every one of these publishers writes with `p.getRealChannel().write(...)` - the raw channel, not
`Native950PacketDispatcher`. The facade's `isTransportAttached` guard therefore never sees them,
so they are not even counted as drops: they are invisible.

`VarsManager.setVar`/`setVarBit` only store the value server-side (`setVarBit` calls
`updateVarBit(id, value, false, false)`, i.e. `send=false`), and the installed native varp sink is
only used by the facade's explicit send methods. So the direct channel write in each `publish()` is
the **only** transmission of that value, and nothing republishes it later in the login sequence:
`Native950Session.ready()` pushes skills, vitals, run state, music, abilities and the chat gates,
but no quest state.

**What a returning player was losing:** the client-side quest state for every quest whose publisher
writes to the client - six of the seven `Native950QuestRegistry` registers; the seventh,
`Native950CooksAssistant`, publishes only into `VarsManager` and so was never on the wire at all -
Druidic Ritual (stage varbit 13366 and its collecting sub-state varbit), Sheep
Shearer, Witch's Potion, The Restless Ghost (stage varp plus the parent varp of varbits 10790/10791),
Goblin Diplomacy, Vampyre Slayer - and the quest-point total (varp 1297). The server keeps the real
stage, so the mismatch is one-sided: the journal and every quest-gated client script read
"not started" and zero quest points, while the server refuses to start a quest the player has
already finished. A brand new profile never hits it because the publishers run from the restore
path only.

## The second redness in `Native950NpcSmoke`

The round-2 handoff also recorded the smoke as red on "walk from normal spawn into banker
visibility" with `steps=0`. On this baseline that phase **passes**: the r2/npcworld commit that
replaced the 947 client opcodes and field layouts with the 950 ones
(`Native950NpcSmoke` lines 546-551) is in `6761b31`, and the run reaches and passes both
"PASS: encrypted Bank/Talk/Examine ..." and "PASS: native removal/re-add ...". The only remaining
failure is the reconnect phase, which dies on the unframed write above:

```
java.lang.AssertionError: Native output must be framed bytes, saw unframed VARBIT_SMALL
    at Native950NpcSmoke$Connection.pump(Native950NpcSmoke.java:607)
    at Native950NpcSmoke.main(Native950NpcSmoke.java:182)
```

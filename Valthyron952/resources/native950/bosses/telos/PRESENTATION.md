# Telos presentation (BOSSAV av-telos, 28 Sep 2026)

Roles: visuals.tsv (read by Native950BTelosVisuals; preview any role in a Telos instance with `;;nxt boss telosfx <role>`,
`;;nxt boss telosfx list`). Every wired id is a presentation.tsv row pinned to the 950 cache.

UI: the retail boss bar (interface 1181 in 1477:571, Telos boss structs 21174 in phases 1-4 and 31380 in phase 5) and the
Telos HUD 1770 in the HUD-overlay slot 1477:639 (varbit 32639 anima bar 0..100, 32640 phase index, 32626 enrage).
Buff bar: stream entries 33652/33653/33654 while the player stands in a stream, virus entries 33655/33656/33657,
Armour Break 33651 with its stack number on varbit 32623.
Audio: Telos's voice lines and attack sounds are sequence-frame / spotanim sounds (they play with the animations); no SOUND row.

## Limits (presentation only)
- Every role is INFERRED (Telos's allocation block, models, frame timing, the 910 port) except the Tendrils loc: the roles
  need the live checks listed in temp/big8p2/status/av-telos-report.md.
- UNBOUND: the platform collapse (locs 103572-103580, 8x8, animations 28979-28987): their placement is in neither the cache
  map nor the 910 source, so they are not placed.
- The uppercut "dash" and the stomp "jump onto the player" move Telos in RS3; NPC force movement is behind the
  NPC_FORCE_MOVEMENT_VERIFIED flag (pending ledger), so Telos animates in place.
- Damage ticks are unchanged (legacy estimates, LIMITATIONS.md); the sequence-frame sounds suggest the Hold Still smash at
  ~2.5 ticks and the stomp landing at ~7.7 ticks after its start (28935 frames 25/28/76), the uppercut blade at ~5 ticks
  (28938 frames 44/46) - a mechanics follow-up, not changed here.
- Colour-to-id order of the virus/bomb/golem-to-font effects follows the 910 port (unverified).
- Colourblind stream recolours, targeting highlights, camera shake: not bound.

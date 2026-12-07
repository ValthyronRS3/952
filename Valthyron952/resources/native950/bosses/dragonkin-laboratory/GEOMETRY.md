# Dragonkin Laboratory geometry checkpoint — 26 September 2026

This is verified scene research and draft data, not a registered playable dungeon.

The current Wiki map uses map10001 with offset +4864,+8960. Copy source chunks608,1120, dimensions40×40, all four source planes to the same destination planes. The entry is source5024,9261,0 (local160,301). A first32×40 trial starting at4896 was rejected after boundary review because it clipped the Black Stone Dragon western arena. The corrected40×40 native scene passes:25 regions,6400 mapped chunks. Ordinary8-chunk and extended32-chunk factories retain their limits; the new dungeon factory is bounded48.

Main boss south-west footprints are clear in copied collision: Astellarn25653 at4970,9135; Verak Lith25656 at5125,9026; Black stone dragon25662 at4910,9030. All are size5. Current Wiki marker centres are4972,9137;5127,9028;4912,9032.

Internal treasure chests are static multiloc111765 ->110953/110955 via varbit44067 at5024,9263(type10 rotation0),4986,9155(type10 rotation3),5033,9050(type11 rotation3),5080,9043(type10 rotation3),4951,9020(type10 rotation3). The Wiki map omits the second chest. External chest is3365,3889. Lift111940@5022,9254 type10 rotation0 provides Exit.

Closed/open cache gate pairs share a frame model, while the open form has clipType0:111789/111790(size1),111791/111790(size1),111792/111793(size3),111794/111795(size5),111796/111797(size7),111798/111799(size9),111800/111801(size11). Closed has the frame plus barrier model and clipType1. The25 Wiki barrier marker segments can be matched to these actual placements except the wall at5010,9037 (111802,11×1); that exact original needs a verified hide on Verak's death. Additional closed objects exist outside the25 markers and must be reviewed before opening. barriers-review.tsv is38 raw candidates including perimeter walls, NOT a ready gate linkage table.

Mini identity mapping verified against profiles/cache: Alanogard25697, Deathbreath25693, Dragon wolf alpha25689, Elegorn25695, Emberbound25696, Engorged25698, Firebelly25694, Giant slime25690, Sangri25699, Shul25691, Smoulders25692, Spyndra25688, Verak Little25700. Ten marker coordinates have clear full footprints. Sangri marker4986,9213 is blocked;4988,9213 is clear. Shul5061,9120 is blocked;5061,9118 is clear. Engorged marker5108,9226 has no5×5 clear footprint nearby (nearest discovered5095,9235); do not silently relocate or allow blocked home without further geometry review. Early probe ID guesses were corrected before using any placement data.

Population is NOT the Wiki marker census. Current strategy says section I10 slimes,13 red dragons,8 magma golems,5 books,8 celestials plus many spiders; section II14 black dragons,3 celestials,19 strykewyrms,6 spiders,8 golems; section III3 books,3 hydrix,4 onyx,11 dragonstone. Exact individual placements and gate-linked subsets still require authored bounded placements and verification. Legacy ED2 rooms are synthetic12-mob arenas with wrong boss coordinates/struct40394 and are unsuitable as a layout source.

Evidence: out/ed1-promoted/Native950ED2SceneProbe.log; Native950ED2ObjectProbe.log; Native950ED2BarrierProbe.log. Current Wiki map rev37058154, strategy37150811;33 monster/main pages in ed2-resume-current.json; fresh loot templates in ed2-loot-current.json. ED2 draft profiles verify40 current Wiki forms and64 raw cache pins.

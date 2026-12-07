from pathlib import Path
root=Path(__file__).resolve().parents[2]
report=root/'protocol-analysis/skills-authenticity-20260929.md'
report.open('a',encoding='utf-8').write('''

### Integration37b deployed — 2026-09-30 20:48 UTC

Root31 Daemonheim Runecrafting (23 native products, earned tasks583/589), production73 Smithing armour plates and74 Runecrafting armour stages, support64 Construction timing and65 plank money-pouch payments, gathering69 spirit-tree lesson/quest gates.

Full frozen build:3387 JUnit,0failures,0errors,2skips. Frozen37b native gates: RC413; earned DgTasks145; DgPass2611; RCAtomic38; native production UI; SmithingArmour83; RunecraftingArmour251; Forge928+21; Smithing928recipes; RepairTiming71; PlankPayment64; ConstructionFourthPass1527; Skills11P2123; PortableSawmillUi134; Portable lifecycle19; ConstructorTravel72; FarmingSpiritTrees99; FarmingWikiPass452; SpiritTreeRooterUi184. The prior gathering69 536 count was inaccurate; the actual frozen WikiPass output is452.

All11991 frozen classes/native resources exactly match the deployed jar. SHA256 `9712b1dee85bbc243121a96886398a7f4e901410d507881e85e571fc4b099df5`. Kotlin overrides rebuilt; strict cache preflight passed; server PID15400 started20:48:44UTC and bound127.0.0.2:43650. Integration37 remains withheld because its first/repeat wand/orb timings were corrected in37b. No claim of rendered client/audio parity. Native task save-codec test strengthening is queued with gathering70; runtime task fields use the existing saved feature213.

Budget continues under the user's4,000-credit floor; balance37,042.06385 at20:42UTC. No time cutoff applies.
''')

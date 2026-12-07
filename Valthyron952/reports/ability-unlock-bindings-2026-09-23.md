# Ability unlock and morph bindings â€” paired cache 950

Read-only CS2 derivation, 2026-09-23. This is separate from gameplay balance; no cache files were modified. The four scripts and every published varbit definition are SHA-256 pinned in `resources/native950/ability-unlock-bindings-950.properties`.

The native CS2 variable operand encodes the variable id shifted left eight bits. `8247` resolves a struct's variant, `8248` determines the learned upgrade from (skill,row), and `15411` returns unlock eligibility for an ability struct. Decoded switch destinations are relative to the instruction after the switch, not byte offsets.

| Persistent key | Native varbit | Cache evidence |
|---|---:|---|
| greater_flurry | 41436 | 8248 row4 â†’ instruction7, read at11; 8247 returns40936 |
| greater_barge | 41438 | 8248 row1 â†’18, read22; 8247 returns40935 |
| greater_fury | 41437 | 8248 row10 â†’29, read33; 8247 returns40941 |
| bladed_dive | 35826 | 15411 struct1488 â†’103 |
| chaos_roar | 51565 | 15411 struct46279 â†’100 |
| greater_ricochet | 48719 | 15411 struct45048 â†’69 |
| greater_chain | 48720 | 15411 struct45046 â†’72 |
| greater_concentrated_blast | 49799 | 15411 struct45450 â†’81 |
| greater_sonic_wave | 52857 | 15411 struct47221 â†’84 |
| magma_tempest | 50371 | 15411 structs45800/28927 â†’87 |
| corruption_blast / corruption_shot | 28743 / 28742 | 15411 structs31985/31986 â†’265/268 |
| shadow_tendrils / smoke_tendrils | 22464 shared | 15411 structs28177/28180 â†’259 |
| golden_touch | 34065 | 15411 struct37220 â†’220 |
| greater_deaths_swiftness / greater_sunshine | 51566 / 51567 | 15411 structs46276/46275 â†’33/51, plus existing quest eligibility |

Native950AbilityUnlockBindings publishes only saved progress. Death's Swiftness and Sunshine also query quest361. The helper does not claim completion of that quest merely to change a button colour. Struct44900 is now **Sanguine Charge**, not Greater Concentrated Blast; its native varbit49568 is pinned but not automatically granted. Struct parameter4030 is not a clientscripts id and was not used as one.

## Recast / command icon variables

Script8247 reads **varp12643==1** for Slaughter and **varp12646==1** for Massacre; otherwise44244 Dismember. These flags clear on expiry/reset and are mutually exclusive.

Conjure-active flags are **10994 Skeleton,11006 Zombie,11018 Ghost,11820 Guardian**. They must be literal boolean1, not a remaining duration, because8247 compares equality to1. Scythe cast2/cast3 flags are **11051/11054**. The corresponding command/talent unlocks are varbits53571..53587,55973/55974,54631 and54732, selected directly by15411. The Necromancy expansion supplies talent state and active conjure state through the same pinned write API.

Writes are deduplicated per player channel. The helper rejects every unlisted variable and out-of-range value, so it cannot be used to publish arbitrary quest progress.

CS2 **11077** stack selection returns **varp10986** for struct48333 Necrosis and **varp11035** for48334 Residual Soul. Both are pinned and bounded to12 and5 respectively.

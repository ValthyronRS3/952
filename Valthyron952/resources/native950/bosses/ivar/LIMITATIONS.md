# Ivar, King of Bones - approximations and limits (module 215)

Wiki: "Ivar, King of Bones" rev 37203052, "/Strategies" rev 37208650, "Ivarsson" pet page, "Bone pile (Hollow Hill)".

## APPROXIMATED
- APX-ivar-1: special max hit 2,500 LP (infobox `max_spec` blank; Strategies only say "powerful" unique attacks). Used for Bone Bludgeon / Skeletal Shrapnel / Conk Blast.
- APX-ivar-2: melee/Bludgeon use retail club swing 37742; magic body uses spit gesture 37740 because full magic swing 37734 blanks. If 37742 blanks on a client build, stand is restored after 3 ticks. Pet-band (m25 2750–2761) still shrinks; talk idle 37738 still flashes. Block stays −1. SOUND primaries `x[0]>>>8`: 31810/52275/59514/57036/19362. Death keeps 37743.
- APX-ivar-7: 3×3 special floor telegraph uses generic SPOT 8914; land impact uses Flesh-hatcher blast 8911. Ivar-specific telegraph / impact GFX are not role-proven.
- APX-ivar-8: Skeletal Shrapnel / Conk / magic-auto use Flesh-hatcher projectiles 8909/8910 (skel 5073). Havenhythe-adjacent 9059/9060 (models next to Ivar’s) made him vanish on launch. Magic/ranged body stays on stand (no spit clip) so a blanked club swing cannot stick. Retail Conk is blue sky blasts (not rocks); Shrapnel is a thrown bone.

- APX-ivar-3: Bone Bludgeon knockback distance 2 tiles (wiki: "knocked backwards" only).
- APX-ivar-4: protection-prayer disable duration 5 ticks (wiki: "briefly disabled").
- APX-ivar-5: Conk Blast stun duration 3 ticks (wiki: "briefly stunned").
- APX-ivar-6: public Hollow Hill arena rectangle 3620,1605-3670,1660 (wiki gives map pin / instance grave only).

## LIMIT
- Bone pile exit object 136534 is not placed on this map. Public entry stands inside the overworld enclosure (north of 136533); private entry copies that enclosure. The Visions of Havenhythe gate is applied only once that quest module is loaded. Public respawns use first-kill 10 s then Standard 90 s.
- Floor telegraph spotanims / magic-auto projectile / special impact graphics are not cache-role-proven; area hits and prayer-gated secondaries still apply server-side.
- F2P drop table, Giant Champion's scroll / Long bone / Curved bone ("Very Rare" without rates), and quest gate Visions of Havenhythe are not modelled.
- Talk-to form 32623 uses a short paraphrase of the wiki lore line (full transcript not wired).
- Achievements (Broken Bones, Deboned, Protect From Ivar, etc.) are not tracked.

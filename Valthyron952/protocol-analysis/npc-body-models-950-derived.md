# Native 950 NPC body model override

Client: OpenNXT/data/clients/950/win64/original/rs2client.exe, SHA256 fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36. Static disassembly, 26 September 2026.

NPC_INFO parser 0x1401205e0 tests bit10 at0x140121dfa. The body follows face coordinate and precedes spotanims at0x1401227b3. Flags reader0x140121e1d..e28 adds128 to a wire byte. Flag1 removes actor+0x10f8. Flag2 reads count as128-wireByte at0x140121ed4 and consumes count smart2or4null IDs at0x140122029..20a5. Leading byte<=127 selects big-endian u16 (32767=-1); otherwise big-endian u32 masked0x7fffffff. No extra910header short is present.

Construction0x14036d740 is saved to actor+0x10f8 at0x1401226a8..26c1. World renderer0x140319b71 reads that field and feeds0x1403b56d0 at0x140319cb3. The separate bit20 customization lives at actor+0x1100 and feeds head rendering0x1403b5590; it remains unsupported. Recolours, textures, transforms and remapping flag branches are deliberately not emitted.

Implementation exposes only model replacement(flag2) and reset(flag1). Independent byte fixtures cover the four Demon Flash Mob models, reset, null/short/int IDs, maximum count, defensive input capture, and composition order. Packet/bridge/movement suite:69passing tests,285changedJava sources compiled at checkpoint.

Demon Flash Mob adapter scopes overrides to explicitly registered NPC16731/16732, resends on addition, transform and modification, and preserves independent viewer updates. Prefix models are the910arrays83210+p,83215+p,83220+p,83225+p, p0..3. The paired950cache omits model index7: these asset contents and the final rendered appearance are NOT visually verified. Warning symbol16733 is a placeholder; no substitute model was identified and its spawn remains unavailable.

# Player Inspect, revision 950

Client: `OpenNXT/data/clients/950/win64/original/rs2client.exe`, SHA256 `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`.

Native server opcode37, reader0x1401071a0, has a fixed ten-byte payload: display-name Java hash intV1, player index unsigned little-endian short, component hash big-endian int. It queues widget update type4 with model type5, the player index and name hash. This differs from the obsolete910 opcode100 transforms. A golden-payload JUnit test locks the950 field order.

Current-cache interface1560 is mounted in enum7716 key1024 (struct29160), root1477 child701. Child17 hosts1558,1558 child2 hosts model1831,1560 child19 hosts1557, child18 hosts1559 and **child22** hosts1892. Legacy child21 is now Load Interface Layouts. Close is child26. Public tab buttons31/58/40/49/112 select equipment/skills/combat/info/achievements with script10775; private variants67/85/76/121 select5/6/7/8. Model component1831:10 uses opcode37.

Inspect containers742/743; name/message/clan varcstrings4669/4671/4672. Privacy varp4985, render animation5005. Scripts10781/10782/10783 provide current/base/XP mappings for all29 skills: original26 pairs26071..26122, Invention30202/30203 and6100, Archaeology46010/46011 and9415, Necromancy53121/53122 and11207. Scripts8461/8463/8465 use the inspect combat varps4964..4981 plus11208/11209, projected from the same native combat snapshot as the equipment screen. Script13595 reads achievement totals7152/7240 and score7153.

Read-only evidence decoder: `temp/examine_probe.py`, decoded components/scripts in `temp/examine-evidence/`. Automated acceptance verifies native mounts, target model emission, selected-target skill values, privacy clearing and close on target despawn. Actual client pixels still require an in-game check.

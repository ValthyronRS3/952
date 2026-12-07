Runtime and next-work sections are superseded by HANDOFF-TOP50-SHOPS-LIFE-2026-09-20.md. Historical evidence below is retained.

# TOP50 continuation - 20 September 2026

Work in <project>. ROADMAP-TOP50.txt remains the objective; entry49 is explicitly excluded. The full roadmap is NOT complete. ROADMAP-TOP50-IMPLEMENTATION.md records bounded implementations and remaining scope. 950OpenSource was not edited. This note supersedes runtime/next-work sections in HANDOFF-TOP50-RESUME-2026-09-20.md.

## Environment and authorization

All project IO/builds must use require_escalated: ordinary sandbox reads returned stale files. Preserve CRLF. Default cwd is AstraNXT, so always set an explicit950RevTest workdir. Build via Build-Valthyron952.ps1 with JDK8; runtime is JDK25. Actual paired cache is OpenRS2 2691,950.1,2026-09-07 16:45:24.

User authorized local authentication/account creation and restarts. UI tests use z/z; primary x/x untouched. Computer Use skill uses @oai/sky through deferred node_repl, one action then observation. type_text does not enter native chat; individual press_key works. Do not use cua_repl for native Windows apps.

## Final deployed release and runtime

- Engine jar: OpenNXT/runtime/lib/valthyron-952-1.0-UNTRACKED.jar
- SHA256: 0C4760D43FE91F09992B27833B6930B5A4FCDF2D177C82EBA321FAEF4CDAAE14
- Full shared suite:1,988tests,0failures/errors,2existing skips. Build log logs/build-valthyron952.log. Lobby rebuilt; cache preflight passed.
- ServerPID23916 listening127.0.0.2 ports80/8950/43650. Vulkan clientPID16468, visually confirmed at empty login form. These are observations, not permanent identifiers; inspect logs/server.pid.json and client.pid.json before later actions.
- z World1 session was closed cleanly; server recorded character removal. No test NPCs were spawned during this continuation. Primary x profile SHA256 remains C0EA28D066F5D0E9E0D6DB62657C0697BF7A6CC23F85ABD862259153E3BBA951.
- Backup originals/priorjar/lobbyclasses/allmodern950saves: implementation-backup/2026-09-20-chat-quest-rings-100109. Intermediate D036 shared jar kept as first-pass-runtime-D036.jar there. Never restore whole old profiles over current progress.
- Stop/start via Stop-950Test.ps1, Start-950Server.ps1 -Valthyron, Start-950Client.ps1. The stop script checks workspace, process creation timestamp, executable and classpath.

## Implemented in this continuation

### Public chat (#33)

Verified input87/-1 and output89/-1 using original native executable and paired Huffman table; tools/verify_950_public_chat.py reproduces evidence. Public frames flush immediately after recipient PlayerInfo. Exact appearance/actor identity is required; bounded64message queues,1200msTTL,600mssender cadence, same-plane24tile range, recipient filters/ignores and mute checks. No history replay on join or identity reuse. Client readers escape markup, so public and PM now validate and send rawCP1252 instead of double escaping it.

Native selector99/2 is decoded. Only0/0 broadcasts locally; unsupported channel text refuses with a message, while developer commands continue. Do not label selector2/1 generally as guest: current cache script1558 calls3GuestClanChat and102GroupIronman. The second selector byte is a variant of the selected channel. Channel0/Public is independently traced through current cache scripts257/8551/8550/8515/1558.

Live testing initially exposed "You can't do this while in the tutorial." Current chat scripts15892/9915 require varp1295>=1000 and varbit3617=0(parent1293bit8). Native950PublicChatUi.bootstrap now sets1295=1000 in server/client state, clears only3617 and preserves sibling bits. It runs after sendNative950LoginState; optional tutorial feature12 remains untouched. Existing frontend39917/49044/60098 was insufficient. Input25 is keyboard telemetry, not another chat format; varp10348 warnings are unrelated Agility masonry bits.

Final deployed live z/z World1 check PASS: LocalChat TurnON icon became gold, tutorial warning absent, typed hi rendered as z: hi, and literal <a> rendered in chat/overhead without double-escape debris. No live multi-client, cross-world or style/colour claim. Automated multi-session delivery is covered by acceptance. Channels/clans/quickchat and cross-world remain pending.

Main classes: Native950PublicChatPackets, PublicChatUi, PublicChatAcceptance, Social/SocialSession/SocialUi/SocialActions, Actions/Protocol. Shared hooks in Frames, EntityFrames, Session. Evidence/resources: native950/public-chat-950.properties (9pins), protocol-analysis/public-chat-950-evidence.json. Report: Valthyron952/reports/top50-public-chat-2026-09-20.md.

### Witch's Potion (#13)

Current questkey264/definition178, varp2473 stages0-3. Natural private rat-tail300 drop/pickup for started quest, onion3366Pick, Betty583 eye-of-newt221 purchase, exact selected cooked-meat2142 reburning at verified fire/range to2146. Honors Cook-o-matic permission. Exact ingredient debit advances personal cauldron base2024 to14339 Drink-from. Completion awards325MagicXP,0QP exactly once through existing saved quest state and native859scroll.21cachepins. Actual rat death/combat lifecycle used; no guessed rat/drinking animations. Betty is a limited ingredient dialogue, not a full shop. Achievements/cinematic remain. Report: top50-witchs-potion-2026-09-20.md.

Shared item-on-object controller callback now revalidates original selected item object/id/amount/typed state, target, live session, controller and origin before dispatch. Exact-slot reburn and replacement/reentry guards are tested.

### Fairy rings (#20)

Previously unreachable legacy helper replaced by native routing for42 verified nodes with139cachepins. Ordinary Use returns to Zanaris AIP; hubUse and Select-destination use a guarded three-letter dialogue. All64codes checked; nine unverified legacy placements refused (AJQ,BJP,BJQ,BJS,BLQ,CJS,DIS,DJS,DLS). Clear southern approach/arrival tiles, exact return objects, controller/ownership/reentry/lock/cleanup validation. Source: Native950FairyRings; tools/generate_950_fairy_rings.py and resources/evidence. Retail wheel/travel log, staff/quest gates and animations remain. Existing local ungated policy retained. Report: top50-fairy-rings-2026-09-20.md.

### Hairdresser (#35)

After accepted selection invalidate retained dynamic child varc1965 to-1, preserving pending model. The selected outline stays until a list rebuild then cannot highlight a different row. This fixes filtered Long beard becoming Medium outline after Clear.95styles/25colours covered. Prior signed-in styles/colour/search/apply/revert observations remain; this new outline fix is acceptance-tested, not visually verified in this continuation. Report: top50-hairdresser-2026-09-20.md.

## Verification logs

Final0C4760 shared actual-cache runs (Valthyron952 cwd):
- logs/top50-final-shared-Native950PublicChatAcceptance.log:5856checks,43encryptedinputs,1875frames.
- logs/top50-final-shared-Native950SocialAcceptance.log:4397checks,35inputs,1432frames.

Earlier D036 shared build runs; these feature sources remained unchanged in final chat correction. Prefix logs/top50-continuation-shared-:
- Native950HairdresserAcceptance:1258checks,309inputs,95save rounds.
- Native950WitchsPotionAcceptance:184checks,87inputs,2113frames,8save rounds.
- Native950FairyRingsAcceptance:581checks,540inputs,42nodes/139pins/all64codes.
- Native950DruidicRitualAcceptance:262checks,60inputs,1854frames,8save rounds.
- Native950CooksAssistantAcceptance:252assertions.
- ProductionUi610frames/102ticks; Bank104inputs/4904frames; Trade5231checks/83inputs/1616frames.

Read-only public executable/cache verifier and fairy-ring cache generator consistency checks pass. Per-feature reports include isolated red/green evidence. An exploratory Sheepidentity regression found NO bug and was reverted; do not claim an extra Sheepfix from this continuation.

## Next work

Continue remaining bounded roadmap entries from the ledger, rather than marking legacy class existence as completion. Public chat is now live-verified and needs no emergency follow-up. Useful next scope includes expanding verified NPC shops/quests or another pending system with current protocol/cache evidence. Witch/fairy-ring signed-in rendering and new Hairdresser outline are still useful targeted UI checks. Full achievements, playable minigames, POH/dynamic regions, GE and other explicit ledger gaps remain substantial projects. Entry49 stays excluded. Do not overclaim full retail fidelity from subset acceptance.

# Tutorial Island admission and combat audit

Scope: current RS3 Tutorial Island for accounts created through the authenticated OpenNXT handoff. Existing profiles remain untagged and are not enrolled based on levels or XP.

## Evidence and admission boundary

- [Current RS3 Wiki transcript](https://runescape.wiki/w/Transcript:Tutorial_Island), revision36711384, is archived in `protocol-analysis/skills-authenticity-validation-20260929/wiki/Transcript_Tutorial_Island.wiki`. It describes the modern53-step Activity Tracker. Historical interface371 has20segments and is not the modern tracker.
- [Current giant-rat page](https://runescape.wiki/w/Giant_rat_(Tutorial_Island)), revision37146604, fetched2026-09-30T23:36:56Z, is archived as `Giant_rat__Tutorial_Island_.wiki` beside its source metadata. Current25282 has250life points, zero maximum damage, level3 and a4tick melee cadence.
- `Native950World.attachOnWorld` performs the authoritative persistent-profile lookup. Only `saved == null` on the explicitly requested `attachTutorialAccounts` path creates tag221. An existing tagged profile resumes through either attach entry.
- `Valthyron952Handoff.authorize` installs a compare-and-set authenticated username; `complete` consumes it once with `getAndSet(null)`, validates game login and reserves the exact player slot. The new handoff call uses `attachTutorialAccounts`; ordinary isolated/probe attachment remains unchanged.
- The current upstream login processor does not provide a separate verified account-creation record. No such record or XP-based migration is invented here.
- Fresh native Player uses ordinary `Skills` defaults: level1 and zeroXP, except Constitution10/1155XP. The tutorial branch suppresses existing development starter inventory. First Session checkpoint persists enrollment before interactive control.
- Root owns durable tag221 version1/5bytes and flow gates. The optional old Lumbridge tutorial tag12 remains separate.

## Native UI findings and restoration

- Modern tracker header44109 points to enum15501 and step structs44110 onward. Step44110 is Reginald3898; instructions have both desktop and mobile text. Current client scripts read tutorial varbit49044. Root owns the modern tracker implementation.
- Existing `Native950QuestPresentation.hintArrow` uses verified950 packet98 for NPC/tile hints. That is not proof of the exact modern breadcrumb trail.
- Native appearance creator uses root1420. Admission removes only three exact ordinary-world completion assertions from the original bootstrap:39917=98,49044=100,60098=1. No inferred replacement values are sent by admission.
- The original1477 bootstrap and actual initial HUD UI packets are captured per active tutorial session. The temporary outbound capture is removed in `finally` before appearance opens; only IF/varp/varbit/varc/client-script/inventory/stat packets are retained. World frames, NPC frames, audio and chat messages are excluded.
- Appearance Done replays those exact native HUD mounts and initializers. This is necessary because some owners, notably PrayerBook1458, deliberately bootstrap only once. Re-running their methods would not restore discarded client mounts.
- Restore authority is exact Player, channel identity, owning thread, active channel, live Session and current1420 root. A token is removed conditionally on Session close; old callbacks cannot unbind a replacement token. Tagged relog also mirrors the verified1477 root into the server InterfaceManager.

## Actual rat combat

- Exact cache25282: nameGiant rat, size1, level3, model61009, BAS1900, Attack option2; no combat params. The old950 rat retains the exact same model/BAS.
- Animations5327/5328/5329 are the authored950 rat attack/block/death sequences, present and pinned in this950 cache; durations67/54/161 client cycles. Mainland rats86/87 have a different model/BAS and were not used as animation evidence.
- New narrowly matched profile25282 supplies WikiHP25engineunits, zero damage,4ticks, nonaggression, crush weakness. Blank armour/affinities use existing engine defaults. Six-tick death presentation and60tick respawn retain engine policy; exact retail respawn and rendered animation parity are not claimed.
- Generic combat identity checks remain intact. Only the pinned25282 profile is added, and actual combat admission invokes the tutorial phase/weapon predicate. The genuine credited death callback advances the lesson; no simulated kill is used.

## Validation

Private Java compilation passed against the current combined tutorial classes. `Native950TutorialAdmissionAcceptance` tests actual asynchronous World attachment and temporary durable profiles, including new enrollment, existing level-one profiles, tagged resume, encrypted native Appearance Done, emitted prayer/scene/backpack mounts and an actual encrypted Attack/credited rat death. Initial run exposed the missing server1477 root mirror on tutorial relog; that narrow correction is implemented. Final counts are recorded in the companion acceptance log once complete.

No visual/rendered parity is claimed from packet tests. No listening service or real account was used by these probes. Kotlin handoff compilation and final central release are coordinated by root.

Final observed result: Native950TutorialAdmissionAcceptance PASS141 checks /3 encrypted inputs, exit0. Log: tools/tutorial-island/admission-acceptance5.log. The real rat test uses a deliberately raised combat-stat fixture after separate normal-new-account assertions to keep the kill deterministic in duration; the same native attack, damage, death and credited progression callbacks execute. No server code raises tutorial combat stats.


Bank lifecycle correction: [Tutorial Island](https://runescape.wiki/w/Tutorial_Island), revision37130803 fetched2026-09-30T23:35:08Z, explicitly gives25 starting bank coins. World now calls the bounded Session bank initializer only for the authenticated saved-null new-tutorial flag, after canonical containers exist and before first checkpoint. Backpack and money pouch remain empty. Saved/tagged reconnects and all existing profiles bypass the initializer. Final extended acceptance PASS144 checks/3encrypted inputs, exit0, tools/tutorial-island/admission-bank25.log; includes initial bank25, durable initial save and no repeated grant after reconnect.

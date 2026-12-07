from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/dg-remaster-stage'
stage.mkdir(exist_ok=True)
def read(n):return (base/n).read_bytes().decode('latin1').replace('\r\n','\n')
def save(n,s):(stage/n).write_bytes(s.replace('\n','\r\n').encode('latin1'))
s=read('Native950DgPuzzle.java')
s=s.replace(' * 30-106 (30-100 for Prayer and Summoning), as the original engine did; a skill task pays (level x 5) + 10 experience for',
''' * 30-106 (30-100 for Prayer and Summoning), as the original engine did. The May 2026 remaster caps the listed skill
 * puzzles at the party's best base level and the skill's non-virtual cap, including bonus rooms. A skill task pays (level x 5) + 10 experience for''')
anchor='''            } else requirement[skill] = 30 + random().nextInt((skill == Skills.SUMMONING || skill == Skills.PRAYER ? 100 : 106) - 30 + 1);
'''
assert s.count(anchor)==1
s=s.replace(anchor,anchor+'''            if (remasteredRequirement()) {
                int best = 1;
                for (Player m : f.members) best = Math.max(best, m.getSkills().getLevelForXp(skill));
                requirement[skill] = Math.min(requirement[skill], Math.min(best, Skills.getLevelCap(skill)));
            }
''')
anchor='    boolean has(Player p, int skill)'
assert s.count(anchor)==1
s=s.replace(anchor,'''    /** Implemented members of the Wiki's explicit 23-puzzle May 11, 2026 list. */
    private boolean remasteredRequirement() {
        switch (type) {
            case Native950DgPuzzles.FLIP_TILES:
            case Native950DgPuzzles.POLTERGEIST:
            case Native950DgPuzzles.UNHAPPY_GHOST:
            case Native950DgPuzzles.FREMENNIK_CAMP:
            case Native950DgPuzzles.FLOWER_ROOTS:
            case Native950DgPuzzles.RETURN_THE_FLOW:
            case Native950DgPuzzles.COLOURED_RECESS:
            case Native950DgPuzzles.THREE_STATUES:
            case Native950DgPuzzles.FISHING_FERRET: return true;
            default: return false;
        }
    }
'''+anchor)
save('Native950DgPuzzle.java',s)
s=read('Native950DgPuzzleFollowTheLeader.java')
s=s.replace(' * and restarts the count.</p>', ' * on failure; a wrong emote preserves completed rounds (May 11, 2026 remaster).</p>')
s=s.replace('fail("The statues grow angry: that was the wrong emote!");','fail("The statues grow angry: that was the wrong emote!", false);')
s=s.replace('|| emote < 0) return;', '|| emote < 0 || emote >= EMOTES.length) return;')
s=s.replace('''    private void fail(String why) {
''','''    private void fail(String why) { fail(why, true); }
    private void fail(String why, boolean resetProgress) {
''')
s=s.replace('        round = 0; deadline = -1; answers.clear(); pads.clear();','        if (resetProgress) round = 0;\n        deadline = -1; answers.clear(); pads.clear();')
save('Native950DgPuzzleFollowTheLeader.java',s)
s=read('Native950DgPuzzleSolvers.java')
s=s.replace('"copying the wrong emote hurts everyone and restarts the count"','"copying the first emote incorrectly hurts everyone without gaining a round"')
anchor='''            check(z.round == r, "round " + (r + 1) + " of three");
            reply(a, z.shown[0]);'''
assert s.count(anchor)==1
s=s.replace(anchor,'''            check(z.round == r, "round " + (r + 1) + " of three");
            if (r == 1) {
                a.clearSaid(); reply(a, (z.shown[0] + 1) % 5);
                check(z.round == 1 && z.deadline < 0 && a.said("wrong emote"), "May remaster: a wrong second emote retains the completed first round");
                for (int i = 0; i < 8 && (z.deadline < 0 || !p.getDialogueManager().hasDialogue()); i++) safe(p, 1);
                check(z.round == 1 && z.deadline >= 0 && p.getDialogueManager().hasDialogue(), "the original five-option menu resumes the second round");
                z.answer(p, -1); z.answer(p, 5);
                check(z.answers.isEmpty(), "invalid emote indices cannot answer or crash the active round");
            }
            reply(a, z.shown[0]);''')
save('Native950DgPuzzleSolvers.java',s)
s=read('Native950DgPass2Acceptance.java')
anchor='            if (only.isEmpty() || only.contains("drops")) drops();'
assert s.count(anchor)==1
s=s.replace(anchor,'            if (only.contains("remaster")) Native950DgPuzzleRemasterAcceptance.requirements(w, a, b);\n'+anchor)
save('Native950DgPass2Acceptance.java',s)
print('Staged nine remastered skill requirement caps and retained Follow the Leader progress')

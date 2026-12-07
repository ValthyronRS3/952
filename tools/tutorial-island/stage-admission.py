from pathlib import Path
import json,hashlib
root=Path(__file__).resolve().parents[2]; project=root/'Valthyron952'; out=root/'tools/tutorial-island/admission-stage';out.mkdir(exist_ok=True)
changes=[]
def stage(rel,replacements,base=project):
 p=base/rel; raw=p.read_bytes(); s=raw.decode('latin1'); nl='\r\n' if '\r\n' in s else '\n';s=s.replace('\r\n','\n')
 for a,b in replacements:
  assert s.count(a)==1,(rel,a[:120],s.count(a));s=s.replace(a,b)
 target=out/('OpenNXT' if base!=project else 'Valthyron952')/rel;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(s.replace('\n',nl).encode('latin1'))
 changes.append(dict(source=str(p),staged=str(target),before=hashlib.sha256(raw).hexdigest(),after=hashlib.sha256(target.read_bytes()).hexdigest()))
rel='game/com/rs/game/player/client/Native950World.java'
stage(rel,[('''            Native950SaveStore saveStore) {
        Objects.requireNonNull(channel, "channel");''','''            Native950SaveStore saveStore) {
        return attachInternal(channel, username, incomingCipher, outgoingCipher, appearance, scene, interfaceBootstrap, content, saveStore, false);
    }

    /** Production-only onboarding admission; existing saved characters are never inferred from XP. */
    public CompletableFuture<Native950Session> attachTutorialAccounts(Channel channel, String username,
            IntSupplier incomingCipher, IntSupplier outgoingCipher, byte[] appearance,
            SceneConfig scene, List<Native950Packets.Packet> interfaceBootstrap, Native950Content content,
            Native950SaveStore saveStore) {
        Objects.requireNonNull(saveStore, "Tutorial account admission requires a durable profile store");
        return attachInternal(channel, username, incomingCipher, outgoingCipher, appearance, scene, interfaceBootstrap, content, saveStore, true);
    }

    private CompletableFuture<Native950Session> attachInternal(Channel channel, String username,
            IntSupplier incomingCipher, IntSupplier outgoingCipher, byte[] appearance,
            SceneConfig scene, List<Native950Packets.Packet> interfaceBootstrap, Native950Content content,
            Native950SaveStore saveStore, boolean tutorialAccounts) {
        Objects.requireNonNull(channel, "channel");'''),
('initialAppearance, scene, bootstrap, content, saveStore, selfReserved, result)))','initialAppearance, scene, bootstrap, content, saveStore, tutorialAccounts, selfReserved, result)))'),
('Native950SaveStore saveStore, boolean selfReserved, CompletableFuture<Native950Session> result) {','Native950SaveStore saveStore, boolean tutorialAccounts, boolean selfReserved, CompletableFuture<Native950Session> result) {'),
('''            final SceneConfig configured = saved == null ? scene : new SceneConfig(saved.x(), saved.y(), saved.plane(),
                    scene.playerIndex, scene.npcBits, scene.areaType, scene.hash1, scene.hash2);''','''            final boolean newTutorialAccount = tutorialAccounts && saved == null;
            final SceneConfig configured = saved == null ? (newTutorialAccount
                    ? new SceneConfig(Native950TutorialAdmission.START_X, Native950TutorialAdmission.START_Y, 0,
                            scene.playerIndex, scene.npcBits, scene.areaType, scene.hash1, scene.hash2) : scene)
                    : new SceneConfig(saved.x(), saved.y(), saved.plane(),
                            scene.playerIndex, scene.npcBits, scene.areaType, scene.hash1, scene.hash2);'''),
('''            installVarpSink(player);
            player.loadMapRegions();''','''            installVarpSink(player);
            if (newTutorialAccount) Native950TutorialIsland.initializeNewAccount(player);
            player.loadMapRegions();'''),
('if (saved != null && !World.isFloorFree(entryScene.plane, entryScene.x, entryScene.y))','if ((saved != null || newTutorialAccount) && !World.isFloorFree(entryScene.plane, entryScene.x, entryScene.y))'),
('''            attached = session;
            session.attachSocial(social);''','''            attached = session;
            // Resolve after restore: an explicitly tagged returning profile resumes even through
            // the ordinary admission API. Never change an untagged existing character.
            final List<Native950Packets.Packet> effectiveBootstrap = Native950TutorialAdmission.bootstrap(
                    bootstrap, Native950TutorialIsland.active(player));
            session.attachSocial(social);'''),
('for (Native950Packets.Packet packet : bootstrap) admissionBuffer.writeLoginFrame(packet);','for (Native950Packets.Packet packet : effectiveBootstrap) admissionBuffer.writeLoginFrame(packet);'),
('mirrorBootstrapInterfaces(session.player(),bootstrap);','mirrorBootstrapInterfaces(session.player(),effectiveBootstrap);')])
stage('game/com/rs/game/player/client/Native950Interactions.java', [('''        if (saved == null) containers.seedStarterItems();
        else containers.restore(saved);''','''        if (saved == null) {
            if (!Native950TutorialIsland.active(player)) containers.seedStarterItems();
        } else containers.restore(saved);''')])
stage('game/com/rs/game/player/client/Native950Session.java', [('''        Native950PersistentHudLayouts.restore(player);
        if (saveStore != null)''','''        Native950PersistentHudLayouts.restore(player);
        Native950TutorialIsland.afterLogin(player);
        if (saveStore != null)''')])
stage('src/main/kotlin/com/opennxt/net/login/Valthyron952Handoff.kt',[('''                        world.attach(
                            channel, username,''','''                        world.attachTutorialAccounts(
                            channel, username,''')],root/'OpenNXT')
(out/'manifest.json').write_text(json.dumps(changes,indent=2),encoding='utf8')
print('staged',len(changes),'existing files')

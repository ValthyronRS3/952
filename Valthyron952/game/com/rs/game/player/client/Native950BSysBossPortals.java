package com.rs.game.player.client;

/**
 * Minimal system module for table row {@code sys:boss-portals}. Portal destinations live on each
 * boss module's {@link Native950BossModule#portalDestination()}; War's Retreat reads them through
 * {@link Native950BossHooks#portalDestination(String)}.
 */
final class Native950BSysBossPortals implements Native950BossModule {
    static final String KEY = "sys:boss-portals";

    @Override
    public String key() { return KEY; }

    @Override
    public void verifyCacheBindings() {
        // Light check: the portal object ids War's Retreat uses still exist as named forms when the
        // cache is available. Skip when the flat store is not mounted (unit fixtures).
        if (com.rs.cache.Cache.STORE == null || !com.rs.cache.Cache.isFlatReadOnly()) return;
        com.rs.cache.loaders.ObjectDefinitions west =
                com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(Native950WarsPortals.WEST);
        com.rs.cache.loaders.ObjectDefinitions east =
                com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(Native950WarsPortals.EAST);
        if (west == null || east == null)
            throw new IllegalStateException("War's Retreat boss portal objects missing on this cache");
    }
}

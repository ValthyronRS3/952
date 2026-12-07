package com.rs.game;

import com.rs.cache.loaders.ObjectDefinitions;
import java.util.HashSet;
import java.util.Set;
import java.util.function.IntFunction;

/**
 * Resolves collision that is invariant across every state of a transforming object.
 * Region collision is shared between players. A player-specific varbit must never change it for
 * everyone else, so state-dependent transforms retain their existing base collision until a
 * per-player routing layer owns them. Invisible children contribute an empty collision signature.
 */
public final class Native950ObjectClipping {
    private Native950ObjectClipping() { }
    public static ObjectDefinitions resolve(ObjectDefinitions base) {
        return resolve(base, ObjectDefinitions::getObjectDefinitions);
    }
    static ObjectDefinitions resolve(ObjectDefinitions base, IntFunction<ObjectDefinitions> definitions) {
        if (base == null || base.transforms == null) return base;
        Collision result = new Collision();
        if (!collect(base, definitions, new HashSet<Integer>(), result, 0)) return base;
        return result.definition;
    }
    private static boolean collect(ObjectDefinitions value, IntFunction<ObjectDefinitions> definitions,
                                   Set<Integer> visiting, Collision result, int depth) {
        if (value == null) return result.add(null);
        if (!value.loaded || depth > 32) return false;
        if (value.transforms == null) return result.add(value.clipType == 0 ? null : value);
        if (value.transforms.length == 0 || !visiting.add(value.id)) return false;
        try {
            for (int id : value.transforms) {
                if (id < 0) {
                    if (!result.add(null)) return false;
                } else {
                    ObjectDefinitions child = definitions.apply(id);
                    if (child == null || !collect(child, definitions, visiting, result, depth + 1)) return false;
                }
            }
            return true;
        } finally { visiting.remove(value.id); }
    }
    private static final class Collision {
        boolean seen;
        ObjectDefinitions definition;
        boolean add(ObjectDefinitions other) {
            if (!seen) { seen = true; definition = other; return true; }
            if (definition == null || other == null) return definition == other;
            return definition.clipType == other.clipType && definition.sizeX == other.sizeX
                    && definition.sizeY == other.sizeY && definition.projectileClip == other.projectileClip
                    && definition.ignoreClipOnAlternativeRoute == other.ignoreClipOnAlternativeRoute;
        }
    }
}
package com.rs.game;
import com.rs.cache.loaders.ObjectDefinitions;
import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950ObjectClippingTest {
    private ObjectDefinitions definition(int id, int clip, int... transforms) throws Exception {
        Constructor<ObjectDefinitions> ctor = ObjectDefinitions.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        ObjectDefinitions d = ctor.newInstance();
        d.id = id; d.loaded = true; d.clipType = clip; d.sizeX = d.sizeY = 1;
        d.transforms = transforms.length == 0 ? null : transforms;
        return d;
    }
    @Test public void invisibleAndNonClippingChildrenDoNotBlock() throws Exception {
        ObjectDefinitions base = definition(1, 1, -1, 2, -1), child = definition(2, 0);
        assertNull(Native950ObjectClipping.resolve(base, id -> id == 2 ? child : null));
    }
    @Test public void matchingChildrenSupplyTheirOwnFootprintAndProjectileFlags() throws Exception {
        ObjectDefinitions base = definition(1, 1, 2, 3), a = definition(2, 2), b = definition(3, 2);
        a.sizeX = b.sizeX = 3; a.sizeY = b.sizeY = 2; a.projectileClip = b.projectileClip = true;
        assertSame(a, Native950ObjectClipping.resolve(base, id -> id == 2 ? a : b));
    }
    @Test public void playerDependentCollisionRetainsSharedBase() throws Exception {
        ObjectDefinitions base = definition(1, 2, 2, -1), child = definition(2, 2);
        assertSame(base, Native950ObjectClipping.resolve(base, id -> child));
    }
    @Test public void nestedUniformTransformsResolve() throws Exception {
        Map<Integer,ObjectDefinitions> defs = new HashMap<>();
        defs.put(1, definition(1, 2, 2, 3)); defs.put(2, definition(2, 2, 3, -1)); defs.put(3, definition(3, 0));
        assertNull(Native950ObjectClipping.resolve(defs.get(1), defs::get));
    }
    @Test public void cycleOrMissingDefinitionRetainsBase() throws Exception {
        ObjectDefinitions base = definition(1, 2, 1);
        assertSame(base, Native950ObjectClipping.resolve(base, id -> base));
        assertSame(base, Native950ObjectClipping.resolve(base, id -> null));
    }
    @Test public void ordinaryObjectsAreUnchanged() throws Exception {
        ObjectDefinitions base = definition(1, 2);
        assertSame(base, Native950ObjectClipping.resolve(base, id -> { throw new AssertionError(); }));
    }
}
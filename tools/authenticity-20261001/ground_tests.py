from pathlib import Path
p=Path('Valthyron952/tests/modern947/Native950RunePouchesTest.java');s=p.read_text();s=s.replace('new String[]{"Wear","Check runes","Retrieve runes"}', 'new String[]{"Wear","Check runes","Retrieve runes",null,id==38450||id==38451?"Destroy":"Drop"}')
idx=s.index('    static final class Fixture')
s=s[:idx]+'''    @Test public void droppedPouchRetainsContentsOnOwnerPickup(){try(Fixture f=new Fixture()){
        Item source=pouch(38452,554,Integer.MAX_VALUE,565,20);f.set(0,source);
        java.util.List<com.rs.game.item.floor.FloorItem> pile=new ArrayList<>();
        Native950InventoryDrop.Result dropped=Native950InventoryDrop.drop(f.p,f.c,0,38453,t->pile,i->false,i->{});
        assertEquals(1,dropped.moved);assertNull(f.item(0));assertTrue(Native950ItemState.same(source,dropped.groundItem));
        assertEquals(1,Native950GroundPickup.take(f.p,f.c,dropped.groundItem,pile).moved);
        assertTrue(pile.isEmpty());assertTrue(Native950ItemState.same(source,f.item(0)));
        assertEquals(0,Native950GroundPickup.take(f.p,f.c,dropped.groundItem,pile).moved);
    }}
    @Test public void failedGroundPublicationRestoresExactPouch(){try(Fixture f=new Fixture()){
        Item source=pouch(38452,554,40);f.set(0,source);java.util.List<com.rs.game.item.floor.FloorItem> pile=new ArrayList<>();
        assertEquals(0,Native950InventoryDrop.drop(f.p,f.c,0,38453,t->pile,i->false,i->{throw new IllegalStateException("publisher");}).moved);
        assertSame(source,f.item(0));assertTrue(pile.isEmpty());assertEquals(40,Native950RunePouches.stored(f.p,554));
    }}
    @Test public void fullBackpackPickupLeavesPouchOnGround(){try(Fixture f=new Fixture()){
        Item source=pouch(38452,554,40);com.rs.game.item.floor.FloorItem floor=new com.rs.game.item.floor.FloorItem(source,new WorldTile(f.p),f.p,false,true);
        java.util.List<com.rs.game.item.floor.FloorItem> pile=new ArrayList<>();pile.add(floor);f.fill();
        assertEquals(0,Native950GroundPickup.take(f.p,f.c,floor,pile).moved);assertSame(floor,pile.get(0));assertTrue(Native950ItemState.same(source,floor));
    }}
    @Test public void smallPouchDestroyRequiresConfirmationAndRemovesContents(){try(Fixture f=new Fixture()){
        f.set(0,pouch(38450,554,40));f.set(1,pouch(38450,554,80));
        Native950InventoryDestroy.Offer offer=Native950InventoryDestroy.offer(f.p,f.c,0,38451,"Destroy","Runes will be lost.");
        assertNotNull(offer.plan);assertFalse(offer.plan.offersAll);assertEquals(120,Native950RunePouches.stored(f.p,554));
        assertEquals(1,Native950InventoryDestroy.destroy(f.p,f.c,offer.plan,false).destroyed);
        assertNull(f.item(0));assertEquals(80,Native950RunePouches.stored(f.p,554));
        assertEquals(0,Native950InventoryDestroy.destroy(f.p,f.c,offer.plan,false).destroyed);
    }}
    @Test public void changedPouchContentsInvalidateDestroyConfirmation(){try(Fixture f=new Fixture()){
        Item source=pouch(38450,554,40);f.set(0,source);
        Native950InventoryDestroy.Offer offer=Native950InventoryDestroy.offer(f.p,f.c,0,38451,"Destroy",null);
        source.getAttributes().put(Key.ITEM_RUNE_POUCH_DATA,Native950RunePouches.data(source).with(0,554,80));
        assertEquals(0,Native950InventoryDestroy.destroy(f.p,f.c,offer.plan,false).destroyed);assertEquals(80,Native950RunePouches.stored(f.p,554));
    }}
''' + s[idx:];p.write_text(s)

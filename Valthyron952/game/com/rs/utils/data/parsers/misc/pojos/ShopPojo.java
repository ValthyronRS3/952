package com.rs.utils.data.parsers.misc.pojos;

import lombok.Data;

@Data
public class ShopPojo {
    private int shopId;
    private final String name;
    private final int[] npcIds;
    private final ShopCurrency currency;
    private final ShopItem[] items;
    private final boolean isGeneralStore;
    private final boolean isSellingBlocked;

    public ShopPojo() {
        shopId = -1;
        npcIds = new int[0];
        name = null;
        currency = ShopCurrency.GP;
        items = null;
        isGeneralStore = false;
        isSellingBlocked = false;
    }

    private ShopPojo(ShopPojo other) {
        shopId = other.shopId;
        name = other.name;
        npcIds = other.npcIds;
        currency = other.currency;
        items = new ShopItem[other.items.length];
        isSellingBlocked = other.isSellingBlocked;
        for(int i=0;i<items.length;i++){ShopItem item=other.items[i];items[i]=item==null?null:new ShopItem(item.getId(),item.getAmount(),item.getPrice(),item.isNoBuyback());}
        isGeneralStore = other.isGeneralStore;
    }

    @Override
    public Object clone() {
        return new ShopPojo(this);
    }
}

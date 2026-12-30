package com.deshibazar.shop.entity;

/** Decides which options a product has and how its price is calculated. */
public enum ProductType {
    PANJABI, FABRIC, WALLET, BELT, BAG;

    /** Fabric is priced and stocked per yard (gaj); everything else per piece. */
    public boolean soldByYard() {
        return this == FABRIC;
    }

    public boolean hasSizes() {
        return this == PANJABI || this == BELT;
    }
}

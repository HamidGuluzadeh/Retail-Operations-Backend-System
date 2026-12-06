package com.retail.ops.inventory.model;

public enum StockMovementType {
    SUPPLY_RECEIPT,
    POS_SALE,
    POS_RETURN,
    TRANSFER_OUT,
    TRANSFER_IN,
    ADJUSTMENT_IN,
    ADJUSTMENT_OUT,
    DAMAGE_WRITE_OFF,
    EXPIRY_WRITE_OFF,
    STOCKTAKE_CORRECTION
}

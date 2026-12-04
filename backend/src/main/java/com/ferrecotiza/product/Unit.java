package com.ferrecotiza.product;

/** Unidad de medida o de venta de un producto. Cada presentación (galón, balde...) es un producto propio. */
public enum Unit {
    UNIT, KG, BAG, METER, LITER, GALLON, BUCKET, BOX, ROLL, PAIR, SQUARE_METER, SHEET;

    /** Solo lo que se mide se puede vender fraccionado; lo demás va en cantidades enteras. */
    public boolean allowsDecimals() {
        return this == KG || this == METER || this == LITER || this == SQUARE_METER;
    }

    /** Falla si la cantidad tiene decimales y la unidad no los admite. */
    public boolean accepts(java.math.BigDecimal quantity) {
        return allowsDecimals() || quantity.stripTrailingZeros().scale() <= 0;
    }
}

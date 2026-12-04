package com.ferrecotiza.stock;

import java.util.EnumSet;
import java.util.Set;

/** Motivo de un movimiento. INITIAL y QUOTATION_ACCEPTED solo los genera el sistema. */
public enum MovementReason {
    INITIAL(MovementType.IN, false),
    PURCHASE(MovementType.IN, true),
    RETURN(MovementType.IN, true),
    ADJUSTMENT_IN(MovementType.IN, true),
    QUOTATION_ACCEPTED(MovementType.OUT, false),
    DIRECT_SALE(MovementType.OUT, true),
    DAMAGE(MovementType.OUT, true),
    ADJUSTMENT_OUT(MovementType.OUT, true);

    private final MovementType type;
    private final boolean manual;

    MovementReason(MovementType type, boolean manual) {
        this.type = type;
        this.manual = manual;
    }

    public MovementType type() {
        return type;
    }

    /** Si el usuario puede elegirlo al registrar un movimiento a mano. */
    public boolean isManual() {
        return manual;
    }

    public static Set<MovementReason> manualFor(MovementType type) {
        Set<MovementReason> result = EnumSet.noneOf(MovementReason.class);
        for (MovementReason r : values()) {
            if (r.manual && r.type == type) {
                result.add(r);
            }
        }
        return result;
    }
}

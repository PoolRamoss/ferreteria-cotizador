package com.ferrecotiza.quotation;

/** Estados: DRAFT -> SENT -> (ACCEPTED | REJECTED). Aceptada y rechazada son finales. */
public enum QuotationStatus {
    DRAFT("borrador"),
    SENT("enviada"),
    ACCEPTED("aceptada"),
    REJECTED("rechazada");

    private final String label;

    QuotationStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean canEdit() {
        return this == DRAFT;
    }

    public boolean canDecide() {
        return this == DRAFT || this == SENT;
    }

    public boolean isPending() {
        return canDecide();
    }
}

package com.ferrecotiza.quotation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Cálculo de totales de una cotización (función pura, sin acceso a datos).
 * <ul>
 *   <li>línea = cantidad × precio × (1 − descuento %), redondeada a 2 decimales (HALF_UP)</li>
 *   <li>subtotal = suma de líneas</li>
 *   <li>IGV = 18 % del subtotal, redondeado a 2 decimales</li>
 *   <li>total = subtotal + IGV</li>
 * </ul>
 * Los precios de producto no incluyen IGV.
 */
public final class QuotationCalculator {

    public static final BigDecimal IGV_RATE = new BigDecimal("0.18");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private QuotationCalculator() {
    }

    public record Line(BigDecimal unitPrice, BigDecimal quantity, BigDecimal discountPct) {
    }

    public record Result(List<BigDecimal> lineTotals, BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
    }

    public static Result calculate(List<Line> lines) {
        List<BigDecimal> lineTotals = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Line line : lines) {
            BigDecimal lineTotal = lineTotal(line);
            lineTotals.add(lineTotal);
            subtotal = subtotal.add(lineTotal);
        }
        subtotal = money(subtotal);
        BigDecimal igv = money(subtotal.multiply(IGV_RATE));
        return new Result(List.copyOf(lineTotals), subtotal, igv, subtotal.add(igv));
    }

    public static BigDecimal lineTotal(Line line) {
        BigDecimal discount = line.discountPct() == null ? BigDecimal.ZERO : line.discountPct();
        BigDecimal factor = BigDecimal.ONE.subtract(discount.divide(HUNDRED));
        return money(line.unitPrice().multiply(line.quantity()).multiply(factor));
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}

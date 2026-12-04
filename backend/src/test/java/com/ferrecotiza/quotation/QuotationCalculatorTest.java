package com.ferrecotiza.quotation;

import com.ferrecotiza.quotation.QuotationCalculator.Line;
import com.ferrecotiza.quotation.QuotationCalculator.Result;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class QuotationCalculatorTest {

    private static Line line(String price, String qty, String discount) {
        return new Line(new BigDecimal(price), new BigDecimal(qty), discount == null ? null : new BigDecimal(discount));
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void singleLineWithoutDiscount() {
        Result r = QuotationCalculator.calculate(List.of(line("32.90", "10", null)));
        assertThat(r.subtotal()).isEqualByComparingTo("329.00");
        assertThat(r.igv()).isEqualByComparingTo("59.22");
        assertThat(r.total()).isEqualByComparingTo("388.22");
    }

    @Test
    void discountIsAppliedPerLine() {
        Result r = QuotationCalculator.calculate(List.of(
                line("100.00", "2", "10"),   // 180.00
                line("50.00", "1", null)));  // 50.00
        assertThat(r.lineTotals()).containsExactly(bd("180.00"), bd("50.00"));
        assertThat(r.subtotal()).isEqualByComparingTo("230.00");
        assertThat(r.igv()).isEqualByComparingTo("41.40");
        assertThat(r.total()).isEqualByComparingTo("271.40");
    }

    @Test
    void igvIsRoundedHalfUpToTwoDecimals() {
        // 3 x 3.33 = 9.99 ; IGV = 1.7982 -> 1.80
        Result r = QuotationCalculator.calculate(List.of(line("3.33", "3", null)));
        assertThat(r.subtotal()).isEqualByComparingTo("9.99");
        assertThat(r.igv()).isEqualByComparingTo("1.80");
        assertThat(r.total()).isEqualByComparingTo("11.79");
    }

    @Test
    void lineRoundingUsesHalfUp() {
        // 0.5 x 0.01 = 0.005 -> 0.01 (HALF_UP)
        assertThat(QuotationCalculator.lineTotal(line("0.01", "0.5", null))).isEqualByComparingTo("0.01");
        // 1.005 no es representable en precio (2 decimales); 2.5 x 0.15 = 0.375 -> 0.38
        assertThat(QuotationCalculator.lineTotal(line("0.15", "2.5", null))).isEqualByComparingTo("0.38");
    }

    @Test
    void decimalQuantitiesForWeightAndLength() {
        // 2.5 kg x 6.50 = 16.25 ; 12.75 m x 3.20 = 40.80
        Result r = QuotationCalculator.calculate(List.of(line("6.50", "2.5", null), line("3.20", "12.75", null)));
        assertThat(r.lineTotals()).containsExactly(bd("16.25"), bd("40.80"));
        assertThat(r.subtotal()).isEqualByComparingTo("57.05");
        assertThat(r.igv()).isEqualByComparingTo("10.27");
        assertThat(r.total()).isEqualByComparingTo("67.32");
    }

    @Test
    void fullDiscountGivesZeroAndPartialDiscountWithDecimals() {
        assertThat(QuotationCalculator.lineTotal(line("45.00", "3", "100"))).isEqualByComparingTo("0.00");
        // 45.00 x 3 x (1 - 12.5 %) = 118.125 -> 118.13
        assertThat(QuotationCalculator.lineTotal(line("45.00", "3", "12.5"))).isEqualByComparingTo("118.13");
    }

    @Test
    void emptyQuotationIsZero() {
        Result r = QuotationCalculator.calculate(List.of());
        assertThat(r.subtotal()).isEqualByComparingTo("0.00");
        assertThat(r.igv()).isEqualByComparingTo("0.00");
        assertThat(r.total()).isEqualByComparingTo("0.00");
    }

    @Test
    void totalIsAlwaysSubtotalPlusIgv() {
        Result r = QuotationCalculator.calculate(List.of(
                line("7.77", "13", "3.5"), line("0.99", "101", "7"), line("1234.56", "0.333", null)));
        assertThat(r.total()).isEqualByComparingTo(r.subtotal().add(r.igv()));
        assertThat(r.subtotal().scale()).isEqualTo(2);
        assertThat(r.total().scale()).isEqualTo(2);
    }
}

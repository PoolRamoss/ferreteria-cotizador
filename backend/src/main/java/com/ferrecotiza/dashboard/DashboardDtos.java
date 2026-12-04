package com.ferrecotiza.dashboard;

import com.ferrecotiza.product.ProductDtos.ProductResponse;
import com.ferrecotiza.product.Unit;
import com.ferrecotiza.quotation.QuotationDtos.QuotationSummary;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record MonthlySales(LocalDate monthStart, BigDecimal total, long quotationCount) {
    }

    public record LowStock(long count, List<ProductResponse> items) {
    }

    public record PendingQuotations(long count, BigDecimal total, List<QuotationSummary> latest) {
    }

    public record TopProduct(Long productId, String code, String name, Unit unit,
                             long quotationCount, BigDecimal totalQuantity) {
    }

    public record DashboardResponse(MonthlySales salesThisMonth, LowStock lowStock,
                                    PendingQuotations pendingQuotations, List<TopProduct> topQuoted) {
    }
}

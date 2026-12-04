package com.ferrecotiza.dashboard;

import com.ferrecotiza.dashboard.DashboardDtos.DashboardResponse;
import com.ferrecotiza.dashboard.DashboardDtos.LowStock;
import com.ferrecotiza.dashboard.DashboardDtos.MonthlySales;
import com.ferrecotiza.dashboard.DashboardDtos.PendingQuotations;
import com.ferrecotiza.dashboard.DashboardDtos.TopProduct;
import com.ferrecotiza.product.ProductDtos.ProductResponse;
import com.ferrecotiza.product.ProductService;
import com.ferrecotiza.quotation.QuotationRepository;
import com.ferrecotiza.quotation.QuotationService;
import com.ferrecotiza.quotation.QuotationStatus;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
public class DashboardService {

    private static final Set<QuotationStatus> PENDING = EnumSet.of(QuotationStatus.DRAFT, QuotationStatus.SENT);

    private final QuotationRepository quotations;
    private final QuotationService quotationService;
    private final ProductService products;
    private final EntityManager em;
    private final Clock clock;

    public DashboardService(QuotationRepository quotations, QuotationService quotationService,
                            ProductService products, EntityManager em, Clock clock) {
        this.quotations = quotations;
        this.quotationService = quotationService;
        this.products = products;
        this.em = em;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardResponse build() {
        LocalDate today = LocalDate.now(clock);
        return new DashboardResponse(salesThisMonth(today), lowStock(), pending(today), topQuoted());
    }

    /** Ventas del mes = cotizaciones aceptadas durante el mes en curso (zona horaria del negocio). */
    private MonthlySales salesThisMonth(LocalDate today) {
        LocalDate start = today.withDayOfMonth(1);
        Instant from = start.atStartOfDay(clock.getZone()).toInstant();
        Instant to = start.plusMonths(1).atStartOfDay(clock.getZone()).toInstant();
        BigDecimal total = quotations.sumAcceptedBetween(from, to);
        long count = quotations.countByStatusAndAcceptedAtGreaterThanEqualAndAcceptedAtLessThan(
                QuotationStatus.ACCEPTED, from, to);
        return new MonthlySales(start, total, count);
    }

    private LowStock lowStock() {
        Page<ProductResponse> page = products.search(null, null, true, PageRequest.of(0, 10, Sort.by("name")));
        return new LowStock(page.getTotalElements(), page.getContent());
    }

    private PendingQuotations pending(LocalDate today) {
        return new PendingQuotations(quotations.countByStatusIn(PENDING), quotations.sumTotalByStatusIn(PENDING),
                quotations.findTop5ByStatusInOrderByCreatedAtDescIdDesc(PENDING).stream()
                        .map(q -> quotationService.toSummary(q, today)).toList());
    }

    /** Los 5 productos que aparecen en más cotizaciones (desempata por cantidad total). */
    private List<TopProduct> topQuoted() {
        return em.createQuery("""
                        select new com.ferrecotiza.dashboard.DashboardDtos$TopProduct(
                            p.id, p.code, p.name, p.unit, count(distinct q.id), sum(i.quantity))
                        from QuotationItem i join i.product p join i.quotation q
                        group by p.id, p.code, p.name, p.unit
                        order by count(distinct q.id) desc, sum(i.quantity) desc, p.name asc
                        """, TopProduct.class)
                .setMaxResults(5)
                .getResultList();
    }
}

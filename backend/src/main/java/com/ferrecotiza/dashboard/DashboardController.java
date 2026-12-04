package com.ferrecotiza.dashboard;

import com.ferrecotiza.dashboard.DashboardDtos.DashboardResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Panel")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Resumen: ventas del mes, stock bajo, cotizaciones pendientes y top 5 cotizados")
    public DashboardResponse get() {
        return service.build();
    }
}

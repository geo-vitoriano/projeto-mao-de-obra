package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.dashboard.DashboardService;
import br.com.maodeobra.dto.dashboard.DashboardAdminResponse;
import br.com.maodeobra.dto.dashboard.FiltroDashboardAdminRequest;
import br.com.maodeobra.mapper.DashboardMapper;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dashboard administrativo (RF-007-07 a RF-007-10), sem dados pessoais (RN-007-04). */
@Tag(name = "10. Admin - Dashboard")
@RestController
@RequestMapping("/api/admin/dashboard")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final DashboardService dashboardService;
    private final DashboardMapper dashboardMapper;

    public AdminDashboardController(DashboardService dashboardService, DashboardMapper dashboardMapper) {
        this.dashboardService = dashboardService;
        this.dashboardMapper = dashboardMapper;
    }

    /** Exemplo: /api/admin/dashboard?de=2026-11-01&ate=2026-11-30&regiaoId=1 */
    @GetMapping
    public DashboardAdminResponse dashboard(@Valid FiltroDashboardAdminRequest filtro) {
        return dashboardMapper.toResponse(dashboardService.dashboardAdmin(
                dashboardMapper.inicio(filtro), dashboardMapper.fim(filtro), filtro.regiaoId()));
    }
}

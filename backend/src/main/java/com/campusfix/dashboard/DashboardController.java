package com.campusfix.dashboard;

import com.campusfix.common.security.ActingUser;
import com.campusfix.common.security.CurrentUser;
import com.campusfix.dashboard.dto.DashboardSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    @Operation(summary = "Counts by status and priority + 5 recently updated, scoped to the user")
    public DashboardSummary summary(@ActingUser CurrentUser user) {
        return dashboardService.summary(user);
    }
}

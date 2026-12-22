package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.dashboard.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.10
 */
/** Ringkasan dashboard; butuh permission {@code dashboard.read}, angka mengikuti cakupan wilayah. */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Ringkasan keanggotaan & pengaderan")
@SecurityRequirement(name = "Bearer Authentication")
public class DashboardController {

    private final DashboardService service;

    @GetMapping
    @Operation(summary = "Ringkasan dashboard dalam cakupan wilayah user")
    public ResponseEntity<BaseResponse<DashboardDto>> ringkasan(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        DashboardDto data = service.ringkasan(jwt);
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000,
                "Success", data));
    }
}

package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.analytics.AnalyticsDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.analytics.AnalyticsService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 25/12/26
 * Time: 07.33
 */

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Ringkasan Google Analytics (GA4)")
@SecurityRequirement(name = "Bearer Authentication")
public class AnalyticsController {

    private final AnalyticsService service;

    @GetMapping
    @Operation(summary = "Ringkasan GA4 untuk 7/30/90 hari terakhir (analytics.read)")
    public ResponseEntity<BaseResponse<AnalyticsDto>> ringkasan(@AuthenticationPrincipal Jwt jwt,
                                                                @RequestParam(defaultValue = "30") int hari) {
        long start = System.nanoTime();
        AnalyticsDto d = service.ringkasan(jwt, hari);
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }
}

package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.infaq.KewajibanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.TarifInfaqDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 12.12
 */
@RestController
@RequestMapping("/api/v1/infaq")
@RequiredArgsConstructor
@Tag(name = "Infaq", description = "Infaq (iuran) bulanan anggota")
@SecurityRequirement(name = "Bearer Authentication")
public class InfaqController {

    private final InfaqService service;

    @GetMapping("/tarif")
    @Operation(summary = "Riwayat tarif infaq bulanan beserta tanggal berlakunya")
    public ResponseEntity<BaseResponse<List<TarifInfaqDto>>> tarif() {
        long start = System.nanoTime();
        List<TarifInfaqDto> d = service.tarif();
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }

    @GetMapping("/anggota/{npa}/kewajiban")
    @Operation(summary = "Kewajiban infaq per bulan seorang anggota (diri sendiri, atau infaq.read dalam cakupan)")
    public ResponseEntity<BaseResponse<KewajibanInfaqDto>> kewajiban(@AuthenticationPrincipal Jwt jwt,
                                                                    @PathVariable String npa,
                                                                    @RequestParam(required = false) String sampai) {
        long start = System.nanoTime();
        KewajibanInfaqDto d = service.kewajiban(jwt, npa, periode(sampai));
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }

    private static YearMonth periode(String v) {
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return YearMonth.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PERIODE_TIDAK_VALID", "Format periode harus yyyy-MM, mis. 2027-06.");
        }
    }
}

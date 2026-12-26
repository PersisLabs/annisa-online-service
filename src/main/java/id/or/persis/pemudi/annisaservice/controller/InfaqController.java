package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.infaq.DaftarTagihanDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KartuInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KewajibanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.TarifInfaqDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.request.infaq.AlasanRequest;
import id.or.persis.pemudi.annisaservice.request.infaq.CatatPembayaranRequest;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService;
import id.or.persis.pemudi.annisaservice.service.infaq.PembayaranInfaqService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    private final PembayaranInfaqService pembayaranService;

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

    @GetMapping("/anggota/{npa}/kartu")
    @Operation(summary = "Kartu infaq: status tiap bulan wajib (LUNAS/MENUNGGU/TUNGGAK/MENDATANG) dan riwayat pembayaran")
    public ResponseEntity<BaseResponse<KartuInfaqDto>> kartu(@AuthenticationPrincipal Jwt jwt, @PathVariable String npa) {
        long start = System.nanoTime();
        return ok(start, service.kartu(jwt, npa));
    }

    @GetMapping("/tagihan")
    @Operation(summary = "Daftar tagihan anggota dalam cakupan (infaq.read); status: TUNGGAK, LUNAS, TIDAK_WAJIB")
    public ResponseEntity<BaseResponse<DaftarTagihanDto>> tagihan(@AuthenticationPrincipal Jwt jwt,
                                                                @RequestParam(required = false) String pw,
                                                                @RequestParam(required = false) String pd,
                                                                @RequestParam(required = false) String pc,
                                                                @RequestParam(required = false) String cari,
                                                                @RequestParam(required = false) String status,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "20") int size) {
        long start = System.nanoTime();
        return ok(start, service.tagihan(jwt, pw, pd, pc, cari, status, page, size));
    }

    @GetMapping("/pembayaran")
    @Operation(summary = "Daftar transaksi infaq dalam cakupan (infaq.read), terbaru dulu")
    public ResponseEntity<BaseResponse<Page<PembayaranInfaqDto>>> daftarPembayaran(@AuthenticationPrincipal Jwt jwt,
                                                                                 @RequestParam(required = false) String status,
                                                                                 @RequestParam(required = false) String npa,
                                                                                 @RequestParam(defaultValue = "0") int page,
                                                                                 @RequestParam(defaultValue = "20") int size) {
        long start = System.nanoTime();
        return ok(start, pembayaranService.daftar(jwt, status, npa, page, size));
    }

    @PostMapping("/pembayaran")
    @Operation(summary = "Catat pembayaran infaq (infaq.create); dialokasikan ke bulan tertua yang belum terbayar")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> catat(@AuthenticationPrincipal Jwt jwt,
                                                                  @Valid @RequestBody CatatPembayaranRequest req,
                                                                  HttpServletRequest http) {
        long start = System.nanoTime();
        PembayaranInfaqDto d = pembayaranService.catat(jwt, req, PendaftaranPublikController.ip(http));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseBuilder.buildResponse(HttpStatus.CREATED, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }

    @PostMapping("/pembayaran/{id}/batal")
    @Operation(summary = "Batalkan pembayaran infaq beserta alasannya (infaq.cancel)")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> batal(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                                                  @Valid @RequestBody AlasanRequest req, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, pembayaranService.batal(jwt, id, req.alasan(), PendaftaranPublikController.ip(http)));
    }

    private static <T> ResponseEntity<BaseResponse<T>> ok(long start, T d) {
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

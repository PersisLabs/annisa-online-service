package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.mutasi.MutasiDto;
import id.or.persis.pemudi.annisaservice.dto.mutasi.MutasiRequest;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.mutasi.MutasiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
 * Date: 22/12/26
 * Time: 06.52
 */
/** Mutasi anggota antar-PC; butuh permission {@code mutasi.*} dan cakupan wilayah. */
@RestController
@RequestMapping("/api/v1/mutasi")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Mutasi", description = "Mutasi anggota antar-PC")
public class MutasiController {

    private final MutasiService service;

    @GetMapping
    @Operation(summary = "Daftar mutasi dalam cakupan (terbaru dulu)")
    public ResponseEntity<BaseResponse<Page<MutasiDto>>> daftar(@AuthenticationPrincipal Jwt jwt,
                                                                @RequestParam(required = false) String npa,
                                                                @RequestParam(required = false) String asal,
                                                                @RequestParam(required = false) String tujuan,
                                                                @PageableDefault(size = 20) Pageable pageable) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.daftar(jwt, npa, asal, tujuan, pageable)));
    }

    @PostMapping
    @Operation(summary = "Catat mutasi dan pindahkan PC anggota")
    public ResponseEntity<BaseResponse<MutasiDto>> tambah(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MutasiRequest req) {
        long start = System.nanoTime();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resp(HttpStatus.CREATED, start, "Mutasi dicatat.", service.tambah(jwt, req)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus mutasi (mutasi terakhir mengembalikan PC asal)")
    public ResponseEntity<BaseResponse<Void>> hapus(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        long start = System.nanoTime();
        service.hapus(jwt, id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Mutasi dihapus.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

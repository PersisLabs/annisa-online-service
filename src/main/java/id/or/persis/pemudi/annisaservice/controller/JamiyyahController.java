package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.master.PimpinanDto;
import id.or.persis.pemudi.annisaservice.dto.master.PimpinanRequest;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.master.Jenjang;
import id.or.persis.pemudi.annisaservice.service.master.MasterJamiyyahService;
import id.or.persis.pemudi.annisaservice.util.Akses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.00
 */
/**
 * Master PW/PD/PC. GET publik (dropdown formulir pendaftaran), tambah/ubah/hapus butuh
 * permission {@code masterpw|masterpd|masterpc.create|update|delete} (superadmin bebas).
 */
@RestController
@RequestMapping("/api/v1/jamiyyah/{jenjang}")
@RequiredArgsConstructor
@Tag(name = "Jamiyyah", description = "Master Pimpinan Wilayah, Daerah, dan Cabang")
public class JamiyyahController {

    private final MasterJamiyyahService service;

    @GetMapping
    @Operation(summary = "Daftar PW/PD/PC", description = "PD dapat disaring dengan pw, PC dengan pw dan/atau pd")
    public ResponseEntity<BaseResponse<List<PimpinanDto>>> list(@PathVariable String jenjang,
                                                                @RequestParam(required = false) String pw,
                                                                @RequestParam(required = false) String pd) {
        long start = System.nanoTime();
        List<PimpinanDto> data = service.list(Jenjang.dari(jenjang), pw, pd);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @GetMapping("/{kode}")
    @Operation(summary = "Detail PW/PD/PC")
    public ResponseEntity<BaseResponse<PimpinanDto>> get(@PathVariable String jenjang, @PathVariable String kode) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.get(Jenjang.dari(jenjang), kode)));
    }

    @PostMapping
    @Operation(summary = "Tambah PW/PD/PC")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<BaseResponse<PimpinanDto>> create(@PathVariable String jenjang, @AuthenticationPrincipal Jwt jwt,
                                                            @Valid @RequestBody PimpinanRequest req) {
        long start = System.nanoTime();
        Jenjang j = Jenjang.dari(jenjang);
        Akses.wajib(jwt, j.izin("create"));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resp(HttpStatus.CREATED, start, j.label() + " ditambahkan.", service.create(j, req)));
    }

    @PutMapping("/{kode}")
    @Operation(summary = "Ubah PW/PD/PC (kode tetap)")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<BaseResponse<PimpinanDto>> update(@PathVariable String jenjang, @PathVariable String kode,
                                                            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PimpinanRequest req) {
        long start = System.nanoTime();
        Jenjang j = Jenjang.dari(jenjang);
        Akses.wajib(jwt, j.izin("update"));
        return ResponseEntity.ok(resp(HttpStatus.OK, start, j.label() + " diperbarui.", service.update(j, kode, req)));
    }

    @DeleteMapping("/{kode}")
    @Operation(summary = "Hapus PW/PD/PC (ditolak bila masih dipakai)")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable String jenjang, @PathVariable String kode,
                                                     @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        Jenjang j = Jenjang.dari(jenjang);
        Akses.wajib(jwt, j.izin("delete"));
        service.delete(j, kode);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, j.label() + " dihapus.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

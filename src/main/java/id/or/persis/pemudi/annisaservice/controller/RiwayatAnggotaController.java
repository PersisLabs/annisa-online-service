package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.anggota.riwayat.JenisRiwayat;
import id.or.persis.pemudi.annisaservice.service.anggota.riwayat.RiwayatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.44
 */
/**
 * Riwayat anggota: {@code jenis} = keluarga, pendidikan, pekerjaan, keterampilan, organisasi, training, tafiq.
 * Tanggal memakai {@code yyyy-MM-dd}.
 */
@RestController
@RequestMapping("/api/v1/anggota/{npa}/data/{jenis}")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Riwayat anggota", description = "Keluarga, pendidikan, pekerjaan, keterampilan, organisasi, training, pengaderan")
public class RiwayatAnggotaController {

    private final RiwayatService service;

    @GetMapping
    @Operation(summary = "Daftar riwayat anggota")
    public ResponseEntity<BaseResponse<List<Map<String, Object>>>> daftar(@AuthenticationPrincipal Jwt jwt,
                                                                          @PathVariable String npa, @PathVariable String jenis) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.daftar(jwt, npa, JenisRiwayat.dari(jenis))));
    }

    @GetMapping("/trash")
    @Operation(summary = "Data riwayat terhapus (sampah), terbaru dulu")
    public ResponseEntity<BaseResponse<List<Map<String, Object>>>> sampah(@AuthenticationPrincipal Jwt jwt, @PathVariable String npa,
                                                                          @PathVariable String jenis) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.sampah(jwt, npa, JenisRiwayat.dari(jenis))));
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Pulihkan data riwayat terhapus")
    public ResponseEntity<BaseResponse<Map<String, Object>>> pulihkan(@AuthenticationPrincipal Jwt jwt, @PathVariable String npa,
                                                                      @PathVariable String jenis, @PathVariable long id) {
        long start = System.nanoTime();
        JenisRiwayat j = JenisRiwayat.dari(jenis);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Data " + j.judul + " dipulihkan.", service.pulihkan(jwt, npa, j, id)));
    }

    @PostMapping
    @Operation(summary = "Tambah riwayat anggota")
    public ResponseEntity<BaseResponse<Map<String, Object>>> tambah(@AuthenticationPrincipal Jwt jwt, @PathVariable String npa,
                                                                    @PathVariable String jenis,
                                                                    @RequestBody Map<String, Object> body) {
        long start = System.nanoTime();
        JenisRiwayat j = JenisRiwayat.dari(jenis);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp(HttpStatus.CREATED, start,
                "Data " + j.judul + " ditambahkan.", service.tambah(jwt, npa, j, body)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ubah riwayat anggota (seluruh field)")
    public ResponseEntity<BaseResponse<Map<String, Object>>> ubah(@AuthenticationPrincipal Jwt jwt, @PathVariable String npa,
                                                                  @PathVariable String jenis, @PathVariable long id,
                                                                  @RequestBody Map<String, Object> body) {
        long start = System.nanoTime();
        JenisRiwayat j = JenisRiwayat.dari(jenis);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Data " + j.judul + " diperbarui.",
                service.ubah(jwt, npa, j, id, body)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus riwayat anggota (soft delete)")
    public ResponseEntity<BaseResponse<Void>> hapus(@AuthenticationPrincipal Jwt jwt, @PathVariable String npa,
                                                    @PathVariable String jenis, @PathVariable long id) {
        long start = System.nanoTime();
        JenisRiwayat j = JenisRiwayat.dari(jenis);
        service.hapus(jwt, npa, j, id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Data " + j.judul + " dihapus.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

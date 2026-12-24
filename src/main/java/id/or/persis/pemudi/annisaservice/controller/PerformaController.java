package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.performa.PerformaDto;
import id.or.persis.pemudi.annisaservice.dto.performa.PerformaRequest;
import id.or.persis.pemudi.annisaservice.dto.performa.SoalDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.berkas.FotoJamiyyahService;
import id.or.persis.pemudi.annisaservice.service.performa.PerformaService;
import id.or.persis.pemudi.annisaservice.service.performa.TingkatPerforma;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.45
 */

/** Index Performa Jam'iyyah (IPJ) per tingkat {@code pw|pd|pc|pj}. */
@RestController
@RequestMapping("/api/v1/performa/{tingkat}")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Index Performa", description = "Survei Index Performa Jam'iyyah PW/PD/PC/PJ")
public class PerformaController {

    private final PerformaService service;
    private final FotoJamiyyahService fotoJamiyyah;

    @PostMapping("/hitung-ulang")
    @Operation(summary = "Hitung ulang poin semua survei IPJ tingkat ini dari jawaban tersimpan (superadmin)")
    public ResponseEntity<BaseResponse<PerformaService.HasilHitungUlang>> hitungUlang(@PathVariable String tingkat,
                                                                                      @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        PerformaService.HasilHitungUlang data = service.hitungUlang(jwt, TingkatPerforma.dari(tingkat));
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Poin " + data.diperbarui() + " survei diperbarui.", data));
    }

    @GetMapping("/soal")
    @Operation(summary = "Kuesioner IPJ: kategori, soal, pilihan & poin maksimal")
    public ResponseEntity<BaseResponse<SoalDto>> soal(@PathVariable String tingkat, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        SoalDto data = service.kuesioner(jwt, TingkatPerforma.dari(tingkat));
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @GetMapping
    @Operation(summary = "Daftar survei IPJ dalam cakupan wilayah")
    public ResponseEntity<BaseResponse<List<PerformaDto>>> list(@PathVariable String tingkat, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        List<PerformaDto> data = service.daftar(jwt, TingkatPerforma.dari(tingkat));
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @GetMapping("/{id}/foto")
    @Operation(summary = "Foto (404 bila memakai foto bawaan)")
    public ResponseEntity<byte[]> foto(@PathVariable String tingkat, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        BerkasS3.Unduhan u = fotoJamiyyah.performa(jwt, TingkatPerforma.dari(tingkat), id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(u.tipe()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff").body(u.isi());
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Ganti foto (JPG/PNG ≤ 8 MB, diperkecil & disimpan JPEG)")
    public ResponseEntity<BaseResponse<String>> unggahFoto(@PathVariable String tingkat, @PathVariable long id,
                                                           @RequestParam("file") MultipartFile file,
                                                           @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        String nama = fotoJamiyyah.unggahPerforma(jwt, TingkatPerforma.dari(tingkat), id, file);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Foto diperbarui.", nama));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail survei IPJ")
    public ResponseEntity<BaseResponse<PerformaDto>> get(@PathVariable String tingkat, @PathVariable long id,
                                                         @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        PerformaDto data = service.detail(jwt, TingkatPerforma.dari(tingkat), id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @PostMapping
    @Operation(summary = "Tambah survei IPJ (poin dihitung server)")
    public ResponseEntity<BaseResponse<PerformaDto>> create(@PathVariable String tingkat, @AuthenticationPrincipal Jwt jwt,
                                                            @Valid @RequestBody PerformaRequest req) {
        long start = System.nanoTime();
        PerformaDto data = service.tambah(jwt, TingkatPerforma.dari(tingkat), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp(HttpStatus.CREATED, start, "Index performa disimpan.", data));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ubah survei IPJ")
    public ResponseEntity<BaseResponse<PerformaDto>> update(@PathVariable String tingkat, @PathVariable long id,
                                                            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PerformaRequest req) {
        long start = System.nanoTime();
        PerformaDto data = service.ubah(jwt, TingkatPerforma.dari(tingkat), id, req);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Index performa diperbarui.", data));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus survei IPJ (soft delete)")
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable String tingkat, @PathVariable long id,
                                                     @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.hapus(jwt, TingkatPerforma.dari(tingkat), id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Index performa dihapus.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

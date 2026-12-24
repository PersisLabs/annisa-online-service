package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.monografi.MonografiDto;
import id.or.persis.pemudi.annisaservice.dto.monografi.MonografiRequest;
import id.or.persis.pemudi.annisaservice.dto.monografi.SkemaMonografiDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.berkas.FotoJamiyyahService;
import id.or.persis.pemudi.annisaservice.service.monografi.MonografiService;
import id.or.persis.pemudi.annisaservice.service.monografi.TingkatMonografi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import java.nio.charset.StandardCharsets;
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
 * Time: 04.41
 */
@RestController
@RequestMapping("/api/v1/monografi/{tingkat}")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Monografi", description = "Monografi & kejamiyyahan PW/PD/PC/PJ")
public class MonografiController {

    private final MonografiService service;
    private final FotoJamiyyahService fotoJamiyyah;

    @GetMapping("/skema")
    @Operation(summary = "Kolom isian monografi per tingkat (label, tipe, wajib, opsi)")
    public ResponseEntity<BaseResponse<SkemaMonografiDto>> skema(@PathVariable String tingkat, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        SkemaMonografiDto data = service.skema(jwt, TingkatMonografi.dari(tingkat));
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @GetMapping
    @Operation(summary = "Daftar monografi dalam cakupan wilayah")
    public ResponseEntity<BaseResponse<List<MonografiDto>>> list(@PathVariable String tingkat, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        List<MonografiDto> data = service.daftar(jwt, TingkatMonografi.dari(tingkat));
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @GetMapping("/{id}/foto")
    @Operation(summary = "Foto (404 bila memakai foto bawaan)")
    public ResponseEntity<byte[]> foto(@PathVariable String tingkat, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        BerkasS3.Unduhan u = fotoJamiyyah.monografi(jwt, TingkatMonografi.dari(tingkat), id);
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
        String nama = fotoJamiyyah.unggahMonografi(jwt, TingkatMonografi.dari(tingkat), id, file);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Foto diperbarui.", nama));
    }

    @GetMapping("/{id}/sk")
    @Operation(summary = "Unduh berkas SK (PDF)")
    public ResponseEntity<byte[]> sk(@PathVariable String tingkat, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        BerkasS3.Unduhan u = fotoJamiyyah.skMonografi(jwt, TingkatMonografi.dari(tingkat), id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(u.tipe()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(u.nama(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff").body(u.isi());
    }

    @PostMapping(value = "/{id}/sk", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Unggah / ganti berkas SK (PDF ≤ 5 MB)")
    public ResponseEntity<BaseResponse<String>> unggahSk(@PathVariable String tingkat, @PathVariable long id,
                                                         @RequestParam("file") MultipartFile file,
                                                         @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        String nama = fotoJamiyyah.unggahSkMonografi(jwt, TingkatMonografi.dari(tingkat), id, file);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "SK disimpan.", nama));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail monografi")
    public ResponseEntity<BaseResponse<MonografiDto>> get(@PathVariable String tingkat, @PathVariable long id,
                                                          @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        MonografiDto data = service.detail(jwt, TingkatMonografi.dari(tingkat), id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @PostMapping
    @Operation(summary = "Tambah monografi beserta kejamiyyahan")
    public ResponseEntity<BaseResponse<MonografiDto>> create(@PathVariable String tingkat, @AuthenticationPrincipal Jwt jwt,
                                                             @RequestBody MonografiRequest req) {
        long start = System.nanoTime();
        MonografiDto data = service.tambah(jwt, TingkatMonografi.dari(tingkat), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp(HttpStatus.CREATED, start, "Monografi disimpan.", data));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ubah monografi beserta kejamiyyahan")
    public ResponseEntity<BaseResponse<MonografiDto>> update(@PathVariable String tingkat, @PathVariable long id,
                                                             @AuthenticationPrincipal Jwt jwt, @RequestBody MonografiRequest req) {
        long start = System.nanoTime();
        MonografiDto data = service.ubah(jwt, TingkatMonografi.dari(tingkat), id, req);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Monografi diperbarui.", data));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus monografi (soft delete)")
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable String tingkat, @PathVariable long id,
                                                     @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.hapus(jwt, TingkatMonografi.dari(tingkat), id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Monografi dihapus.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

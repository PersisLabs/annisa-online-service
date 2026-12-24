package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.SuaraMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.muktamar13.SuaraMuktamar13Service;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;

import static id.or.persis.pemudi.annisaservice.controller.Muktamar13Controller.ok;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 11.16
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Muktamar XIII Perhitungan Suara", description = "Layar hasil publik & panel panitia penghitung suara")
public class Muktamar13SuaraController {

    private static final String PUBLIK = "/api/v1/publik/muktamar13/suara";
    private static final String PANEL = "/api/v1/muktamar13/suara";

    private final SuaraMuktamar13Service suara;

    @GetMapping(PUBLIK)
    @Operation(summary = "Hasil perhitungan suara (layar publik, refresh tiap detik)")
    public ResponseEntity<BaseResponse<SuaraMuktamar13Dto.Hasil>> hasil() {
        long start = System.nanoTime();
        ResponseEntity<BaseResponse<SuaraMuktamar13Dto.Hasil>> r = ok(start, "Hasil perhitungan suara.", suara.hasil());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(r.getBody());
    }

    @GetMapping(PUBLIK + "/kandidat/{id}/foto")
    @Operation(summary = "Foto kandidat")
    public ResponseEntity<byte[]> foto(@PathVariable long id) {
        BerkasS3.Unduhan u = suara.foto(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(u.tipe())).cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .header("X-Content-Type-Options", "nosniff").body(u.isi());
    }

    @GetMapping(PANEL)
    @Operation(summary = "Panel panitia: hasil perhitungan suara")
    public ResponseEntity<BaseResponse<SuaraMuktamar13Dto.Hasil>> panel(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Hasil perhitungan suara.", suara.panel(jwt));
    }

    @PostMapping(value = PANEL + "/kandidat", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tambah kandidat (no. urut & foto opsional)")
    public ResponseEntity<BaseResponse<Void>> tambahKandidat(@RequestParam(required = false) String nomorUrut, @RequestParam(required = false) String nama,
                                                            @RequestParam(required = false) MultipartFile foto, @AuthenticationPrincipal Jwt jwt)
            throws IOException {
        long start = System.nanoTime();
        byte[] isi = foto == null || foto.isEmpty() ? null : foto.getBytes();
        return ok(start, suara.tambahKandidat(jwt, nomorUrut, nama, isi), null);
    }

    @PostMapping(PANEL + "/kandidat/{id}/tambah")
    @Operation(summary = "+1 suara")
    public ResponseEntity<BaseResponse<SuaraMuktamar13Dto.Hasil>> tambah(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Suara ditambahkan.", suara.tambah(jwt, id));
    }

    @PostMapping(PANEL + "/kandidat/{id}/kurang")
    @Operation(summary = "Koreksi −1 suara")
    public ResponseEntity<BaseResponse<SuaraMuktamar13Dto.Hasil>> kurang(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Suara dikoreksi.", suara.kurang(jwt, id));
    }

    @DeleteMapping(PANEL + "/kandidat/{id}")
    @Operation(summary = "Hapus kandidat beserta suaranya")
    public ResponseEntity<BaseResponse<Void>> hapus(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, suara.hapus(jwt, id), null);
    }

    @PostMapping(PANEL + "/reset")
    @Operation(summary = "Kosongkan semua suara (konfirmasi: RESET)")
    public ResponseEntity<BaseResponse<Void>> reset(@RequestBody(required = false) SuaraMuktamar13Dto.Reset req, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, suara.reset(jwt, req), null);
    }
}

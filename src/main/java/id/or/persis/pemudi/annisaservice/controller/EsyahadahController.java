package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.esyahadah.CsvMarufHasilDto;
import id.or.persis.pemudi.annisaservice.dto.esyahadah.EsyahadahDto;
import id.or.persis.pemudi.annisaservice.dto.esyahadah.TerbitRequest;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.esyahadah.EsyahadahService;
import id.or.persis.pemudi.annisaservice.service.esyahadah.JenisSyahadah;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.44
 */
@RestController
@RequestMapping("/api/v1/esyahadah")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "e-Syahadah", description = "e-Syahadah ma'ruf, pra ma'ruf & PKP: daftar, unduh PDF, terbit manual, kirim ulang, CSV ma'ruf")
public class EsyahadahController {

    private final EsyahadahService service;

    static JenisSyahadah jenis(String s) {
        return switch (s) {
            case "pramaruf" -> JenisSyahadah.PRAMARUF;
            case "pkp1" -> JenisSyahadah.PKP1;
            case "tam" -> JenisSyahadah.TAM;
            default -> JenisSyahadah.MARUF;
        };
    }

    @GetMapping("/{jenis:maruf|pramaruf|pkp1|tam}")
    @Operation(summary = "Daftar e-Syahadah yang sudah terbit dalam cakupan wilayah")
    public ResponseEntity<BaseResponse<List<EsyahadahDto>>> list(@PathVariable String jenis, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.daftar(jwt, jenis(jenis))));
    }

    @GetMapping("/{jenis:maruf|pramaruf|pkp1|tam}/{ref}/pdf")
    @Operation(summary = "Unduh PDF e-Syahadah (ref: id anggota / id muhadloroh / id peserta PKP atau TAM)")
    public ResponseEntity<byte[]> pdf(@PathVariable String jenis, @PathVariable String ref, @AuthenticationPrincipal Jwt jwt) {
        EsyahadahService.Unduhan u = service.unduh(jwt, jenis(jenis), ref);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(u.nama(), StandardCharsets.UTF_8).build().toString())
                .body(u.isi());
    }

    @PostMapping("/{jenis:maruf|pramaruf|pkp1|tam}/{ref}")
    @Operation(summary = "Terbitkan e-Syahadah secara manual (mengembalikan yang sudah ada bila pernah terbit)")
    public ResponseEntity<BaseResponse<EsyahadahDto>> terbitkan(@PathVariable String jenis, @PathVariable String ref,
                                                                @AuthenticationPrincipal Jwt jwt,
                                                                @RequestBody(required = false) TerbitRequest req) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "e-Syahadah diterbitkan.",
                service.terbitkanManual(jwt, jenis(jenis), ref, req)));
    }

    @PostMapping("/{jenis:maruf|pramaruf|pkp1|tam}/{ref}/kirim")
    @Operation(summary = "Kirim ulang e-Syahadah ke email (dan WhatsApp) peserta")
    public ResponseEntity<BaseResponse<Void>> kirim(@PathVariable String jenis, @PathVariable String ref,
                                                    @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        String email = service.kirimUlang(jwt, jenis(jenis), ref);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "e-Syahadah dikirim ke " + email + ".", null));
    }

    @PostMapping(value = "/maruf/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Terbitkan e-Syahadah ma'ruf massal dari CSV (no, npa, tempat_maruf, tanggal ddMMyyyy)")
    public ResponseEntity<BaseResponse<CsvMarufHasilDto>> csv(@RequestParam("berkas") MultipartFile berkas,
                                                              @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        if (berkas == null || berkas.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CSV_KOSONG", "Pilih berkas CSV terlebih dahulu.");
        }
        try (InputStream in = berkas.getInputStream()) {
            CsvMarufHasilDto h = service.unggahCsvMaruf(jwt, in);
            return ResponseEntity.ok(resp(HttpStatus.OK, start,
                    h.diterbitkan().size() + " e-Syahadah diterbitkan, " + h.dilewati().size() + " baris dilewati.", h));
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CSV_TIDAK_TERBACA", "Berkas CSV tidak dapat dibaca.");
        }
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

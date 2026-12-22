package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.ajuan.AjuanDto;
import id.or.persis.pemudi.annisaservice.dto.ajuan.SetujuiAjuanDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.ajuan.AjuanService;
import id.or.persis.pemudi.annisaservice.service.ajuan.JenisAjuan;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.23
 */
@RestController
@RequestMapping("/api/v1/{jenis:rekap-caang|rekap-pramaruf|heregistrasi}")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Rekap & Heregistrasi", description = "Konfirmasi ajuan rekap caang, rekap pra ma'ruf, dan heregistrasi")
public class AjuanController {

    private final AjuanService service;

    static JenisAjuan jenis(String s) {
        return switch (s) {
            case "rekap-caang" -> JenisAjuan.REKAP_CAANG;
            case "heregistrasi" -> JenisAjuan.HEREGISTRASI;
            case "rekap-pramaruf" -> JenisAjuan.REKAP_MUHADLOROH;
            default -> throw new BusinessException(HttpStatus.NOT_FOUND, "JENIS_TIDAK_DIKENAL", "Jenis ajuan tidak dikenal.");
        };
    }

    @GetMapping
    @Operation(summary = "Daftar ajuan beserta berkasnya")
    public ResponseEntity<BaseResponse<List<AjuanDto>>> list(@PathVariable String jenis, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.daftar(jwt, jenis(jenis))));
    }

    @GetMapping("/{id}/berkas/{berkasId}")
    @Operation(summary = "Unduh berkas ajuan (Excel / bukti transfer) dari S3")
    public ResponseEntity<byte[]> berkas(@PathVariable String jenis, @PathVariable long id, @PathVariable String berkasId,
                                         @AuthenticationPrincipal Jwt jwt) {
        AjuanService.Unduhan u = service.unduh(jwt, jenis(jenis), id, berkasId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(u.tipe()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(u.nama(), StandardCharsets.UTF_8).build().toString())
                .body(u.isi());
    }

    @PostMapping("/{id}/setujui")
    @Operation(summary = "Setujui ajuan; heregistrasi menandai anggota di Excel sudah bayar")
    public ResponseEntity<BaseResponse<SetujuiAjuanDto>> setujui(@PathVariable String jenis, @PathVariable long id,
                                                                 @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        SetujuiAjuanDto data = service.setujui(jwt, jenis(jenis), id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Ajuan disetujui.", data));
    }

    @PostMapping("/{id}/tolak")
    @Operation(summary = "Tolak ajuan dan kirim email penolakan")
    public ResponseEntity<BaseResponse<Void>> tolak(@PathVariable String jenis, @PathVariable long id,
                                                    @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.tolak(jwt, jenis(jenis), id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Ajuan ditolak.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

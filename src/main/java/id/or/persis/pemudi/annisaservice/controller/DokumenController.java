package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.dokumen.DokumenDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.dokumen.DokumenService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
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
 * Time: 05.14
 */
@RestController
@RequestMapping("/api/v1/dokumen")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Dokumen", description = "Arsip dokumen anggota (t_document)")
public class DokumenController {

    private final DokumenService service;

    @GetMapping
    @Operation(summary = "Daftar dokumen (semua pengguna login)")
    public ResponseEntity<BaseResponse<List<DokumenDto>>> list(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.daftar(jwt)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Unggah dokumen (maks. 10 MB; PDF, Word, Excel, PowerPoint, JPG, PNG)")
    public ResponseEntity<BaseResponse<DokumenDto>> unggah(@RequestParam("berkas") MultipartFile berkas,
                                                           @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        if (berkas == null || berkas.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BERKAS_KOSONG", "Pilih berkas terlebih dahulu.");
        }
        try {
            DokumenDto d = service.unggah(jwt, berkas.getOriginalFilename(), berkas.getBytes());
            return ResponseEntity.status(HttpStatus.CREATED).body(resp(HttpStatus.CREATED, start, "Dokumen diunggah.", d));
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BERKAS_TIDAK_TERBACA", "Berkas tidak dapat dibaca.");
        }
    }

    @GetMapping("/{id}/berkas")
    @Operation(summary = "Unduh berkas dokumen")
    public ResponseEntity<byte[]> unduh(@PathVariable long id) {
        BerkasS3.Unduhan u = service.unduh(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(u.tipe()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(u.nama(), StandardCharsets.UTF_8).build().toString())
                .body(u.isi());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus dokumen (superadmin / admin_pp / tasykil_pp)")
    public ResponseEntity<BaseResponse<Void>> hapus(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.hapus(jwt, id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Dokumen dihapus.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

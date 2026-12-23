package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.caang.ApprovalHasilDto;
import id.or.persis.pemudi.annisaservice.dto.caang.ApprovalRequest;
import id.or.persis.pemudi.annisaservice.dto.pkp.PkpDto;
import id.or.persis.pemudi.annisaservice.dto.pkp.PkpRequest;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.pkp.JenisPkp;
import id.or.persis.pemudi.annisaservice.service.pkp.PkpService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
 * Date: 24/12/26
 * Time: 04.14
 */
@RestController
@RequestMapping("/api/v1/{jenis:pkp1|pkp2}")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "PKP & TAM", description = "Data peserta PKP (pkp1) & TAM (pkp2): nilai, kelulusan, persetujuan berjenjang")
public class PkpController {

    private final PkpService service;

    static JenisPkp jenis(String s) {
        return "pkp2".equals(s) ? JenisPkp.PKP2 : JenisPkp.PKP1;
    }

    @GetMapping
    @Operation(summary = "Daftar peserta dalam cakupan wilayah")
    public ResponseEntity<BaseResponse<List<PkpDto>>> list(@PathVariable String jenis, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.daftar(jwt, jenis(jenis))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail peserta")
    public ResponseEntity<BaseResponse<PkpDto>> get(@PathVariable String jenis, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.detail(jwt, jenis(jenis), id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ubah lokasi, tanggal, dan nilai peserta")
    public ResponseEntity<BaseResponse<PkpDto>> update(@PathVariable String jenis, @PathVariable long id,
                                                       @AuthenticationPrincipal Jwt jwt, @RequestBody PkpRequest req) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Data diperbarui.", service.ubah(jwt, jenis(jenis), id, req)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus peserta (soft delete)")
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable String jenis, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.hapus(jwt, jenis(jenis), id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Data dihapus.", null));
    }

    @PostMapping("/approval")
    @Operation(summary = "Setujui peserta ke jenjang pengguna (PC/PD/PW/PP)")
    public ResponseEntity<BaseResponse<ApprovalHasilDto>> approve(@PathVariable String jenis, @AuthenticationPrincipal Jwt jwt,
                                                                  @RequestBody ApprovalRequest req) {
        long start = System.nanoTime();
        ApprovalHasilDto data = service.setujui(jwt, jenis(jenis), req == null ? null : req.ids());
        return ResponseEntity.ok(resp(HttpStatus.OK, start, data.disetujui().size() + " peserta disetujui.", data));
    }

    @GetMapping("/{id}/berkas/{berkasId}")
    @Operation(summary = "Unduh berkas TAM (bukti transfer / surat rekomendasi)")
    public ResponseEntity<byte[]> berkas(@PathVariable String jenis, @PathVariable long id, @PathVariable long berkasId,
                                         @AuthenticationPrincipal Jwt jwt) {
        BerkasS3.Unduhan u = service.unduh(jwt, jenis(jenis), id, berkasId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(u.tipe()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(u.nama(), StandardCharsets.UTF_8).build().toString())
                .body(u.isi());
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

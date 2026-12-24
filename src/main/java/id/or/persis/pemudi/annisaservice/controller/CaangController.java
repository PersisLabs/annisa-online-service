package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.caang.ApprovalHasilDto;
import id.or.persis.pemudi.annisaservice.dto.caang.ApprovalRequest;
import id.or.persis.pemudi.annisaservice.dto.caang.CaangDto;
import id.or.persis.pemudi.annisaservice.dto.caang.CaangRequest;
import id.or.persis.pemudi.annisaservice.dto.caang.KelulusanHasilDto;
import id.or.persis.pemudi.annisaservice.dto.caang.KelulusanRequest;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.caang.CaangService;
import id.or.persis.pemudi.annisaservice.service.caang.FotoCalonService;
import id.or.persis.pemudi.annisaservice.service.caang.JenisCalon;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestParam;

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
 * Time: 05.00
 */
@RestController
@RequestMapping("/api/v1/{jenis:caang|muhadloroh}")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Calon Anggota & Pra Ma'ruf", description = "Data caang & muhadloroh: persetujuan berjenjang; kelulusan khusus caang")
public class CaangController {

    private final CaangService service;
    private final FotoCalonService fotoCalon;

    static JenisCalon jenis(String s) {
        return "muhadloroh".equals(s) ? JenisCalon.MUHADLOROH : JenisCalon.CAANG;
    }

    @GetMapping
    @Operation(summary = "Daftar calon anggota dalam cakupan wilayah")
    public ResponseEntity<BaseResponse<List<CaangDto>>> list(@PathVariable String jenis, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.daftar(jwt, jenis(jenis))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail calon anggota beserta riwayat keluarga, pendidikan, organisasi")
    public ResponseEntity<BaseResponse<CaangDto>> get(@PathVariable String jenis, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.detail(jwt, jenis(jenis), id)));
    }

    @GetMapping("/{id}/foto")
    @Operation(summary = "Foto calon anggota (404 bila memakai foto bawaan)")
    public ResponseEntity<byte[]> foto(@PathVariable String jenis, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        BerkasS3.Unduhan u = fotoCalon.foto(jwt, jenis(jenis), id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(u.tipe()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff").body(u.isi());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ubah data calon anggota")
    public ResponseEntity<BaseResponse<CaangDto>> update(@PathVariable String jenis, @PathVariable long id,
                                                         @AuthenticationPrincipal Jwt jwt, @RequestBody CaangRequest req) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Data diperbarui.", service.ubah(jwt, jenis(jenis), id, req)));
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Ganti foto calon anggota (JPG/PNG ≤ 8 MB, dipotong 3:4)")
    public ResponseEntity<BaseResponse<CaangDto>> gantiFoto(@PathVariable String jenis, @PathVariable long id,
                                                            @AuthenticationPrincipal Jwt jwt,
                                                            @RequestParam("file") MultipartFile file) {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Foto diperbarui.", service.gantiFoto(jwt, jenis(jenis), id, file)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus calon anggota (soft delete)")
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable String jenis, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.hapus(jwt, jenis(jenis), id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Data dihapus.", null));
    }

    @PostMapping("/approval")
    @Operation(summary = "Setujui calon anggota ke jenjang pengguna (PC/PD/PW/PP)")
    public ResponseEntity<BaseResponse<ApprovalHasilDto>> approve(@PathVariable String jenis, @AuthenticationPrincipal Jwt jwt,
                                                                  @RequestBody ApprovalRequest req) {
        long start = System.nanoTime();
        ApprovalHasilDto data = service.setujui(jwt, jenis(jenis), req == null ? null : req.ids());
        return ResponseEntity.ok(resp(HttpStatus.OK, start, data.disetujui().size() + " data disetujui.", data));
    }

    @PutMapping("/{id}/kelulusan")
    @Operation(summary = "Tetapkan kelulusan; LULUS menjadikan calon anggota sebagai anggota dengan NPA baru")
    public ResponseEntity<BaseResponse<KelulusanHasilDto>> kelulusan(@PathVariable String jenis, @PathVariable long id,
                                                                     @AuthenticationPrincipal Jwt jwt, @RequestBody KelulusanRequest req) {
        long start = System.nanoTime();
        if (jenis(jenis) != JenisCalon.CAANG) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "KELULUSAN_KHUSUS_CAANG", "Penetapan kelulusan hanya untuk calon anggota.");
        }
        KelulusanHasilDto data = service.tetapkanKelulusan(jwt, id, req == null ? null : req.status());
        String msg = data.npa() != null
                ? "Calon anggota lulus dan terdaftar sebagai anggota dengan NPA " + data.npa() + "."
                : "Calon anggota ditetapkan tidak lulus.";
        return ResponseEntity.ok(resp(HttpStatus.OK, start, msg, data));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

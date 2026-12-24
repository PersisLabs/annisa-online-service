package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.acara.AcaraAdminDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.acara.AcaraAdminService;
import id.or.persis.pemudi.annisaservice.service.acara.JenisAcara;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.15
 */
@RestController
@RequestMapping("/api/v1/acara/{acara:seminar|talkshow}")
@RequiredArgsConstructor
@Tag(name = "Acara (admin)", description = "Peserta seminar & talkshow: daftar, ekspor, naikkan cadangan, check-in, e-syahadah")
public class AcaraAdminController {

    private final AcaraAdminService service;

    @GetMapping
    @Operation(summary = "Daftar peserta & ringkasan kuota")
    public ResponseEntity<BaseResponse<AcaraAdminDto.Daftar>> daftar(@PathVariable String acara, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Success", service.daftar(jwt, JenisAcara.dari(acara)));
    }

    @GetMapping("/ekspor")
    @Operation(summary = "Ekspor peserta (xlsx)")
    public ResponseEntity<byte[]> ekspor(@PathVariable String acara, @AuthenticationPrincipal Jwt jwt) {
        JenisAcara j = JenisAcara.dari(acara);
        String nama = "peserta-" + j.slug + "-" + LocalDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".xlsx";
        return berkas(nama, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", service.ekspor(jwt, j));
    }

    @GetMapping("/{id}/bukti")
    @Operation(summary = "Bukti transfer peserta")
    public ResponseEntity<byte[]> bukti(@PathVariable String acara, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        AcaraAdminService.Unduhan u = service.bukti(jwt, JenisAcara.dari(acara), id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(u.tipe()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(u.nama()).build().toString()).body(u.isi());
    }

    @PostMapping("/{id}/naikkan")
    @Operation(summary = "Naikkan cadangan ke kursi utama (menunggu bayar) & kirim link bayar")
    public ResponseEntity<BaseResponse<AcaraAdminDto.Naikkan>> naikkan(@PathVariable String acara, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        AcaraAdminDto.Naikkan n = service.naikkan(jwt, JenisAcara.dari(acara), id);
        return ok(start, n.pesan(), n);
    }

    @PostMapping("/{id}/checkin")
    @Operation(summary = "Tandai hadir manual")
    public ResponseEntity<BaseResponse<Void>> checkin(@PathVariable String acara, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.checkin(jwt, JenisAcara.dari(acara), id, true);
        return ok(start, "Peserta ditandai hadir.", null);
    }

    @DeleteMapping("/{id}/checkin")
    @Operation(summary = "Batalkan check-in")
    public ResponseEntity<BaseResponse<Void>> batalCheckin(@PathVariable String acara, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.checkin(jwt, JenisAcara.dari(acara), id, false);
        return ok(start, "Check-in dibatalkan.", null);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus peserta (kursinya bebas kembali)")
    public ResponseEntity<BaseResponse<Void>> hapus(@PathVariable String acara, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.hapus(jwt, JenisAcara.dari(acara), id);
        return ok(start, "Data peserta berhasil dihapus.", null);
    }

    @GetMapping("/{id}/esyahadah")
    @Operation(summary = "Unduh e-syahadah (seminar)")
    public ResponseEntity<byte[]> esyahadah(@PathVariable String acara, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        AcaraAdminService.Unduhan u = service.esyahadah(jwt, JenisAcara.dari(acara), id);
        return berkas(u.nama(), u.tipe(), u.isi());
    }

    @PostMapping("/{id}/esyahadah")
    @Operation(summary = "Kirim e-syahadah lewat email (seminar)")
    public ResponseEntity<BaseResponse<Void>> kirimEsyahadah(@PathVariable String acara, @PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, service.kirimEsyahadah(jwt, JenisAcara.dari(acara), id), null);
    }

    @PostMapping("/esyahadah/kirim-semua")
    @Operation(summary = "Kirim e-syahadah ke semua peserta check-in yang belum dikirimi (latar belakang)")
    public ResponseEntity<BaseResponse<AcaraAdminDto.Jumlah>> kirimSemua(@PathVariable String acara, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        AcaraAdminDto.Jumlah n = service.kirimSemua(jwt, JenisAcara.dari(acara));
        return ok(start, n.pesan(), n);
    }

    private static ResponseEntity<byte[]> berkas(String nama, String tipe, byte[] isi) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(tipe))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nama).build().toString()).body(isi);
    }

    private static <T> ResponseEntity<BaseResponse<T>> ok(long start, String pesan, T data) {
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000, pesan, data));
    }
}

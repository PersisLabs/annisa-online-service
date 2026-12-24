package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.acara.AcaraPublikDto;
import id.or.persis.pemudi.annisaservice.dto.acara.FunwalkDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.acara.FunwalkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.34
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Funwalk", description = "Fun Walk GLM: pendaftaran publik, e-tiket, check-in & data peserta untuk admin")
public class FunwalkController {

    private static final String PUBLIK = "/api/v1/publik/acara/funwalk";
    private static final String ADMIN = "/api/v1/acara/funwalk";

    private final FunwalkService service;

    // ------------------------------------------------------------------ publik

    @GetMapping(PUBLIK)
    @Operation(summary = "Info Fun Walk & tautan pemesanan jersey")
    public ResponseEntity<BaseResponse<FunwalkDto.Info>> info(HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Info acara.", service.info(PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/anggota/{npa}")
    @Operation(summary = "Cek NPA peserta anggota")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Anggota>> anggota(@PathVariable String npa, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Anggota ditemukan.", service.cekAnggota(npa, PendaftaranPublikController.ip(http)));
    }

    @PostMapping(value = PUBLIK, consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE})
    @Operation(summary = "Daftar Fun Walk (anggota menyertakan ketua regu)")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Hasil>> daftar(@RequestParam(required = false) String statusAnggota,
                                                                     @RequestParam(required = false) String npa,
                                                                     @RequestParam(required = false) String namaLengkap,
                                                                     @RequestParam(required = false) String noHp,
                                                                     @RequestParam(required = false) String email,
                                                                     @RequestParam(required = false) String jenisKelamin,
                                                                     @RequestParam(required = false) Integer usia,
                                                                     @RequestParam(required = false) String namaPendamping,
                                                                     @RequestParam(required = false) String noKontakPendamping,
                                                                     @RequestParam(required = false) String captcha,
                                                                     @RequestParam(required = false) String situs,
                                                                     HttpServletRequest http) {
        long start = System.nanoTime();
        var req = new FunwalkDto.Daftar(statusAnggota, npa, namaLengkap, noHp, email, jenisKelamin, usia, namaPendamping, noKontakPendamping, captcha, situs);
        var h = service.daftar(req, PendaftaranPublikController.ip(http));
        return ResponseEntity.status(HttpStatus.CREATED).body(ResponseBuilder.buildResponse(HttpStatus.CREATED, lama(start), h.pesan(), h));
    }

    @GetMapping(PUBLIK + "/tiket/{noReg}")
    @Operation(summary = "Data e-tiket (tautan bertanda tangan)")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Tiket>> tiket(@PathVariable String noReg, @RequestParam(required = false) String t,
                                                                    HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "E-tiket.", service.tiket(noReg, t, PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/tiket/{noReg}/pdf")
    @Operation(summary = "Unduh e-tiket PDF dengan QR check-in")
    public ResponseEntity<byte[]> tiketPdf(@PathVariable String noReg, @RequestParam(required = false) String t, HttpServletRequest http) {
        byte[] pdf = service.tiketPdf(noReg, t, PendaftaranPublikController.ip(http));
        return berkas("e-tiket-funwalk-" + noReg.toUpperCase() + ".pdf", MediaType.APPLICATION_PDF_VALUE, pdf);
    }

    @PostMapping(PUBLIK + "/checkin/{noReg}")
    @Operation(summary = "Check-in peserta dari QR e-tiket")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Checkin>> checkin(@PathVariable String noReg, @RequestParam(required = false) String t,
                                                                        HttpServletRequest http) {
        long start = System.nanoTime();
        var c = service.checkin(noReg, t, PendaftaranPublikController.ip(http));
        return ok(start, c.sudahSebelumnya() ? "Peserta sudah check-in sebelumnya." : "Check-in berhasil.", c);
    }

    // ------------------------------------------------------------------ admin

    @GetMapping(ADMIN)
    @Operation(summary = "Daftar peserta Fun Walk")
    public ResponseEntity<BaseResponse<List<FunwalkDto.Peserta>>> daftarAdmin(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Success", service.daftarAdmin(jwt));
    }

    @GetMapping(ADMIN + "/ekspor")
    @Operation(summary = "Ekspor peserta Fun Walk (xlsx)")
    public ResponseEntity<byte[]> ekspor(@AuthenticationPrincipal Jwt jwt) {
        String nama = "peserta-funwalk-" + LocalDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".xlsx";
        return berkas(nama, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", service.ekspor(jwt));
    }

    @PostMapping(ADMIN + "/{id}/checkin")
    @Operation(summary = "Tandai peserta hadir")
    public ResponseEntity<BaseResponse<Void>> hadir(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.checkinAdmin(jwt, id, true);
        return ok(start, "Peserta ditandai hadir.", null);
    }

    @DeleteMapping(ADMIN + "/{id}/checkin")
    @Operation(summary = "Batalkan check-in peserta")
    public ResponseEntity<BaseResponse<Void>> batalHadir(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.checkinAdmin(jwt, id, false);
        return ok(start, "Check-in dibatalkan.", null);
    }

    @DeleteMapping(ADMIN + "/{id}")
    @Operation(summary = "Hapus peserta Fun Walk")
    public ResponseEntity<BaseResponse<Void>> hapus(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        service.hapus(jwt, id);
        return ok(start, "Data peserta berhasil dihapus.", null);
    }

    private static ResponseEntity<byte[]> berkas(String nama, String tipe, byte[] isi) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(tipe))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nama).build().toString()).body(isi);
    }

    private static <T> ResponseEntity<BaseResponse<T>> ok(long start, String pesan, T data) {
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, lama(start), pesan, data));
    }

    private static long lama(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}

package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.acara.AcaraPublikDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.acara.AcaraService;
import id.or.persis.pemudi.annisaservice.service.acara.JenisAcara;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.05
 */
@RestController
@RequestMapping("/api/v1/publik/acara/{acara:seminar|talkshow}")
@RequiredArgsConstructor
@Tag(name = "Acara publik", description = "Pendaftaran seminar & talkshow: kuota, daftar cadangan, bayar, e-tiket, check-in")
public class AcaraPublikController {

    private final AcaraService service;

    @GetMapping
    @Operation(summary = "Info acara & sisa kuota")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Info>> info(@PathVariable String acara, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Info acara.", service.info(JenisAcara.dari(acara), PendaftaranPublikController.ip(http)));
    }

    @GetMapping("/anggota/{npa}")
    @Operation(summary = "Cek NPA peserta anggota")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Anggota>> anggota(@PathVariable String acara, @PathVariable String npa, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Anggota ditemukan.", service.cekAnggota(JenisAcara.dari(acara), npa, PendaftaranPublikController.ip(http)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Daftar sebagai peserta (infaq & bukti transfer) atau cadangan (bila kursi penuh)")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Hasil>> daftar(@PathVariable String acara,
                                                                     @RequestParam(required = false) String jalur,
                                                                     @RequestParam(required = false) String statusAnggota,
                                                                     @RequestParam(required = false) String npa,
                                                                     @RequestParam(required = false) String namaLengkap,
                                                                     @RequestParam(required = false) String noHp,
                                                                     @RequestParam(required = false) String email,
                                                                     @RequestParam(required = false) String jenisKelamin,
                                                                     @RequestParam(required = false) Integer usia,
                                                                     @RequestParam(required = false) Integer infaq,
                                                                     @RequestParam(required = false) String captcha,
                                                                     @RequestParam(required = false) String situs,
                                                                     @RequestParam(required = false) MultipartFile bukti,
                                                                     HttpServletRequest http) {
        long start = System.nanoTime();
        var req = new AcaraPublikDto.Daftar(jalur, statusAnggota, npa, namaLengkap, noHp, email, jenisKelamin, usia, infaq, captcha, situs);
        var h = service.daftar(JenisAcara.dari(acara), req, berkas(bukti), PendaftaranPublikController.ip(http));
        return ResponseEntity.status(HttpStatus.CREATED).body(ResponseBuilder.buildResponse(HttpStatus.CREATED, lama(start), h.pesan(), h));
    }

    @GetMapping("/bayar/{token}")
    @Operation(summary = "Status tautan bayar cadangan yang dinaikkan")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Bayar>> infoBayar(@PathVariable String acara, @PathVariable String token, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Tautan pembayaran.", service.infoBayar(JenisAcara.dari(acara), token, PendaftaranPublikController.ip(http)));
    }

    @PostMapping(value = "/bayar/{token}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Kirim infaq & bukti transfer sebelum tenggat")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Hasil>> bayar(@PathVariable String acara, @PathVariable String token,
                                                                    @RequestParam(required = false) Integer infaq,
                                                                    @RequestParam(required = false) String captcha,
                                                                    @RequestParam(required = false) String situs,
                                                                    @RequestParam(required = false) MultipartFile bukti,
                                                                    HttpServletRequest http) {
        long start = System.nanoTime();
        var h = service.bayar(JenisAcara.dari(acara), token, infaq, berkas(bukti), captcha, situs, PendaftaranPublikController.ip(http));
        return ok(start, h.pesan(), h);
    }

    @GetMapping("/tiket/{noReg}")
    @Operation(summary = "Data e-tiket (tautan bertanda tangan)")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Tiket>> tiket(@PathVariable String acara, @PathVariable String noReg,
                                                                    @RequestParam(required = false) String t, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "E-tiket.", service.tiket(JenisAcara.dari(acara), noReg, t, PendaftaranPublikController.ip(http)));
    }

    @GetMapping("/tiket/{noReg}/pdf")
    @Operation(summary = "Unduh e-tiket PDF dengan QR check-in")
    public ResponseEntity<byte[]> tiketPdf(@PathVariable String acara, @PathVariable String noReg,
                                           @RequestParam(required = false) String t, HttpServletRequest http) {
        JenisAcara j = JenisAcara.dari(acara);
        byte[] pdf = service.tiketPdf(j, noReg, t, PendaftaranPublikController.ip(http));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("e-tiket-" + j.slug + "-" + noReg.toUpperCase() + ".pdf").build().toString())
                .body(pdf);
    }

    @PostMapping("/checkin/{noReg}")
    @Operation(summary = "Check-in peserta dari QR e-tiket")
    public ResponseEntity<BaseResponse<AcaraPublikDto.Checkin>> checkin(@PathVariable String acara, @PathVariable String noReg,
                                                                        @RequestParam(required = false) String t, HttpServletRequest http) {
        long start = System.nanoTime();
        var c = service.checkin(JenisAcara.dari(acara), noReg, t, PendaftaranPublikController.ip(http));
        return ok(start, c.sudahSebelumnya() ? "Peserta sudah check-in sebelumnya." : "Check-in berhasil.", c);
    }

    private static AcaraService.Berkas berkas(MultipartFile f) {
        if (f == null || f.isEmpty()) {
            return null;
        }
        try {
            return new AcaraService.Berkas(f.getOriginalFilename(), f.getBytes());
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BERKAS_TIDAK_TERBACA", "Berkas tidak dapat dibaca.");
        }
    }

    private static <T> ResponseEntity<BaseResponse<T>> ok(long start, String pesan, T data) {
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, lama(start), pesan, data));
    }

    private static long lama(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}

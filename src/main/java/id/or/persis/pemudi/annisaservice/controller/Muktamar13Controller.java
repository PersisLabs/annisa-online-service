package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.muktamar13.KelompokMuktamar13Service;
import id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service;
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
 * Time: 07.50
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Muktamar XIII", description = "Pendaftaran penggembira & tamu undangan, e-tiket, dan data untuk admin")
public class Muktamar13Controller {

    private static final String PUBLIK = "/api/v1/publik/muktamar13";
    private static final String ADMIN = "/api/v1/muktamar13";
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final PendaftaranMuktamar13Service pendaftaran;
    private final KelompokMuktamar13Service kelompok;

    // ------------------------------------------------------------------ publik

    @GetMapping(PUBLIK + "/penggembira")
    @Operation(summary = "Info Muktamar XIII & sisa kuota penggembira")
    public ResponseEntity<BaseResponse<Muktamar13Dto.InfoPenggembira>> infoPenggembira(HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Info penggembira.", pendaftaran.infoPenggembira(PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/penggembira/anggota/{npa}")
    @Operation(summary = "Cek NPA calon penggembira (kontak disamarkan)")
    public ResponseEntity<BaseResponse<Muktamar13Dto.CekAnggota>> cekAnggota(@PathVariable String npa, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Anggota ditemukan.", pendaftaran.cekAnggota(npa, PendaftaranPublikController.ip(http)));
    }

    @PostMapping(value = PUBLIK + "/penggembira", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE})
    @Operation(summary = "Daftar penggembira (anggota/simpatisan)")
    public ResponseEntity<BaseResponse<Muktamar13Dto.Hasil>> daftarPenggembira(@RequestParam(required = false) String kategori,
                                                                               @RequestParam(required = false) String npa,
                                                                               @RequestParam(required = false) String namaLengkap,
                                                                               @RequestParam(required = false) String noHp,
                                                                               @RequestParam(required = false) String email,
                                                                               @RequestParam(required = false) String kdPw,
                                                                               @RequestParam(required = false) String kdPd,
                                                                               @RequestParam(required = false) String kdPc,
                                                                               @RequestParam(required = false) String captcha,
                                                                               @RequestParam(required = false) String situs,
                                                                               HttpServletRequest http) {
        long start = System.nanoTime();
        var req = new Muktamar13Dto.DaftarPenggembira(kategori, npa, namaLengkap, noHp, email, kdPw, kdPd, kdPc, captcha, situs);
        return dibuat(start, pendaftaran.daftarPenggembira(req, PendaftaranPublikController.ip(http)));
    }

    @PostMapping(value = PUBLIK + "/undangan", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE})
    @Operation(summary = "Daftar tamu undangan (otonom/umum)")
    public ResponseEntity<BaseResponse<Muktamar13Dto.Hasil>> daftarUndangan(@RequestParam(required = false) String kategori,
                                                                            @RequestParam(required = false) String npaNiat,
                                                                            @RequestParam(required = false) String namaLengkap,
                                                                            @RequestParam(required = false) String delegasi,
                                                                            @RequestParam(required = false) String noHp,
                                                                            @RequestParam(required = false) String email,
                                                                            @RequestParam(required = false) String captcha,
                                                                            @RequestParam(required = false) String situs,
                                                                            HttpServletRequest http) {
        long start = System.nanoTime();
        var req = new Muktamar13Dto.DaftarUndangan(kategori, npaNiat, namaLengkap, delegasi, noHp, email, captcha, situs);
        return dibuat(start, pendaftaran.daftarUndangan(req, PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/tiket/{kode}")
    @Operation(summary = "E-tiket penggembira/undangan & tautan check-in")
    public ResponseEntity<BaseResponse<Muktamar13Dto.Tiket>> tiket(@PathVariable String kode, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "E-tiket.", pendaftaran.tiket(kode, PendaftaranPublikController.ip(http)));
    }

    // ------------------------------------------------------------------ admin

    @GetMapping(ADMIN + "/penggembira")
    @Operation(summary = "Daftar penggembira")
    public ResponseEntity<BaseResponse<List<Muktamar13Dto.Penggembira>>> penggembira(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Success", kelompok.penggembira(jwt));
    }

    @GetMapping(ADMIN + "/penggembira/ekspor")
    @Operation(summary = "Ekspor penggembira (xlsx)")
    public ResponseEntity<byte[]> eksporPenggembira(@RequestParam(required = false) String kategori, @AuthenticationPrincipal Jwt jwt) {
        return berkas("penggembira-muktamar13", kelompok.eksporPenggembira(jwt, kategori));
    }

    @DeleteMapping(ADMIN + "/penggembira/{id}")
    @Operation(summary = "Hapus penggembira")
    public ResponseEntity<BaseResponse<Void>> hapusPenggembira(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        kelompok.hapusPenggembira(jwt, id);
        return ok(start, "Data penggembira berhasil dihapus.", null);
    }

    @GetMapping(ADMIN + "/undangan")
    @Operation(summary = "Daftar tamu undangan")
    public ResponseEntity<BaseResponse<List<Muktamar13Dto.Undangan>>> undangan(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Success", kelompok.undangan(jwt));
    }

    @GetMapping(ADMIN + "/undangan/ekspor")
    @Operation(summary = "Ekspor tamu undangan (xlsx)")
    public ResponseEntity<byte[]> eksporUndangan(@RequestParam(required = false) String kategori, @AuthenticationPrincipal Jwt jwt) {
        return berkas("undangan-muktamar13", kelompok.eksporUndangan(jwt, kategori));
    }

    @DeleteMapping(ADMIN + "/undangan/{id}")
    @Operation(summary = "Hapus tamu undangan")
    public ResponseEntity<BaseResponse<Void>> hapusUndangan(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        kelompok.hapusUndangan(jwt, id);
        return ok(start, "Data tamu undangan berhasil dihapus.", null);
    }

    private static ResponseEntity<byte[]> berkas(String awalan, byte[] isi) {
        String nama = awalan + "-" + LocalDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".xlsx";
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(XLSX))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nama).build().toString()).body(isi);
    }

    private static <T> ResponseEntity<BaseResponse<T>> dibuat(long start, T data) {
        String pesan = data instanceof Muktamar13Dto.Hasil h ? h.pesan() : "Created";
        return ResponseEntity.status(HttpStatus.CREATED).body(ResponseBuilder.buildResponse(HttpStatus.CREATED, lama(start), pesan, data));
    }

    private static <T> ResponseEntity<BaseResponse<T>> ok(long start, String pesan, T data) {
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, lama(start), pesan, data));
    }

    private static long lama(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}

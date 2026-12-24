package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.muktamar13.KelompokMuktamar13Service;
import id.or.persis.pemudi.annisaservice.service.muktamar13.PanitiaMuktamar13Service;
import id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service;
import id.or.persis.pemudi.annisaservice.service.muktamar13.PesertaMuktamar13Service;
import id.or.persis.pemudi.annisaservice.service.muktamar13.StatusMuktamar13;
import id.or.persis.pemudi.annisaservice.service.muktamar13.TiketMuktamar13;
import id.or.persis.pemudi.annisaservice.service.muktamar13.TasykilLhkMuktamar13Service;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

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
@Tag(name = "Muktamar XIII", description = "Pendaftaran penggembira, tamu undangan, panitia & Tasykil LHK, e-tiket, name tag, dan data untuk admin")
public class Muktamar13Controller {

    private static final String PUBLIK = "/api/v1/publik/muktamar13";
    private static final String ADMIN = "/api/v1/muktamar13";
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final PendaftaranMuktamar13Service pendaftaran;
    private final KelompokMuktamar13Service kelompok;
    private final PanitiaMuktamar13Service panitia;
    private final TasykilLhkMuktamar13Service tasykil;
    private final PesertaMuktamar13Service peserta;
    private final StatusMuktamar13 statusMuktamar;

    // ------------------------------------------------------------------ publik

    @GetMapping(PUBLIK + "/status")
    @Operation(summary = "Status pendaftaran Muktamar XIII (ditutup setelah muktamar usai)")
    public ResponseEntity<BaseResponse<StatusMuktamar13.Status>> status() {
        long start = System.nanoTime();
        return ok(start, "Status Muktamar XIII.", statusMuktamar.status());
    }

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
        statusMuktamar.pastikanBuka();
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
        statusMuktamar.pastikanBuka();
        var req = new Muktamar13Dto.DaftarUndangan(kategori, npaNiat, namaLengkap, delegasi, noHp, email, captcha, situs);
        return dibuat(start, pendaftaran.daftarUndangan(req, PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/tiket/{kode}")
    @Operation(summary = "E-tiket penggembira/undangan & tautan check-in")
    public ResponseEntity<BaseResponse<Muktamar13Dto.Tiket>> tiket(@PathVariable String kode, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "E-tiket.", pendaftaran.tiket(kode, PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/tiket/{kode}/kartu")
    @Operation(summary = "Name tag PDF dari halaman e-tiket (panitia, peserta, peninjau)")
    public ResponseEntity<byte[]> kartu(@PathVariable String kode, HttpServletRequest http) {
        String k = TiketMuktamar13.rapikan(kode);
        String ip = PendaftaranPublikController.ip(http);
        boolean utusan = k != null && (k.startsWith(TiketMuktamar13.PESERTA) || k.startsWith(TiketMuktamar13.PENINJAU));
        return unduh(utusan ? peserta.kartu(k, ip) : panitia.kartu(kode, ip), true);
    }

    @GetMapping(PUBLIK + "/panitia")
    @Operation(summary = "Info pendaftaran panitia & daftar bagian")
    public ResponseEntity<BaseResponse<Muktamar13Dto.InfoPanitia>> infoPanitia(HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Info panitia.", panitia.info(PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/panitia/anggota/{npa}")
    @Operation(summary = "Cek NPA calon panitia (kontak disamarkan)")
    public ResponseEntity<BaseResponse<Muktamar13Dto.CekAnggota>> cekAnggotaPanitia(@PathVariable String npa, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Anggota ditemukan.", panitia.cekAnggota(npa, PendaftaranPublikController.ip(http)));
    }

    @PostMapping(value = PUBLIK + "/panitia", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE})
    @Operation(summary = "Daftar panitia (Pemudi lewat NPA / Non-Pemudi dengan foto)")
    public ResponseEntity<BaseResponse<Muktamar13Dto.Hasil>> daftarPanitia(@RequestParam(required = false) String kategori,
                                                                           @RequestParam(required = false) String bagian,
                                                                           @RequestParam(required = false) String npa,
                                                                           @RequestParam(required = false) String namaLengkap,
                                                                           @RequestParam(required = false) String npaNiat,
                                                                           @RequestParam(required = false) String noHp,
                                                                           @RequestParam(required = false) String email,
                                                                           @RequestParam(required = false) MultipartFile foto,
                                                                           @RequestParam(required = false) String captcha,
                                                                           @RequestParam(required = false) String situs,
                                                                           HttpServletRequest http) throws IOException {
        long start = System.nanoTime();
        statusMuktamar.pastikanBuka();
        var req = new Muktamar13Dto.DaftarPanitia(kategori, bagian, npa, namaLengkap, npaNiat, noHp, email, captcha, situs);
        byte[] isi = foto == null || foto.isEmpty() ? null : foto.getBytes();
        return dibuat(start, panitia.daftar(req, isi, PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/tasykil-lhk")
    @Operation(summary = "Info pendaftaran Tasykil LHK, daftar LHK & sisa kuota")
    public ResponseEntity<BaseResponse<Muktamar13Dto.InfoTasykil>> infoTasykil(HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Info Tasykil LHK.", tasykil.info(PendaftaranPublikController.ip(http)));
    }

    @GetMapping(PUBLIK + "/tasykil-lhk/anggota/{npa}")
    @Operation(summary = "Cek NPA calon Tasykil LHK (tanpa kontak)")
    public ResponseEntity<BaseResponse<Muktamar13Dto.CekAnggota>> cekAnggotaTasykil(@PathVariable String npa, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Anggota ditemukan.", tasykil.cekAnggota(npa, PendaftaranPublikController.ip(http)));
    }

    @PostMapping(value = PUBLIK + "/tasykil-lhk", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE})
    @Operation(summary = "Daftar Tasykil LHK (anggota/alumni Pemudi)")
    public ResponseEntity<BaseResponse<Muktamar13Dto.Hasil>> daftarTasykil(@RequestParam(required = false) String kategori,
                                                                           @RequestParam(required = false) String npa,
                                                                           @RequestParam(required = false) String namaLengkap,
                                                                           @RequestParam(required = false) String namaLhk,
                                                                           @RequestParam(required = false) String amanah,
                                                                           @RequestParam(required = false) String noHp,
                                                                           @RequestParam(required = false) String email,
                                                                           @RequestParam(required = false) String captcha,
                                                                           @RequestParam(required = false) String situs,
                                                                           HttpServletRequest http) {
        long start = System.nanoTime();
        statusMuktamar.pastikanBuka();
        var req = new Muktamar13Dto.DaftarTasykil(kategori, npa, namaLengkap, namaLhk, amanah, noHp, email, captcha, situs);
        return dibuat(start, tasykil.daftar(req, PendaftaranPublikController.ip(http)));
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

    @GetMapping(ADMIN + "/panitia")
    @Operation(summary = "Daftar panitia")
    public ResponseEntity<BaseResponse<List<Muktamar13Dto.Panitia>>> panitia(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Success", panitia.daftarAdmin(jwt));
    }

    @GetMapping(ADMIN + "/panitia/ekspor")
    @Operation(summary = "Ekspor panitia (xlsx); filter bagian & hadir (sudah/belum)")
    public ResponseEntity<byte[]> eksporPanitia(@RequestParam(required = false) String bagian, @RequestParam(required = false) String hadir,
                                                @AuthenticationPrincipal Jwt jwt) {
        return berkas("panitia-muktamar13", panitia.ekspor(jwt, bagian, hadir));
    }

    @GetMapping(ADMIN + "/panitia/name-tag")
    @Operation(summary = "Name tag semua panitia (PDF; lebih dari 25 orang = ZIP)")
    public ResponseEntity<byte[]> nameTagSemua(@RequestParam(required = false) String bagian, @RequestParam(required = false) String hadir,
                                               @AuthenticationPrincipal Jwt jwt) {
        return unduh(panitia.nameTagSemua(jwt, bagian, hadir), false);
    }

    @GetMapping(ADMIN + "/panitia/{id}/name-tag")
    @Operation(summary = "Name tag satu panitia (PDF)")
    public ResponseEntity<byte[]> nameTag(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        return unduh(panitia.nameTag(jwt, id), false);
    }

    @DeleteMapping(ADMIN + "/panitia/{id}")
    @Operation(summary = "Hapus panitia (foto Non-Pemudi ikut dihapus)")
    public ResponseEntity<BaseResponse<Void>> hapusPanitia(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        panitia.hapus(jwt, id);
        return ok(start, "Data panitia berhasil dihapus.", null);
    }

    @GetMapping(ADMIN + "/tasykil-lhk")
    @Operation(summary = "Daftar Tasykil LHK")
    public ResponseEntity<BaseResponse<List<Muktamar13Dto.TasykilLhk>>> tasykilLhk(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Success", tasykil.daftarAdmin(jwt));
    }

    @GetMapping(ADMIN + "/tasykil-lhk/ekspor")
    @Operation(summary = "Ekspor Tasykil LHK (xlsx); filter kategori & LHK")
    public ResponseEntity<byte[]> eksporTasykil(@RequestParam(required = false) String kategori, @RequestParam(required = false) String lhk,
                                                @AuthenticationPrincipal Jwt jwt) {
        return berkas("tasykil-lhk-muktamar13", tasykil.ekspor(jwt, kategori, lhk));
    }

    @DeleteMapping(ADMIN + "/tasykil-lhk/{id}")
    @Operation(summary = "Hapus Tasykil LHK")
    public ResponseEntity<BaseResponse<Void>> hapusTasykil(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        tasykil.hapus(jwt, id);
        return ok(start, "Data Tasykil LHK berhasil dihapus.", null);
    }

    static ResponseEntity<byte[]> unduh(BerkasS3.Unduhan u, boolean inline) {
        ContentDisposition cd = (inline ? ContentDisposition.inline() : ContentDisposition.attachment()).filename(u.nama()).build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(u.tipe())).header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).body(u.isi());
    }

    static ResponseEntity<byte[]> berkas(String awalan, byte[] isi) {
        String nama = awalan + "-" + LocalDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".xlsx";
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(XLSX))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nama).build().toString()).body(isi);
    }

    static <T> ResponseEntity<BaseResponse<T>> dibuat(long start, T data) {
        String pesan = data instanceof Muktamar13Dto.Hasil h ? h.pesan() : "Created";
        return ResponseEntity.status(HttpStatus.CREATED).body(ResponseBuilder.buildResponse(HttpStatus.CREATED, lama(start), pesan, data));
    }

    static <T> ResponseEntity<BaseResponse<T>> ok(long start, String pesan, T data) {
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, lama(start), pesan, data));
    }

    private static long lama(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}

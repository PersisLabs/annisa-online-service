package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.dto.muktamar13.PesertaMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.service.muktamar13.KuotaMuktamar13Service;
import id.or.persis.pemudi.annisaservice.service.muktamar13.PesertaMuktamar13Service;
import id.or.persis.pemudi.annisaservice.service.muktamar13.StatusMuktamar13;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static id.or.persis.pemudi.annisaservice.controller.Muktamar13Controller.berkas;
import static id.or.persis.pemudi.annisaservice.controller.Muktamar13Controller.dibuat;
import static id.or.persis.pemudi.annisaservice.controller.Muktamar13Controller.ok;
import static id.or.persis.pemudi.annisaservice.controller.Muktamar13Controller.unduh;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 10.25
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Muktamar XIII Peserta & Peninjau", description = "Pendaftaran utusan, tambah oleh admin wilayah, kuota utusan, name tag, dan pergantian")
public class Muktamar13PesertaController {

    private static final String DASAR = "/api/v1/muktamar13";
    private static final String STATUS = DASAR + "/{status:peserta|peninjau}";

    private final PesertaMuktamar13Service peserta;
    private final KuotaMuktamar13Service kuota;
    private final StatusMuktamar13 statusMuktamar;

    // ------------------------------------------------------------------ pendaftaran diri

    @GetMapping(STATUS + "/saya")
    @Operation(summary = "Halaman pendaftaran diri: status, pilihan komisi & utusan beserta sisa kuotanya")
    public ResponseEntity<BaseResponse<PesertaMuktamar13Dto.Halaman>> saya(@PathVariable String status, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Pendaftaran " + status + ".", peserta.halaman(jwt, status));
    }

    @PostMapping(STATUS + "/saya")
    @Operation(summary = "Daftar diri sebagai peserta/peninjau (bukan akun admin)")
    public ResponseEntity<BaseResponse<Muktamar13Dto.Hasil>> daftar(@PathVariable String status, @RequestBody PesertaMuktamar13Dto.Daftar req,
                                                                    @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        statusMuktamar.pastikanBuka();
        return dibuat(start, peserta.daftarDiri(jwt, status, req));
    }

    @PutMapping(STATUS + "/saya/komisi")
    @Operation(summary = "Ganti komisi pendaftaran sendiri")
    public ResponseEntity<BaseResponse<Muktamar13Dto.Hasil>> ubahKomisi(@PathVariable String status, @RequestBody PesertaMuktamar13Dto.UbahKomisi req,
                                                                        @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        statusMuktamar.pastikanBuka();
        Muktamar13Dto.Hasil h = peserta.ubahKomisi(jwt, status, req);
        return ok(start, h.pesan(), h);
    }

    // ------------------------------------------------------------------ tambah oleh admin wilayah

    @GetMapping(STATUS + "/anggota")
    @Operation(summary = "Cari anggota (nama / NPA, minimal 3 karakter) dalam cakupan wilayah admin")
    public ResponseEntity<BaseResponse<List<PesertaMuktamar13Dto.Calon>>> cari(@PathVariable String status, @RequestParam(required = false) String q,
                                                                               @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Hasil pencarian anggota.", peserta.cari(jwt, status, q));
    }

    @PostMapping(STATUS + "/tambah")
    @Operation(summary = "Daftarkan banyak anggota sekaligus (maks. 200) sesuai kuota utusan")
    public ResponseEntity<BaseResponse<PesertaMuktamar13Dto.HasilTambah>> tambah(@PathVariable String status, @RequestBody PesertaMuktamar13Dto.Tambah req,
                                                                                 @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        PesertaMuktamar13Dto.HasilTambah h = peserta.tambah(jwt, status, req);
        return ok(start, h.pesan(), h);
    }

    // ------------------------------------------------------------------ data admin

    @GetMapping(DASAR + "/utusan")
    @Operation(summary = "Daftar peserta/peninjau (status: peserta, peninjau, semua)")
    public ResponseEntity<BaseResponse<List<PesertaMuktamar13Dto.Utusan>>> daftarAdmin(@RequestParam(required = false) String status,
                                                                                       @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Daftar utusan.", peserta.daftarAdmin(jwt, status));
    }

    @GetMapping(DASAR + "/utusan/ekspor")
    @Operation(summary = "Ekspor Excel peserta/peninjau")
    public ResponseEntity<byte[]> ekspor(@RequestParam(required = false) String status, @RequestParam(required = false) String komisi,
                                         @AuthenticationPrincipal Jwt jwt) {
        return berkas("utusan-muktamar13", peserta.ekspor(jwt, status, komisi));
    }

    @GetMapping(DASAR + "/utusan/name-tag")
    @Operation(summary = "Name tag semua peserta/peninjau (PDF; lebih dari 25 orang = ZIP)")
    public ResponseEntity<byte[]> nameTagSemua(@RequestParam(required = false) String status, @RequestParam(required = false) String komisi,
                                               @AuthenticationPrincipal Jwt jwt) {
        return unduh(peserta.nameTagSemua(jwt, status, komisi), false);
    }

    @GetMapping(DASAR + "/utusan/{id}/name-tag")
    @Operation(summary = "Name tag satu peserta/peninjau (PDF)")
    public ResponseEntity<byte[]> nameTag(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        return unduh(peserta.nameTag(jwt, id), false);
    }

    @PostMapping(DASAR + "/utusan/{id}/kirim-name-tag")
    @Operation(summary = "Kirim ulang name tag ke email satu peserta/peninjau")
    public ResponseEntity<BaseResponse<Void>> kirimNameTag(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, peserta.kirimNameTag(jwt, id), null);
    }

    @PostMapping(DASAR + "/utusan/kirim-name-tag")
    @Operation(summary = "Kirim ulang name tag ke semua yang beremail (sesuai filter), di latar belakang")
    public ResponseEntity<BaseResponse<PesertaMuktamar13Dto.Jumlah>> kirimNameTagSemua(@RequestParam(required = false) String status,
                                                                                      @RequestParam(required = false) String komisi,
                                                                                      @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        PesertaMuktamar13Dto.Jumlah j = peserta.kirimNameTagSemua(jwt, status, komisi);
        return ok(start, j.pesan(), j);
    }

    @PostMapping(DASAR + "/utusan/pengingat-foto")
    @Operation(summary = "Email pengingat foto profil untuk yang fotonya belum ada / terlalu kecil (sesuai filter)")
    public ResponseEntity<BaseResponse<PesertaMuktamar13Dto.Jumlah>> pengingatFoto(@RequestParam(required = false) String status,
                                                                                  @RequestParam(required = false) String komisi,
                                                                                  @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        PesertaMuktamar13Dto.Jumlah j = peserta.pengingatFoto(jwt, status, komisi);
        return ok(start, j.pesan(), j);
    }

    @DeleteMapping(DASAR + "/utusan/{id}")
    @Operation(summary = "Hapus peserta/peninjau")
    public ResponseEntity<BaseResponse<Void>> hapus(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        peserta.hapus(jwt, id);
        return ok(start, "Data peserta berhasil dihapus.", null);
    }

    @GetMapping(DASAR + "/utusan/{id}/pengganti")
    @Operation(summary = "Cek calon pengganti (NPA) untuk slot utusan")
    public ResponseEntity<BaseResponse<PesertaMuktamar13Dto.Pengganti>> cekPengganti(@PathVariable long id, @RequestParam(required = false) String npa,
                                                                                     @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Calon pengganti.", peserta.cekPengganti(jwt, id, npa));
    }

    @PostMapping(DASAR + "/utusan/{id}/ganti")
    @Operation(summary = "Ganti utusan: riwayat disimpan, tiket baru diterbitkan & dikirim ke pengganti")
    public ResponseEntity<BaseResponse<Void>> ganti(@PathVariable long id, @RequestBody PesertaMuktamar13Dto.Ganti req, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, peserta.ganti(jwt, id, req), null);
    }

    // ------------------------------------------------------------------ kuota

    @GetMapping(DASAR + "/kuota")
    @Operation(summary = "Tabel kuota utusan (LHK, PW, PD, PC) beserta jumlah terpakai")
    public ResponseEntity<BaseResponse<PesertaMuktamar13Dto.HalamanKuota>> kuota(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Kuota utusan.", kuota.halaman(jwt));
    }

    @PutMapping(DASAR + "/kuota")
    @Operation(summary = "Ubah kuota utusan (superadmin / admin PP)")
    public ResponseEntity<BaseResponse<PesertaMuktamar13Dto.Jumlah>> ubahKuota(@RequestBody PesertaMuktamar13Dto.UbahKuota req,
                                                                              @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        PesertaMuktamar13Dto.Jumlah j = kuota.ubah(jwt, req);
        return ok(start, j.pesan(), j);
    }
}

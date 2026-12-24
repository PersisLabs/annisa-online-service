package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.AcaraMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.service.muktamar13.CheckinMuktamar13Service;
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
import static id.or.persis.pemudi.annisaservice.controller.Muktamar13Controller.ok;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 10.54
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Muktamar XIII Acara & Check-in", description = "Acara (pleno, sidang komisi, pemilihan), check-in kehadiran umum & per acara, rekap dan ekspor")
public class Muktamar13AcaraController {

    private static final String DASAR = "/api/v1/muktamar13";

    private final CheckinMuktamar13Service checkin;

    // ------------------------------------------------------------------ acara

    @GetMapping(DASAR + "/acara")
    @Operation(summary = "Daftar acara beserta rekap kehadiran")
    public ResponseEntity<BaseResponse<AcaraMuktamar13Dto.HalamanAcara>> acara(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Daftar acara.", checkin.halamanAcara(jwt));
    }

    @PostMapping(DASAR + "/acara")
    @Operation(summary = "Tambah acara (waktuMulai: yyyy-MM-ddTHH:mm WIB)")
    public ResponseEntity<BaseResponse<AcaraMuktamar13Dto.Acara>> tambahAcara(@RequestBody AcaraMuktamar13Dto.SimpanAcara req, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        AcaraMuktamar13Dto.Acara a = checkin.simpanAcara(jwt, null, req);
        return ok(start, "Acara \"" + a.nama() + "\" ditambahkan.", a);
    }

    @PutMapping(DASAR + "/acara/{id}")
    @Operation(summary = "Ubah acara")
    public ResponseEntity<BaseResponse<AcaraMuktamar13Dto.Acara>> ubahAcara(@PathVariable long id, @RequestBody AcaraMuktamar13Dto.SimpanAcara req,
                                                                           @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        AcaraMuktamar13Dto.Acara a = checkin.simpanAcara(jwt, id, req);
        return ok(start, "Acara \"" + a.nama() + "\" diperbarui.", a);
    }

    @PostMapping(DASAR + "/acara/{id}/aktif")
    @Operation(summary = "Aktifkan / nonaktifkan acara")
    public ResponseEntity<BaseResponse<Void>> aktif(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, checkin.aktif(jwt, id), null);
    }

    @DeleteMapping(DASAR + "/acara/{id}")
    @Operation(summary = "Hapus acara yang belum punya data kehadiran")
    public ResponseEntity<BaseResponse<Void>> hapus(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, checkin.hapusAcara(jwt, id), null);
    }

    @GetMapping(DASAR + "/acara/{id}/ekspor")
    @Operation(summary = "Ekspor Excel kehadiran satu acara")
    public ResponseEntity<byte[]> eksporAcara(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        return berkas("kehadiran-muktamar13-acara-" + id, checkin.eksporAcara(jwt, id));
    }

    // ------------------------------------------------------------------ check-in

    @GetMapping(DASAR + "/checkin")
    @Operation(summary = "Halaman check-in: acara aktif, acara terpilih, dan rekap kehadiran")
    public ResponseEntity<BaseResponse<AcaraMuktamar13Dto.HalamanCheckin>> halaman(@RequestParam(required = false) Long acara, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Check-in.", checkin.halamanCheckin(jwt, acara));
    }

    @GetMapping(DASAR + "/checkin/data")
    @Operation(summary = "Daftar yang sudah (status kosong) / belum (status=belum) check-in")
    public ResponseEntity<BaseResponse<List<AcaraMuktamar13Dto.Baris>>> data(@RequestParam(required = false) Long acara,
                                                                            @RequestParam(required = false) String status, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Data check-in.", checkin.data(jwt, acara, "belum".equals(status)));
    }

    @GetMapping(DASAR + "/checkin/ekspor")
    @Operation(summary = "Ekspor Excel check-in (umum / per acara / belum check-in)")
    public ResponseEntity<byte[]> ekspor(@RequestParam(required = false) Long acara, @RequestParam(required = false) String status,
                                         @AuthenticationPrincipal Jwt jwt) {
        boolean belum = "belum".equals(status);
        return berkas((belum ? "belum-checkin" : "checkin") + "-muktamar13", checkin.ekspor(jwt, acara, belum));
    }

    @PostMapping(DASAR + "/checkin")
    @Operation(summary = "Check-in dengan kode tiket atau NPA (acaraId opsional)")
    public ResponseEntity<BaseResponse<AcaraMuktamar13Dto.HasilCheckin>> checkin(@RequestBody AcaraMuktamar13Dto.Checkin req, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, "Check-in diproses.", checkin.checkin(jwt, req));
    }
}

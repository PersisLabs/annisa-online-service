package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.auth.AkunPublikDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.service.auth.AkunPublikService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static id.or.persis.pemudi.annisaservice.controller.Muktamar13Controller.ok;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 19.23
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Akun Publik", description = "Daftar akun anggota, aktivasi, dan lupa kata sandi")
public class AkunPublikController {

    private static final String DASAR = "/api/v1/publik/akun";

    private final AkunPublikService akun;

    @PostMapping(DASAR + "/cek-npa")
    @Operation(summary = "Cek NPA sebelum daftar akun (nama + email tersamar)")
    public ResponseEntity<BaseResponse<AkunPublikDto.Anggota>> cekNpa(@RequestBody AkunPublikDto.CekNpa req, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Anggota ditemukan.", akun.cekNpa(req == null ? null : req.npa(), PendaftaranPublikController.ip(http)));
    }

    @PostMapping(DASAR + "/daftar")
    @Operation(summary = "Daftar akun; tautan aktivasi dikirim ke email data anggota")
    public ResponseEntity<BaseResponse<AkunPublikDto.Pesan>> daftar(@RequestBody AkunPublikDto.Daftar req, HttpServletRequest http) {
        long start = System.nanoTime();
        AkunPublikDto.Pesan p = akun.daftar(req, PendaftaranPublikController.ip(http));
        return ResponseEntity.status(HttpStatus.CREATED).body(ok(start, p.pesan(), p).getBody());
    }

    @PostMapping(DASAR + "/aktivasi")
    @Operation(summary = "Aktivasi akun dengan token dari email")
    public ResponseEntity<BaseResponse<AkunPublikDto.Akun>> aktivasi(@RequestBody AkunPublikDto.Token req, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Alhamdulillah, akun ukhti telah aktif. Silakan masuk.", akun.aktivasi(req == null ? null : req.token(), PendaftaranPublikController.ip(http)));
    }

    @PostMapping(DASAR + "/lupa-password")
    @Operation(summary = "Minta tautan reset kata sandi (NPA atau email); jawaban selalu sama")
    public ResponseEntity<BaseResponse<AkunPublikDto.Pesan>> lupa(@RequestBody AkunPublikDto.Lupa req, HttpServletRequest http) {
        long start = System.nanoTime();
        AkunPublikDto.Pesan p = akun.lupa(req, PendaftaranPublikController.ip(http));
        return ok(start, p.pesan(), p);
    }

    @GetMapping(DASAR + "/reset-password/{token}")
    @Operation(summary = "Cek tautan reset kata sandi")
    public ResponseEntity<BaseResponse<AkunPublikDto.Akun>> cekReset(@PathVariable String token, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, "Tautan berlaku.", akun.cekReset(token, PendaftaranPublikController.ip(http)));
    }

    @PostMapping(DASAR + "/reset-password")
    @Operation(summary = "Simpan kata sandi baru dengan token reset")
    public ResponseEntity<BaseResponse<AkunPublikDto.Pesan>> reset(@RequestBody AkunPublikDto.Reset req, HttpServletRequest http) {
        long start = System.nanoTime();
        AkunPublikDto.Pesan p = akun.reset(req, PendaftaranPublikController.ip(http));
        return ok(start, p.pesan(), p);
    }
}

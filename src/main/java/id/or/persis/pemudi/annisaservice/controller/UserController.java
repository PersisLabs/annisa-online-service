package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.pengaturan.AksesRequest;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.UserDto;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.UserUbahRequest;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.pengaturan.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.23
 */
/** Akun login anggota; butuh permission {@code users.*} dan dibatasi cakupan wilayah. */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "User", description = "Akun login & role-user")
public class UserController {

    private final UserService service;

    @GetMapping
    @Operation(summary = "Daftar akun dalam cakupan")
    public ResponseEntity<BaseResponse<List<UserDto>>> daftar(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        List<UserDto> data = service.daftar(jwt);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ubah email login dan/atau kata sandi")
    public ResponseEntity<BaseResponse<UserDto>> ubah(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                                      @Valid @RequestBody UserUbahRequest req) {
        long start = System.nanoTime();
        UserDto data = service.ubah(jwt, id, req);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Akun diperbarui.", data));
    }

    @PutMapping("/{id}/akses")
    @Operation(summary = "Atur role dan status aktif akun")
    public ResponseEntity<BaseResponse<UserDto>> akses(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                                       @Valid @RequestBody AksesRequest req) {
        long start = System.nanoTime();
        UserDto data = service.aturAkses(jwt, id, req);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Hak akses diperbarui.", data));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus akun login (data anggota tetap)")
    public ResponseEntity<BaseResponse<Void>> hapus(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        long start = System.nanoTime();
        service.hapus(jwt, id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Akun dihapus.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

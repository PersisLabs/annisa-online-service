package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.pengaturan.ModulPermission;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.PermissionRequest;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.RoleDto;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.RoleRequest;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.pengaturan.KatalogPermission;
import id.or.persis.pemudi.annisaservice.service.pengaturan.RoleService;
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
import org.springframework.web.bind.annotation.PostMapping;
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
/** Role & permission; butuh permission {@code role.*} / {@code permission.update}. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Role & Permission", description = "Pengaturan role dan permission")
public class RoleController {

    private final RoleService service;

    @GetMapping("/permissions")
    @Operation(summary = "Katalog modul & aksi permission")
    public ResponseEntity<BaseResponse<List<ModulPermission>>> katalog() {
        return ResponseEntity.ok(resp(HttpStatus.OK, System.nanoTime(), "Success", KatalogPermission.MODUL));
    }

    @GetMapping("/roles")
    @Operation(summary = "Daftar role beserta permission dan jumlah user")
    public ResponseEntity<BaseResponse<List<RoleDto>>> daftar(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        List<RoleDto> data = service.daftar(jwt);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", data));
    }

    @PostMapping("/roles")
    @Operation(summary = "Tambah role")
    public ResponseEntity<BaseResponse<RoleDto>> tambah(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RoleRequest req) {
        long start = System.nanoTime();
        RoleDto data = service.tambah(jwt, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp(HttpStatus.CREATED, start, "Role ditambahkan.", data));
    }

    @PutMapping("/roles/{id}")
    @Operation(summary = "Ubah role")
    public ResponseEntity<BaseResponse<RoleDto>> ubah(@AuthenticationPrincipal Jwt jwt, @PathVariable int id,
                                                      @Valid @RequestBody RoleRequest req) {
        long start = System.nanoTime();
        RoleDto data = service.ubah(jwt, id, req);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Role diperbarui.", data));
    }

    @DeleteMapping("/roles/{id}")
    @Operation(summary = "Hapus role yang tidak dipakai user")
    public ResponseEntity<BaseResponse<Void>> hapus(@AuthenticationPrincipal Jwt jwt, @PathVariable int id) {
        long start = System.nanoTime();
        service.hapus(jwt, id);
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Role dihapus.", null));
    }

    @PutMapping("/roles/{id}/permissions")
    @Operation(summary = "Ganti seluruh permission role")
    public ResponseEntity<BaseResponse<RoleDto>> permission(@AuthenticationPrincipal Jwt jwt, @PathVariable int id,
                                                            @Valid @RequestBody PermissionRequest req) {
        long start = System.nanoTime();
        RoleDto data = service.aturPermission(jwt, id, req.permissions());
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Permission diperbarui.", data));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}

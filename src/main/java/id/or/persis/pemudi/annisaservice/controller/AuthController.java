package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.auth.ChangePasswordRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.GoogleLoginRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.LoginRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.LoginResponse;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.auth.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API Controller for Authentication
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 09/10/25
 * Time: 15.45
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Authentication", description = "Authentication API - Login and token management")
public class AuthController {

    private final AuthService authService;

    /**
     * Login endpoint
     *
     * @param loginRequest login credentials (NPA and password)
     * @return JWT token and user information
     */
    @PostMapping("/login")
    @Operation(
            summary = "User Login",
            description = "Authenticate user with NPA (Nomor Pokok Anggota) and password, returns JWT token"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Login successful",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LoginResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid credentials",
                    content = @Content(mediaType = "application/json")
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Bad request - Invalid input",
                    content = @Content(mediaType = "application/json")
            )
    })
    public ResponseEntity<BaseResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest loginRequest
    ) {
        log.info("Login attempt for NPA: {}", loginRequest.getNpa());

        final long start = System.nanoTime();
        LoginResponse response = authService.login(loginRequest);
        final long end = System.nanoTime();

        log.info("Login successful for NPA: {}", loginRequest.getNpa());

        BaseResponse<LoginResponse> baseResponse = ResponseBuilder.buildResponse(
                HttpStatus.OK,
                ((end - start) / 1000000),
                "Login successful",
                response
        );

        return ResponseEntity.ok(baseResponse);
    }

    @GetMapping("/google")
    @Operation(summary = "Konfigurasi login Google (Client ID; kosong = nonaktif)")
    public ResponseEntity<BaseResponse<java.util.Map<String, Object>>> googleConfig() {
        String id = authService.googleClientId();
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, 0, "Success",
                java.util.Map.of("aktif", !id.isEmpty(), "clientId", id)));
    }

    @PostMapping("/google")
    @Operation(summary = "Login dengan Google", description = "Verifikasi ID token Google; hanya email yang terdaftar yang bisa masuk.")
    public ResponseEntity<BaseResponse<LoginResponse>> loginGoogle(@Valid @RequestBody GoogleLoginRequest req) {
        final long start = System.nanoTime();
        LoginResponse response = authService.loginGoogle(req);
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000,
                "Login successful", response));
    }

    /**
     * Refresh token endpoint (optional - for future implementation)
     *
     * @param refreshToken refresh token
     * @return new JWT token
     */
    @GetMapping("/me")
    @Operation(summary = "Profil sesi",
            description = "NPA, nama, role, permission, dan cakupan wilayah user dari token yang dipakai")
    public ResponseEntity<BaseResponse<LoginResponse>> me(@AuthenticationPrincipal Jwt jwt) {
        final long start = System.nanoTime();
        LoginResponse response = authService.me(jwt.getSubject());
        return ResponseEntity.ok(ResponseBuilder.buildResponse(
                HttpStatus.OK, (System.nanoTime() - start) / 1000000, "Success", response));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Ganti kata sandi", description = "Mengganti kata sandi user yang sedang login")
    public ResponseEntity<BaseResponse<Void>> changePassword(@AuthenticationPrincipal Jwt jwt,
                                                             @Valid @RequestBody ChangePasswordRequest request) {
        final long start = System.nanoTime();
        authService.changePassword(jwt.getSubject(), request);
        return ResponseEntity.ok(ResponseBuilder.buildResponse(
                HttpStatus.OK, (System.nanoTime() - start) / 1000000, "Kata sandi berhasil diganti", null));
    }

    /*
    @PostMapping("/refresh")
    @Operation(
            summary = "Refresh Token",
            description = "Get a new JWT token using refresh token"
    )
    public ResponseEntity<BaseResponse<LoginResponse>> refreshToken(
            @RequestBody RefreshTokenRequest refreshToken
    ) {
        log.info("Token refresh request");
        LoginResponse response = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(ResponseBuilder.buildResponse(
                HttpStatus.OK, 0, "Token refreshed successfully", response
        ));
    }
    */
}

package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.dto.auth.LoginRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.LoginResponse;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.anggota.Login;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.user.LoginRepository;
import id.or.persis.pemudi.annisaservice.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

/**
 * Authentication Service
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 09/10/25
 * Time: 15.50
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final LoginRepository loginRepository;

    /**
     * Authenticate user and generate JWT token
     *
     * @param loginRequest login credentials
     * @return login response with JWT token
     */
    public LoginResponse login(LoginRequest loginRequest) {
        try {
            // Authenticate user
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getNpa(),
                            loginRequest.getPassword()
                    )
            );

            // Get user details
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();

            // Generate JWT token
            String token = jwtUtil.generateToken(userDetails);

            // Get user information from database
            Login login = loginRepository.findByAnggotaNpa(loginRequest.getNpa())
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.NOT_FOUND,
                            "USER_NOT_FOUND",
                            "User not found"
                    ));

            Anggota anggota = login.getAnggota();

            // Extract roles
            var roles = userDetails.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            // Build response
            return LoginResponse.builder()
                    .accessToken(token)
                    .tokenType("Bearer")
                    .expiresIn(jwtUtil.getExpirationTime())
                    .npa(anggota.getNpa())
                    .nama(anggota.getNama())
                    .email(anggota.getEmail())
                    .roles(roles)
                    .loginAt(LocalDateTime.now())
                    .build();

        } catch (BadCredentialsException e) {
            log.error("Invalid credentials for NPA: {}", loginRequest.getNpa());
            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS",
                    "Invalid NPA or password"
            );
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Login error for NPA: {}", loginRequest.getNpa(), e);
            throw new BusinessException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "LOGIN_ERROR",
                    "An error occurred during login: " + e.getMessage()
            );
        }
    }
}

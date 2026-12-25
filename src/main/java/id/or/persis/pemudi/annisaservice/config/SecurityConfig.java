package id.or.persis.pemudi.annisaservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** Body JSON 401/403 dengan bentuk yang sama seperti ApiError. */
    private static final String BODY = "{\"data\":null,\"errors\":[\"%s\"],\"message\":\"%s\",\"status\":\"%s\",\"statusCode\":%d}";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/",
                                "/v3/api-docs/**",
                                "/api-docs/**",
                                "/swagger-ui", "/swagger-ui/**", "/swagger-ui.html",
                                "/actuator/**",
                                "/api/v1/auth/login", "/api/v1/auth/google").permitAll()
                        // Master wilayah & PW/PD/PC dibaca publik untuk dropdown formulir pendaftaran.
                        .requestMatchers(HttpMethod.GET, "/api/v1/wilayah/**", "/api/v1/jamiyyah/**", "/api/v1/master/**").permitAll()
                        // Formulir publik (pendaftaran caang & pra ma'ruf); dilindungi reCAPTCHA, honeypot & batas per IP.
                        .requestMatchers("/api/v1/publik/**").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(tokenKecualiPublik())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint((req, res, ex) -> tulis(res, HttpStatus.UNAUTHORIZED,
                                "Sesi tidak valid atau sudah berakhir, silakan login kembali."))
                        .accessDeniedHandler((req, res, ex) -> tulis(res, HttpStatus.FORBIDDEN,
                                "Afwan, ukhti tidak memiliki akses untuk aksi ini.")))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) -> tulis(res, HttpStatus.UNAUTHORIZED,
                                "Silakan login terlebih dahulu."))
                        .accessDeniedHandler((req, res, e) -> tulis(res, HttpStatus.FORBIDDEN,
                                "Afwan, ukhti tidak memiliki akses untuk aksi ini.")));
        return http.build();
    }

    private static void tulis(jakarta.servlet.http.HttpServletResponse res, HttpStatus status, String pesan)
            throws java.io.IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write(BODY.formatted(pesan, status.getReasonPhrase(), status, status.value()));
    }

    /**
     * Klaim "permissions" (modul.aksi) menjadi authority apa adanya dan klaim "roles" menjadi ROLE_&lt;nama&gt;,
     * sehingga endpoint bisa memakai hasAuthority('anggota.read_pw') atau hasRole('superadmin').
     */
    /**
     * Endpoint publik tidak membaca token: token kedaluwarsa yang masih tersimpan di browser pengunjung
     * tidak boleh membuat formulir publik / dropdown wilayah gagal 401.
     */
    static BearerTokenResolver tokenKecualiPublik() {
        DefaultBearerTokenResolver bawaan = new DefaultBearerTokenResolver();
        return req -> {
            String path = req.getRequestURI().substring(req.getContextPath().length());
            boolean dropdown = "GET".equalsIgnoreCase(req.getMethod()) && (path.startsWith("/api/v1/wilayah/")
                    || path.startsWith("/api/v1/jamiyyah/") || path.startsWith("/api/v1/master/"));
            if (dropdown || path.startsWith("/api/v1/publik/") || path.equals("/api/v1/auth/login") || path.equals("/api/v1/auth/google")) {
                return null;
            }
            return bawaan.resolve(req);
        };
    }

    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
        return jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            daftar(jwt.getClaim("permissions")).forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));
            daftar(jwt.getClaim("roles")).forEach(r -> authorities.add(new SimpleGrantedAuthority("ROLE_" + r)));
            return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
        };
    }

    private static List<String> daftar(Object klaim) {
        if (klaim instanceof Collection<?> c) {
            return c.stream().map(String::valueOf).toList();
        }
        if (klaim instanceof String s && !s.isBlank()) {
            return Arrays.stream(s.split(",")).map(String::trim).toList();
        }
        return List.of();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:3000}") String allowedOrigins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(allowedOrigins.split(",")).map(String::trim)
                .filter(o -> !o.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public BCryptPasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${jwt.secret}") String secretString) {
        // Kunci yang sama dengan JwtUtil, dibaca dari environment variable JWT_SECRET.
        SecretKey secretKey = new SecretKeySpec(secretString.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(secretKey).build();
    }
}

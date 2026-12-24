package id.or.persis.pemudi.annisaservice.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * JWT Utility for token generation and validation
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 09/10/25
 * Time: 15.50
 */
@Component
public class JwtUtil {

    // Secret key for JWT signing: wajib dari environment variable JWT_SECRET (minimal 32 karakter), tidak pernah ditulis di kode.
    private final String secretKey;

    public JwtUtil(@Value("${jwt.secret}") String secretKey) {
        if (secretKey == null || secretKey.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET wajib di-set dan minimal 32 karakter");
        }
        this.secretKey = secretKey;
    }

    // Token validity: 1 hour (in milliseconds)
    private static final long JWT_TOKEN_VALIDITY = 60 * 60 * 1000;
    /** Masa berlaku token bila "Ingat saya di perangkat ini" dicentang. */
    private static final long JWT_TOKEN_VALIDITY_INGAT = 30L * 24 * 60 * 60 * 1000;

    /**
     * Generate secret key from string
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Extract username (NPA) from token
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extract expiration date from token
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Extract specific claim from token
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Extract all claims from token
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Check if token is expired
     */
    private Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Generate token for user
     */
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        // Add roles/authorities to claims
        String roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));
        claims.put("roles", roles);
        return createToken(claims, userDetails.getUsername());
    }

    /**
     * Token dengan subject NPA, klaim "roles" (nama role) dan "permissions" (modul.aksi).
     * SecurityConfig memetakan keduanya menjadi authority ROLE_&lt;role&gt; dan &lt;modul.aksi&gt;.
     */
    public String generateToken(String npa, List<String> roles, List<String> permissions) {
        return generateToken(npa, roles, permissions, false);
    }

    /** ingat = "Ingat saya di perangkat ini": token 30 hari, selain itu 1 jam. */
    public String generateToken(String npa, List<String> roles, List<String> permissions, boolean ingat) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", roles);
        claims.put("permissions", permissions);
        return createToken(claims, npa, ingat ? JWT_TOKEN_VALIDITY_INGAT : JWT_TOKEN_VALIDITY);
    }

    /**
     * Create JWT token with claims and subject
     */
    private String createToken(Map<String, Object> claims, String subject) {
        return createToken(claims, subject, JWT_TOKEN_VALIDITY);
    }

    private String createToken(Map<String, Object> claims, String subject, long masaBerlaku) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + masaBerlaku);

        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Validate token
     */
    public Boolean validateToken(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    /**
     * Get token expiration time in seconds
     */
    public Long getExpirationTime() {
        return JWT_TOKEN_VALIDITY / 1000;
    }

    public Long getExpirationTime(boolean ingat) {
        return (ingat ? JWT_TOKEN_VALIDITY_INGAT : JWT_TOKEN_VALIDITY) / 1000;
    }
}

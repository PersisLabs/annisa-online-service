package id.or.persis.pemudi.annisaservice.config;

/*
 * This class is commented out because we've consolidated the resource server functionality
 * into the SecurityConfig class for simplicity. This approach is more aligned with
 * Spring Boot 3.4.4's security model.
 */

/*
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;

@Configuration
public class ResourceServerConfig {
    private static final String RESOURCE_ID = "resource_id";

    @Bean
    public SecurityFilterChain resourceServerFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(req -> req
                .requestMatchers("/v1/api/auth/**").permitAll()
                .requestMatchers("/v1/api/**").authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {}))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())
                .accessDeniedHandler(new BearerTokenAccessDeniedHandler())
            )
            .csrf(csrf -> csrf.disable());

        return http.build();
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return new BearerTokenAccessDeniedHandler();
    }
}
*/

// Placeholder class for future implementation if needed
public class ResourceServerConfig {
    // This class functionality has been moved to SecurityConfig
}

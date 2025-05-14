package com.epam.storageservice.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class StorageServiceSecurityConfig {

	@Value("${AUTHORIZATION_SERVER_URL:http://localhost:9000}")
	private String issuerUri;
    
    private final SecurityExceptionHandler securityExceptionHandler;

    public StorageServiceSecurityConfig(SecurityExceptionHandler securityExceptionHandler) {
        this.securityExceptionHandler = securityExceptionHandler;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                                .requestMatchers(HttpMethod.GET, "/storages/**").hasAnyAuthority("ROLE_USER", "SCOPE_storage.read")
                                .requestMatchers(HttpMethod.POST, "/storages/**").hasAnyAuthority("ROLE_ADMIN", "SCOPE_storage.write")
                                .requestMatchers(HttpMethod.DELETE, "/storages/**").hasAnyAuthority("ROLE_ADMIN", "SCOPE_storage.write")
                                .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                )
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(securityExceptionHandler.authenticationEntryPoint())
                        .accessDeniedHandler(securityExceptionHandler.accessDeniedHandler()));

        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        return JwtDecoders.fromIssuerLocation(issuerUri);
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter converter = new JwtGrantedAuthoritiesConverter();
        converter.setAuthoritiesClaimName("roles");
        converter.setAuthorityPrefix("ROLE_");

        JwtGrantedAuthoritiesConverter scopesConverter = new JwtGrantedAuthoritiesConverter();
        scopesConverter.setAuthorityPrefix("SCOPE_");

        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(jwt -> {
            var authorities = converter.convert(jwt);
            var scopeAuthorities = scopesConverter.convert(jwt);
            authorities.addAll(scopeAuthorities);
            return authorities;
        });

        return jwtConverter;
    }
}

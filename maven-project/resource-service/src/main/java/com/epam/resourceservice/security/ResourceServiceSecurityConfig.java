package com.epam.resourceservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class ResourceServiceSecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    	http
	        .authorizeHttpRequests(authz -> authz
	            .requestMatchers("/resources/**").permitAll()  
	            .anyRequest().authenticated()     
	        )
	        .csrf(csrf -> csrf.disable())
	        .oauth2Login(oauth2 -> oauth2.disable())    
	        .formLogin(form -> form.disable())   
	        .httpBasic(basic -> basic.disable()); 
    	return http.build();
    }
}

package com.epam.gatewayservice.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SpringCloudConfig {

	@Bean
    RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route(r -> r.path("/resources/**")
                        .uri("lb://RESOURCE-SERVICE"))
                .route(r -> r.path("/songs/**")
                        .uri("lb://SONG-SERVICE"))
                .route(r -> r.path("/storages/**")
                        .uri("lb://STORAGE-SERVICE"))
                .route(r -> r.path("/s3/**")
                        .uri("http://localstack:4566"))
                .route(r -> r.path("/oauth2/token")
                        .uri("lb://AUTHORIZATION-SERVER"))
                .build();
    }
}

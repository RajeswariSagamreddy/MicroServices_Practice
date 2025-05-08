package com.epam.resourceservice;

import org.slf4j.MDC;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@EnableDiscoveryClient
public class ResourceServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ResourceServiceApplication.class, args);
	}
	
	@Bean
    RestTemplate restTemplate() {
		RestTemplate restTemplate = new RestTemplate();
	    restTemplate.getInterceptors().add((request, body, execution) -> {
	        String traceId = MDC.get("X-Trace-Id");
	        if (traceId != null) {
	            request.getHeaders().add("X-Trace-Id", traceId);
	        }
	        return execution.execute(request, body);
	    });
	    return restTemplate;
    }
}

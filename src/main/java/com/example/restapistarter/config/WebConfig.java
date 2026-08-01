package com.example.restapistarter.config;

import com.example.restapistarter.web.auth.TokenAuthInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;
    private final TokenAuthInterceptor tokenAuthInterceptor;
    private final DocumentationAccessInterceptor documentationAccessInterceptor;

    public WebConfig(
            @Value("${app.cors.allowed-origins}") String[] allowedOrigins,
            TokenAuthInterceptor tokenAuthInterceptor,
            DocumentationAccessInterceptor documentationAccessInterceptor) {
        this.allowedOrigins = allowedOrigins;
        this.tokenAuthInterceptor = tokenAuthInterceptor;
        this.documentationAccessInterceptor = documentationAccessInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("X-Trace-Id")
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenAuthInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/v1/auth/login");
        registry.addInterceptor(documentationAccessInterceptor)
                .addPathPatterns(
                        "/doc.html",
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/webjars/**",
                        "/swagger-resources/**",
                        "/v2/api-docs",
                        "/v3/api-docs/**");
    }
}

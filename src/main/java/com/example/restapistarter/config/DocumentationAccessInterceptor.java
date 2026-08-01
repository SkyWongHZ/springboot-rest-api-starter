package com.example.restapistarter.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class DocumentationAccessInterceptor implements HandlerInterceptor {

    private final boolean documentationEnabled;

    public DocumentationAccessInterceptor(
            @Value("${springfox.documentation.enabled:true}") boolean documentationEnabled) {
        this.documentationEnabled = documentationEnabled;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {
        if (documentationEnabled) {
            return true;
        }
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
        return false;
    }
}

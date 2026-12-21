package fr.bsf.passeport.presentation.error;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.webmvc.error.DefaultErrorAttributes;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;

import fr.bsf.passeport.application.exception.ErrorCode;

/**
 * Same common format for errors raised outside the controllers (filters, security...),
 * which Spring Boot answers through {@code /error}.
 */
@Component
public class ApiErrorAttributes extends DefaultErrorAttributes {

    @Override
    public Map<String, Object> getErrorAttributes(WebRequest webRequest, ErrorAttributeOptions options) {
        Map<String, Object> defaults = super.getErrorAttributes(webRequest, ErrorAttributeOptions.defaults());
        int status = defaults.get("status") instanceof Integer value ? value : 500;
        ErrorCode code = ApiExceptionHandler.codeFor(HttpStatusCode.valueOf(status));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now());
        body.put("status", status);
        body.put("code", code.name());
        body.put("message", code.defaultMessage());
        body.put("path", defaults.get("path"));
        return body;
    }
}
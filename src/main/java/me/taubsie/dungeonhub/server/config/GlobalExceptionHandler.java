package me.taubsie.dungeonhub.server.config;

import jakarta.servlet.http.HttpServletRequest;
import net.dungeonhub.exceptions.InvalidUpdateException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(InvalidUpdateException.class)
    public ResponseEntity<String> handleInvalidUpdate(InvalidUpdateException exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }

    /**
     * Returns the reason of a {@link ResponseStatusException} in the same JSON shape as the default
     * error response. This deliberately does not use server.error.include-message, which would
     * expose the messages of unexpected errors (e.g. 500s) as well.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException exception,
                                                                             HttpServletRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", new Date());
        body.put("status", exception.getStatusCode().value());

        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        body.put("error", status != null
                ? status.getReasonPhrase()
                : "Http Status " + exception.getStatusCode().value());

        if (exception.getReason() != null) {
            body.put("message", exception.getReason());
        }

        body.put("path", request.getRequestURI());

        return ResponseEntity.status(exception.getStatusCode()).body(body);
    }
}
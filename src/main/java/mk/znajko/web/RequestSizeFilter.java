package mk.znajko.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.znajko.i18n.Messages;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

/**
 * Ги одбива преголемите барања пред да се вчитаат во меморија. Најголемото дозволено барање е
 * профилна слика (најмногу 1 MB, околу 1,4 MB како base64).
 */
@Component
public class RequestSizeFilter extends OncePerRequestFilter {

    static final long MAX_BYTES = 2_000_000;

    private final Messages messages;
    private final ObjectMapper objectMapper;

    public RequestSizeFilter(Messages messages, ObjectMapper objectMapper) {
        this.messages = messages;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // тело без позната должина (chunked) не праќа ниту еден дел од апликацијата
        boolean unknownLength = request.getContentLengthLong() < 0
                && request.getHeader(HttpHeaders.TRANSFER_ENCODING) != null;
        if (unknownLength || request.getContentLengthLong() > MAX_BYTES) {
            response.setStatus(HttpStatus.PAYLOAD_TOO_LARGE.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            objectMapper.writeValue(response.getWriter(), Map.of("error", messages.get("error.tooLarge")));
            return;
        }
        chain.doFilter(request, response);
    }
}

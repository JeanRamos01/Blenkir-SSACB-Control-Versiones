package pe.edu.blenkir.ssacb.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTest {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void badCredentialsReturnUnauthorizedJson() {
        var response = handler.unauthorized(new BadCredentialsException("Bad credentials"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Credenciales inválidas.",
                ((Map<?, ?>) Objects.requireNonNull(response.getBody())).get("message"));
    }

    @Test
    void accessDeniedReturnsForbiddenJson() {
        var response = handler.forbidden(new AccessDeniedException("Denied"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("No tienes permisos para realizar esta operación.",
                ((Map<?, ?>) Objects.requireNonNull(response.getBody())).get("message"));
    }

    @Test
    void unexpectedExceptionReturnsInternalServerErrorJson() {
        var response = handler.internal(new IllegalStateException("Unexpected"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Ocurrió un error interno del servidor.",
                ((Map<?, ?>) Objects.requireNonNull(response.getBody())).get("message"));
    }
}

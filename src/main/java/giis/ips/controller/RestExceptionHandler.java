package giis.ips.controller;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DevToolsException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.WorkdayOverwriteException;
import giis.ips.domain.model.workday.WorkdayDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(annotations = RestController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RestExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    private final MessageSource messageSource;
    private final ErrorMessages errorMessages;

    public RestExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
        this.errorMessages = new ErrorMessages(messageSource);
    }

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException e, Locale locale) {
        return problem(HttpStatus.NOT_FOUND, errorMessages.of(e, locale));
    }

    @ExceptionHandler(WorkdayOverwriteException.class)
    public ProblemDetail handleWorkdayOverwrite(WorkdayOverwriteException e, Locale locale) {
        String detail = errorMessages.of(e.getKey(), locale,
                describe(e.getExisting(), locale), describe(e.getProposed(), locale));
        return problem(HttpStatus.CONFLICT, detail);
    }

    @ExceptionHandler(ApplicationException.class)
    public ProblemDetail handleApplication(ApplicationException e, Locale locale) {
        log.warn("Error de negocio (API): {}", e.getKey());
        return problem(HttpStatus.BAD_REQUEST, errorMessages.of(e, locale));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException e, Locale locale) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + messageSource.getMessage(err, locale))
                .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, detail);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException e, Locale locale) {
        return problem(HttpStatus.BAD_REQUEST,
                errorMessages.of("typeMismatch", locale, e.getName(), e.getValue()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException e, Locale locale) {
        log.debug("Cuerpo de la peticion no valido (API): {}", e.getMessage());
        return problem(HttpStatus.BAD_REQUEST, errorMessages.of("badRequest", locale, HttpStatus.BAD_REQUEST.value()));
    }

    @ExceptionHandler(DevToolsException.class)
    public ProblemDetail handleDevTools(DevToolsException e, Locale locale) {
        log.warn("Error en herramientas de desarrollo (API): {}", e.getKey());
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, errorMessages.of(e, locale));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ProblemDetail handleForbidden(ForbiddenException e, Locale locale) {
        log.warn("Acceso prohibido (API): {}", e.getKey());
        return problem(HttpStatus.FORBIDDEN, errorMessages.of(e, locale));
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception e, Locale locale) {
        if (e instanceof ErrorResponse errorResponse) {
            HttpStatusCode status = errorResponse.getStatusCode();
            log.debug("Peticion no valida (API) {}: {}", status.value(), e.getMessage());
            String mensaje = status.value() == 404
                    ? errorMessages.of("pageNotFound", locale)
                    : errorMessages.of("badRequest", locale, status.value());
            ProblemDetail body = errorResponse.getBody();
            body.setDetail(mensaje);
            return body;
        }
        log.error("Error inesperado (API)", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, errorMessages.of("unexpected", locale));
    }

    private String describe(WorkdayDto workday, Locale locale) {
        DateTimeFormatter date = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        String days = workday.activeDays().stream()
                .sorted()
                .map(day -> messageSource.getMessage("day.short." + day, null, locale))
                .collect(Collectors.joining(" "));
        return date.format(workday.contractStartDate()) + " - " + date.format(workday.contractEndDate())
                + ", " + messageSource.getMessage("workday." + workday.type(), null, locale)
                + ", " + workday.startHour() + ", " + days;
    }

    private ProblemDetail problem(HttpStatusCode status, String mensaje) {
        return ProblemDetail.forStatusAndDetail(status, mensaje);
    }
}
package giis.ips.controller;

import java.util.Locale;

import giis.ips.domain.exception.DevToolsException;
import giis.ips.domain.exception.ForbiddenException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindException;

import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {
	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private static final String VISTA_ERROR = "error";

	private final ErrorMessages errorMessages;

	public GlobalExceptionHandler(MessageSource messageSource) {
		this.errorMessages = new ErrorMessages(messageSource);
	}

	@ExceptionHandler(NotFoundException.class)
	public ModelAndView handleNotFound(NotFoundException e, Locale locale) {
		return errorView(HttpStatus.NOT_FOUND, errorMessages.of(e, locale));
	}

	@ExceptionHandler(ApplicationException.class)
	public ModelAndView handleApplication(ApplicationException e, Locale locale) {
		log.warn("Error de negocio: {}", e.getKey());
		return errorView(HttpStatus.BAD_REQUEST, errorMessages.of(e, locale));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ModelAndView handleTypeMismatch(MethodArgumentTypeMismatchException e, Locale locale) {
		return errorView(HttpStatus.BAD_REQUEST, errorMessages.of("typeMismatch", locale, e.getName(), e.getValue()));
	}

	@ExceptionHandler(DevToolsException.class)
	public ModelAndView handleDevTools(DevToolsException e, Locale locale) {
		log.warn("Error en herramientas de desarrollo: {}", e.getKey());
		return errorView(HttpStatus.INTERNAL_SERVER_ERROR, errorMessages.of(e, locale));
	}

	@ExceptionHandler(ForbiddenException.class)
	public ModelAndView handleForbidden(ForbiddenException e, Locale locale) {
		log.warn("Acceso prohibido: {}", e.getKey());
		return errorView(HttpStatus.FORBIDDEN, errorMessages.of(e, locale));
	}

	@ExceptionHandler(Exception.class)
	public ModelAndView handleOther(Exception e, Locale locale) {
		if (e instanceof ErrorResponse errorResponse) {
			HttpStatusCode status = errorResponse.getStatusCode();
			log.debug("Peticion no valida ({}): {}", status.value(), e.getMessage());
			String mensaje = status.value() == 404
					? errorMessages.of("pageNotFound", locale)
					: errorMessages.of("badRequest", locale, status.value());
			return errorView(status, mensaje);
		}
		log.error("Error inesperado", e);
		return errorView(HttpStatus.INTERNAL_SERVER_ERROR, errorMessages.of("unexpected", locale));
	}

	@ExceptionHandler(BindException.class)
	public ModelAndView handleBind(BindException e, Locale locale) {
		return errorView(HttpStatus.BAD_REQUEST, errorMessages.of(e.getAllErrors().get(0), locale));
	}


	private ModelAndView errorView(HttpStatusCode status, String mensaje) {
		ModelAndView mav = new ModelAndView(VISTA_ERROR, status);
		mav.addObject("mensaje", mensaje);
		return mav;
	}
}
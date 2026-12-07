package giis.ips.controller;

import java.util.Locale;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

/**
 * Pantalla de error para lo que falla fuera de los controladores, como una página que se rompe al dibujarse.
 * Sustituye al gestor de errores de Spring Boot, que según la cabecera Accept de la petición responde con un JSON:
 * si la página ya había fijado {@code text/html}, ese JSON no se puede escribir y la respuesta queda cortada.
 * Esta siempre devuelve la vista de error, sea cual sea lo que pida el cliente.
 */
@Controller
public class ErrorPageController implements ErrorController {
	private static final String VISTA_ERROR = "error";

	private final ErrorMessages errorMessages;

	public ErrorPageController(MessageSource messageSource) {
		this.errorMessages = new ErrorMessages(messageSource);
	}

	@RequestMapping("/error")
	public ModelAndView error(HttpServletRequest request, Locale locale) {
		int status = statusOf(request);
		String mensaje = switch (status) {
			case 404 -> errorMessages.of("pageNotFound", locale);
			case 400, 401, 403, 405, 406, 415 -> errorMessages.of("badRequest", locale, status);
			default -> errorMessages.of("unexpected", locale);
		};
		ModelAndView mav = new ModelAndView(VISTA_ERROR, HttpStatusCode.valueOf(status));
		mav.addObject("mensaje", mensaje);
		return mav;
	}

	/** El código con el que Tomcat redirigió a esta pantalla; 500 si no consta o no es un código HTTP. */
	private static int statusOf(HttpServletRequest request) {
		Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
		if (status instanceof Integer code && code >= 100 && code <= 599) {
			return code;
		}
		return HttpStatus.INTERNAL_SERVER_ERROR.value();
	}
}

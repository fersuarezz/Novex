package giis.ips.controller;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.Locale;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class ErrorPageControllerTest {

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		StaticMessageSource mensajes = new StaticMessageSource();
		mensajes.addMessage("error.unexpected", Locale.ENGLISH, "Error inesperado");
		mensajes.addMessage("error.pageNotFound", Locale.ENGLISH, "No existe la página");
		mensajes.addMessage("error.badRequest", Locale.ENGLISH, "Petición no válida ({0})");
		mvc = MockMvcBuilders.standaloneSetup(new ErrorPageController(mensajes))
				.setViewResolvers(new InternalResourceViewResolver("/WEB-INF/jsp/", ".jsp"))
				.build();
	}

	private MockHttpServletRequestBuilder errorCon(int codigo) {
		return get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, codigo);
	}

	@Test
	void unFalloInternoMuestraLaPantallaDeErrorConSuMensaje() throws Exception {
		mvc.perform(errorCon(500))
				.andExpect(status().isInternalServerError())
				.andExpect(view().name("error"))
				.andExpect(model().attribute("mensaje", "Error inesperado"));
	}

	@Test
	void siempreDevuelveLaPantallaAunqueElClienteNoPidaHtml() throws Exception {
		// Con Accept: */* o JSON, el gestor de Spring Boot devolvía un JSON que no se podía escribir tras una página HTML
		for (String accept : new String[]{"*/*", MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_HTML_VALUE}) {
			mvc.perform(errorCon(500).header(HttpHeaders.ACCEPT, accept))
					.andExpect(status().isInternalServerError())
					.andExpect(view().name("error"))
					.andExpect(model().attribute("mensaje", "Error inesperado"));
		}
	}

	@Test
	void unaPaginaQueNoExisteDiceQueNoExiste() throws Exception {
		mvc.perform(errorCon(404))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error"))
				.andExpect(model().attribute("mensaje", "No existe la página"));
	}

	@Test
	void unaPeticionNoValidaIndicaElCodigo() throws Exception {
		mvc.perform(errorCon(405))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(model().attribute("mensaje", "Petición no válida (405)"));
	}

	@Test
	void sinCodigoDeErrorSeTrataComoUnFalloInterno() throws Exception {
		mvc.perform(get("/error"))
				.andExpect(status().isInternalServerError())
				.andExpect(model().attribute("mensaje", "Error inesperado"));
	}
}

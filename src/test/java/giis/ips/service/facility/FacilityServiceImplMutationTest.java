package giis.ips.service.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.ticket.TicketDao;
import giis.ips.service.ticket.TicketService;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Casos límite y auditoría de {@link FacilityServiceImpl}, para completar {@link FacilityServiceImplTest}. */
@ExtendWith(MockitoExtension.class)
class FacilityServiceImplMutationTest {

    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.INDIVIDUAL);
    private static final FacilityTypeDto COLLECTIVE = new FacilityTypeDto("PADEL", BookType.COLLECTIVE);

    @Mock
    private AuditLog auditLog;
    @Mock
    private FacilityDao facilityDao;
    @Mock
    private TicketService ticketService;
    @Mock
    private UserDao userDao;
    @Mock
    private EmployeeDao employeeDao;
    @Mock
    private TicketDao ticketDao;

    private FacilityServiceImpl service;

    private final FacilityDto piscina = new FacilityDto(1, "Piscina Centro", POOL, 20, 1L);

    @BeforeEach
    void setUp() {
        ZoneId zona = ZoneId.systemDefault();
        Clock clock = Clock.fixed(LocalDateTime.of(2026, 10, 14, 9, 30).atZone(zona).toInstant(), zona);
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        service = new FacilityServiceImpl(facilityDao, userDao, employeeDao, ticketService, ticketDao, messageSource, clock, auditLog);
    }

    @Test
    void devuelveLosTiposYLaPiscinaTalCualLosDaElDao() throws ApplicationException {
        when(facilityDao.getAllTypes()).thenReturn(List.of(POOL, COLLECTIVE));
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        assertEquals(List.of(POOL, COLLECTIVE), service.getFacilityTypes());
        assertEquals(piscina, service.getPool(1));
    }

    @Test
    void crearUnTipoAceptaUnNombreDeCincuentaCaracteresYLoAudita() throws ApplicationException {
        String nombre = "X".repeat(50);
        FacilityTypeDto tipo = new FacilityTypeDto(nombre, BookType.COLLECTIVE, true);

        service.createFacilityType(tipo);

        verify(facilityDao).insertType(tipo);
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.FACILITY_TYPE_CREATED, null, AuditDetails.of(
                "name", nombre, "bookType", "COLLECTIVE", "allowsConcurrentCourses", true));
    }

    @Test
    void crearUnaInstalacionAceptaLosLimitesYLaAudita() throws ApplicationException {
        when(facilityDao.getAllTypes()).thenReturn(List.of(COLLECTIVE, new FacilityTypeDto("GYM", BookType.INDIVIDUAL)));
        // Nombre de 150 caracteres y aforo mínimo igual al mínimo permitido y al aforo
        String nombre = "x".repeat(150);
        NewFacilityDto limites = new NewFacilityDto(nombre, "PADEL", 2, 2);
        when(facilityDao.insert(limites)).thenReturn(9L);
        // Aforo de una sola persona
        NewFacilityDto unico = new NewFacilityDto("Cabina", "GYM", 1);
        when(facilityDao.insert(unico)).thenReturn(3L);

        assertEquals(9L, service.createFacility(limites));
        assertEquals(3L, service.createFacility(unico));

        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.FACILITY_CREATED, 9L, AuditDetails.of(
                "name", nombre, "type", "PADEL", "capacity", 2, "minCapacity", 2));
    }

    @Test
    void laMedicionRegistradaQuedaAuditadaConElUsuarioQueLaToma() throws ApplicationException {
        prepararMedicion();
        when(facilityDao.measurePoolLevels(any())).thenReturn(10L);

        service.registerMeasurement(1, 2, medicion("7.4", "1.2", "100", "40", "250"));

        verify(auditLog).record(AuditActor.user(2), AuditAction.POOL_MEASURED, 10L, AuditDetails.of(
                "facility", "Piscina Centro", "ph", new BigDecimal("7.4"), "freeChlorine", new BigDecimal("1.2"),
                "alcalinity", new BigDecimal("100"), "cyanuricAcid", new BigDecimal("40"),
                "calciumHardness", new BigDecimal("250")));
    }

    @Test
    void losValoresJustoEnElLimiteDeAceptacionNoAbrenIncidencia() throws ApplicationException {
        prepararMedicion();

        for (NewPoolMeasurementDto limite : List.of(
                medicion("6.0", "4.99", "40", "74.99", "50"),
                medicion("9.0", "0.01", "200", "0", "899"))) {
            assertEquals(Optional.empty(), service.registerMeasurement(1, 2, limite));
        }
        verify(ticketService, never()).report(anyLong(), any());
    }

    @Test
    void elCloroLibreEnSusLimitesYElAcidoCianuricoDeSetentaYCincoAbrenIncidencia() throws ApplicationException {
        prepararMedicion();

        for (NewPoolMeasurementDto limite : List.of(
                medicion("7.4", "0", "100", "40", "250"),
                medicion("7.4", "5.0", "100", "40", "250"),
                medicion("7.4", "1.2", "100", "75.0", "250"))) {
            assertTrue(service.registerMeasurement(1, 2, limite).isPresent());
        }
        verify(ticketService, times(3)).report(anyLong(), any());
    }

    @Test
    void losMaximosAdmitidosSeGuardanYUnPhDeCeroEsValido() throws ApplicationException {
        prepararMedicion();

        // pH 14 y niveles en su máximo: válidos; pH 0: válido (aunque abre incidencia)
        assertTrue(service.registerMeasurement(1, 2, medicion("14", "999.99", "9999.99", "9999.99", "9999.99")).isPresent());
        assertTrue(service.registerMeasurement(1, 2, medicion("0", "1.2", "100", "40", "250")).isPresent());
        verify(facilityDao, times(2)).measurePoolLevels(any());
    }

    private void prepararMedicion() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(employeeDao.getActiveById(2)).thenReturn(Optional.of(
                new EmployeeDto(2, "12345678Z", "Carlos", "Martinez", "c@club.es", null, 1L)));
    }

    private static NewPoolMeasurementDto medicion(String ph, String cloro, String alcalinidad, String cianurico, String calcio) {
        return new NewPoolMeasurementDto(new BigDecimal(ph), new BigDecimal(cloro), new BigDecimal(alcalinidad),
                new BigDecimal(cianurico), new BigDecimal(calcio));
    }
}

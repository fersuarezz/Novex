package giis.ips.service.facility;

import giis.ips.service.audit.AuditLog;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementHistoryDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.ticket.TicketDao;
import giis.ips.service.ticket.TicketService;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacilityServiceImplTest {
    private static final FacilityTypeDto OTHER = new FacilityTypeDto("OTHER", BookType.INDIVIDUAL);
    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.INDIVIDUAL);

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 14, 9, 30);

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
    private final FacilityDto gimnasio = new FacilityDto(5, "Gimnasio", OTHER, 20, null);

    @BeforeEach
    void setUp() {
        ZoneId zona = ZoneId.systemDefault();
        Clock clock = Clock.fixed(AHORA.atZone(zona).toInstant(), zona);
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        service = new FacilityServiceImpl(facilityDao, userDao, employeeDao, ticketService, ticketDao, messageSource, clock, auditLog);
        lenient().when(employeeDao.getActiveById(2)).thenReturn(Optional.of(empleadoDelEquipo(2, 1L)));
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void listaTodasLasInstalaciones() {
        FacilityDto piscina = new FacilityDto(5L, "Piscina", POOL, 20, null);
        FacilityDto conEquipo = new FacilityDto(6L, "Gimnasio", OTHER, 20, 1L);
        when(facilityDao.getAll()).thenReturn(List.of(piscina, conEquipo));

        assertEquals(List.of(piscina, conEquipo), service.listFacilities());
    }

    @Test
    void sinFiltroDevuelveTodasOrdenadasPorNombre() {
        when(userDao.isAdmin(1)).thenReturn(true);
        when(facilityDao.getAll()).thenReturn(List.of(piscina, gimnasio));

        assertEquals(List.of(gimnasio, piscina), service.getFacilities(null, 1));
    }

    @Test
    void filtroPiscinaDevuelveSoloPiscinas() {
        when(userDao.isAdmin(1)).thenReturn(true);
        when(facilityDao.getAllPools()).thenReturn(List.of(piscina));

        assertEquals(List.of(piscina), service.getFacilities("POOL", 1));
        verify(facilityDao, never()).getAll();
    }

    @Test
    void filtroOtrasExcluyePiscinas() {
        when(userDao.isAdmin(1)).thenReturn(true);
        when(facilityDao.getAll()).thenReturn(List.of(piscina, gimnasio));

        assertEquals(List.of(gimnasio), service.getFacilities("OTHER", 1));
    }

    @Test
    void unEmpleadoSoloVeLasInstalacionesDeSuEquipo() {
        FacilityDto pistaDelEquipo = new FacilityDto(6, "Pista de pádel", OTHER, 20, 1L);
        FacilityDto piscinaOtroEquipo = new FacilityDto(3, "Piscina Norte", POOL, 20, 2L);
        when(facilityDao.getAll()).thenReturn(List.of(piscina, gimnasio, pistaDelEquipo, piscinaOtroEquipo));

        assertEquals(List.of(piscina, pistaDelEquipo), service.getFacilities(null, 2));
    }

    @Test
    void unClienteVeTodasLasInstalaciones() {
        when(userDao.getRoles(8)).thenReturn(Set.of(Role.CLIENT));
        FacilityDto pistaSinEquipo = new FacilityDto(6, "Pista de pádel", OTHER, 20, null);
        when(facilityDao.getAll()).thenReturn(List.of(piscina, gimnasio, pistaSinEquipo));

        assertEquals(List.of(gimnasio, piscina, pistaSinEquipo), service.getFacilities(null, 8));
    }

    @Test
    void unClientePuedeConsultarUnaInstalacionDeCualquierEquipo() throws ApplicationException {
        when(userDao.getRoles(8)).thenReturn(Set.of(Role.CLIENT));
        FacilityDto piscinaOtroEquipo = new FacilityDto(3, "Piscina Norte", POOL, 20, 2L);
        when(facilityDao.getById(3)).thenReturn(Optional.of(piscinaOtroEquipo));

        assertEquals(piscinaOtroEquipo, service.getFacility(3, 8));
    }

    @Test
    void elAdminPuedeConsultarCualquierInstalacion() throws ApplicationException {
        when(userDao.isAdmin(1)).thenReturn(true);
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        assertEquals(piscina, service.getFacility(1, 1));
    }

    @Test
    void unEmpleadoPuedeConsultarUnaInstalacionDeSuEquipo() throws ApplicationException {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        assertEquals(piscina, service.getFacility(1, 2));
    }

    @Test
    void unEmpleadoNoPuedeConsultarUnaInstalacionDeOtroEquipo() {
        FacilityDto piscinaOtroEquipo = new FacilityDto(3, "Piscina Norte", POOL, 20, 2L);
        when(facilityDao.getById(3)).thenReturn(Optional.of(piscinaOtroEquipo));

        assertThrows(ForbiddenException.class, () -> service.getFacility(3, 2));
    }

    @Test
    void noConsultaUnaInstalacionInexistente() {
        when(facilityDao.getById(99)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getFacility(99, 1));
    }

    @Test
    void unEmpleadoSinEquipoNoVeNingunaInstalacion() {
        when(employeeDao.getActiveById(3)).thenReturn(Optional.of(empleadoDelEquipo(3, null)));
        when(facilityDao.getAll()).thenReturn(List.of(piscina, gimnasio));

        assertEquals(List.of(), service.getFacilities(null, 3));
    }

    @Test
    void noRegistraMedicionEnInstalacionInexistente() {
        when(facilityDao.getById(99)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.registerMeasurement(99, 2, medicion("7.4", "1.2")));
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void registraLaMedicionConElUsuarioYLaHoraActual() throws ApplicationException {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        service.registerMeasurement(1, 2, medicion("7.4", "1.2"));

        ArgumentCaptor<PoolMeasurementDto> captor = ArgumentCaptor.forClass(PoolMeasurementDto.class);
        verify(facilityDao).measurePoolLevels(captor.capture());
        PoolMeasurementDto guardada = captor.getValue();
        assertEquals(new BigDecimal("7.4"), guardada.ph());
        assertEquals(AHORA, guardada.measuredAt());
        assertEquals(1L, guardada.facilityId());
        assertEquals(2L, guardada.userId());
    }

    @Test
    void noRegistraMedicionEnInstalacionQueNoEsPiscina() {
        when(facilityDao.getById(5)).thenReturn(Optional.of(gimnasio));

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.registerMeasurement(5, 2, medicion("7.4", "1.2")));
        assertEquals("facility.notPool", e.getKey());
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void phFueraDeRangoFalla() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.registerMeasurement(1, 2, medicion("14.01", "1.2")));
        assertEquals("measurement.invalidPh", e.getKey());
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void nivelNegativoFalla() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.registerMeasurement(1, 2, medicion("7.4", "-0.1")));
        assertEquals("measurement.invalidLevel", e.getKey());
    }

    @Test
    void medicionFueraDeRangoAbreTicketConDescripcionTraducida() throws ApplicationException {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(facilityDao.measurePoolLevels(any())).thenReturn(10L);
        when(ticketService.report(eq(2L), any())).thenReturn(7L);
        LocaleContextHolder.setLocale(new Locale("es"));

        assertEquals(Optional.of(7L), service.registerMeasurement(1, 2, medicion("9.5", "6.0")));

        verify(ticketService).report(2L, new NewTicketDto(TicketType.WATER_QUALITY, 1L,
                "pH fuera de rango (9.5); cloro libre fuera de rango (6.0)", 10L));
    }

    @Test
    void laDescripcionDelTicketRespetaElIdiomaDelUsuario() throws ApplicationException {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(facilityDao.measurePoolLevels(any())).thenReturn(10L);
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        service.registerMeasurement(1, 2, medicion("9.5", "1.2"));

        verify(ticketService).report(2L, new NewTicketDto(TicketType.WATER_QUALITY, 1L,
                "pH out of range (9.5)", 10L));
    }

    @Test
    void medicionCorrectaNoAbreTicket() throws ApplicationException {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        assertEquals(Optional.empty(), service.registerMeasurement(1, 2, medicion("7.4", "1.2")));
        verify(ticketService, never()).report(anyLong(), any());
    }

    @Test
    void unEmpleadoDeOtroEquipoNoPuedeRegistrarMediciones() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(employeeDao.getActiveById(3)).thenReturn(Optional.of(empleadoDelEquipo(3, 2L)));

        ForbiddenException e = assertThrows(ForbiddenException.class,
                () -> service.registerMeasurement(1, 3, medicion("7.4", "1.2")));
        assertEquals("measurement.notTeamMember", e.getKey());
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void unEmpleadoSinEquipoNoPuedeRegistrarMediciones() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(employeeDao.getActiveById(3)).thenReturn(Optional.of(empleadoDelEquipo(3, null)));

        assertThrows(ForbiddenException.class, () -> service.registerMeasurement(1, 3, medicion("7.4", "1.2")));
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void quienNoEsEmpleadoNoPuedeRegistrarMediciones() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(employeeDao.getActiveById(1)).thenReturn(Optional.empty());

        assertThrows(ForbiddenException.class, () -> service.registerMeasurement(1, 1, medicion("7.4", "1.2")));
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void nadiePuedeMedirUnaPiscinaSinEquipoAsignado() {
        when(facilityDao.getById(4)).thenReturn(Optional.of(new FacilityDto(4, "Piscina Sur", POOL, 20, null)));

        assertThrows(ForbiddenException.class, () -> service.registerMeasurement(4, 2, medicion("7.4", "1.2")));
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void lasPiscinasMediblesSonLasDelEquipoDelEmpleado() {
        FacilityDto piscinaOtroEquipo = new FacilityDto(3, "Piscina Norte", POOL, 20, 2L);
        when(facilityDao.getAllPools()).thenReturn(List.of(piscina, piscinaOtroEquipo));

        assertEquals(Set.of(1L), service.getMeasurablePoolIds(2));
    }

    @Test
    void sinEquipoNoHayPiscinasMedibles() {
        when(employeeDao.getActiveById(1)).thenReturn(Optional.empty());

        assertEquals(Set.of(), service.getMeasurablePoolIds(1));
        verify(facilityDao, never()).getAllPools();
    }

    @Test
    void devuelveElHistorialDeMedicionesConElNombreDeQuienLasTomo() throws ApplicationException {
        PoolMeasurementDto reciente = new PoolMeasurementDto(4L, new BigDecimal("9.5"), new BigDecimal("1.2"),
                new BigDecimal("100"), new BigDecimal("40"), new BigDecimal("250"), AHORA, 1L, 2L);
        PoolMeasurementDto anterior = new PoolMeasurementDto(3L, new BigDecimal("7.4"), new BigDecimal("1.2"),
                new BigDecimal("100"), new BigDecimal("40"), new BigDecimal("250"), AHORA.minusDays(1), 1L, 2L);
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(facilityDao.getPoolMeasurements(1)).thenReturn(List.of(reciente, anterior));
        when(ticketDao.findByPoolMeasurement(4)).thenReturn(Optional.of(new TicketDto(7, TicketType.WATER_QUALITY,
                TicketStatus.OPEN, AHORA.toLocalDate(), null, 1, null)));
        when(ticketDao.findByPoolMeasurement(3)).thenReturn(Optional.empty());
        when(userDao.getById(2)).thenReturn(Optional.of(new UserDto(2, "Carlos", "Martinez Ruiz", true)));

        List<PoolMeasurementHistoryDto> historial = service.getMeasurementHistory(1, 2);

        assertEquals(List.of(
                new PoolMeasurementHistoryDto(4, new BigDecimal("9.5"), new BigDecimal("1.2"), new BigDecimal("100"),
                        new BigDecimal("40"), new BigDecimal("250"), AHORA, "Carlos Martinez Ruiz", 7L),
                new PoolMeasurementHistoryDto(3, new BigDecimal("7.4"), new BigDecimal("1.2"), new BigDecimal("100"),
                        new BigDecimal("40"), new BigDecimal("250"), AHORA.minusDays(1), "Carlos Martinez Ruiz", null)
        ), historial);
        verify(userDao, times(1)).getById(2);
    }

    @Test
    void noHayHistorialDeMedicionesSiNoEsPiscina() {
        when(facilityDao.getById(5)).thenReturn(Optional.of(gimnasio));

        ApplicationException e = assertThrows(ApplicationException.class, () -> service.getMeasurementHistory(5, 2));
        assertEquals("facility.notPool", e.getKey());
        verify(facilityDao, never()).getPoolMeasurements(5);
    }

    @Test
    void unEmpleadoDeOtroEquipoNoPuedeVerElHistorial() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(employeeDao.getActiveById(3)).thenReturn(Optional.of(empleadoDelEquipo(3, 2L)));

        ForbiddenException e = assertThrows(ForbiddenException.class, () -> service.getMeasurementHistory(1, 3));
        assertEquals("measurement.notTeamMember", e.getKey());
        verify(facilityDao, never()).getPoolMeasurements(anyLong());
    }

    @Test
    void elAdminPuedeVerElHistorialDeCualquierPiscina() throws ApplicationException {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        when(userDao.isAdmin(1)).thenReturn(true);
        when(facilityDao.getPoolMeasurements(1)).thenReturn(List.of());

        assertEquals(List.of(), service.getMeasurementHistory(1, 1));
        verify(employeeDao, never()).getActiveById(1);
    }

    private static NewPoolMeasurementDto medicion(String ph, String cloro) {
        return new NewPoolMeasurementDto(new BigDecimal(ph), new BigDecimal(cloro),
                new BigDecimal("100"), new BigDecimal("40"), new BigDecimal("250"));
    }

    private static EmployeeDto empleadoDelEquipo(long id, Long teamId) {
        return new EmployeeDto(id, "12345678Z", "Carlos", "Martinez Ruiz", "carlos@club.es", null, teamId);
    }

    // --- Crear instalaciones ---

    private static NewFacilityDto nuevaInstalacion(String nombre, String tipo, int aforo) {
        return new NewFacilityDto(nombre, tipo, aforo);
    }

    @Test
    void creaLaInstalacionSiTodoEsValido() throws ApplicationException {
        NewFacilityDto nueva = nuevaInstalacion("Pista 5", "OTHER", 8);
        when(facilityDao.getAllTypes()).thenReturn(List.of(OTHER, POOL));
        when(facilityDao.existsByName("Pista 5")).thenReturn(false);
        when(facilityDao.insert(nueva)).thenReturn(9L);

        assertEquals(9L, service.createFacility(nueva));
    }

    @Test
    void elNombreEsObligatorio() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createFacility(nuevaInstalacion("  ", "OTHER", 8)));

        assertEquals("facility.nameRequired", e.getKey());
        assertThrows(ValidationException.class, () -> service.createFacility(nuevaInstalacion(null, "OTHER", 8)));
        verify(facilityDao, never()).insert(any());
    }

    @Test
    void elNombreNoPuedeSuperarElMaximo() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createFacility(nuevaInstalacion("x".repeat(151), "OTHER", 8)));

        assertEquals("facility.nameTooLong", e.getKey());
        assertEquals(150, e.getArgs()[0]);
    }

    @Test
    void elAforoDebeSerMayorQueCero() {
        assertEquals("facility.invalidCapacity", assertThrows(ValidationException.class,
                () -> service.createFacility(nuevaInstalacion("Pista 5", "OTHER", 0))).getKey());
        assertEquals("facility.invalidCapacity", assertThrows(ValidationException.class,
                () -> service.createFacility(nuevaInstalacion("Pista 5", "OTHER", -3))).getKey());
        verify(facilityDao, never()).insert(any());
    }

    @Test
    void elTipoDebeExistir() {
        when(facilityDao.getAllTypes()).thenReturn(List.of(OTHER, POOL));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createFacility(nuevaInstalacion("Pista 5", "SAUNA", 8)));

        assertEquals("facility.unknownType", e.getKey());
        verify(facilityDao, never()).insert(any());
    }

    @Test
    void elNombreNoPuedeRepetirseEnOtraInstalacion() {
        when(facilityDao.getAllTypes()).thenReturn(List.of(OTHER, POOL));
        when(facilityDao.existsByName("Gimnasio")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createFacility(nuevaInstalacion("Gimnasio", "OTHER", 20)));

        assertEquals("facility.nameTaken", e.getKey());
        assertEquals("Gimnasio", e.getArgs()[0]);
        verify(facilityDao, never()).insert(any());
    }

    // --- Crear tipos de instalacion ---

    @Test
    void creaElTipoSiTodoEsValido() throws ApplicationException {
        FacilityTypeDto sauna = new FacilityTypeDto("SAUNA", BookType.INDIVIDUAL, true);
        when(facilityDao.existsTypeByName("SAUNA")).thenReturn(false);

        service.createFacilityType(sauna);

        verify(facilityDao).insertType(sauna);
    }

    @Test
    void elNombreDelTipoEsObligatorio() {
        assertEquals("facilityType.nameRequired", assertThrows(ValidationException.class,
                () -> service.createFacilityType(new FacilityTypeDto(" ", BookType.INDIVIDUAL))).getKey());
        assertEquals("facilityType.nameRequired", assertThrows(ValidationException.class,
                () -> service.createFacilityType(new FacilityTypeDto(null, BookType.INDIVIDUAL))).getKey());
        verify(facilityDao, never()).insertType(any());
    }

    @Test
    void elNombreDelTipoNoPuedeSuperarElMaximo() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createFacilityType(new FacilityTypeDto("X".repeat(51), BookType.INDIVIDUAL)));

        assertEquals("facilityType.nameTooLong", e.getKey());
        assertEquals(50, e.getArgs()[0]);
    }

    @Test
    void elTipoDebeIndicarSuFormaDeReserva() {
        assertEquals("facilityType.bookTypeRequired", assertThrows(ValidationException.class,
                () -> service.createFacilityType(new FacilityTypeDto("SAUNA", null))).getKey());
        verify(facilityDao, never()).insertType(any());
    }

    @Test
    void elNombreDelTipoNoPuedeRepetirse() {
        when(facilityDao.existsTypeByName("POOL")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createFacilityType(new FacilityTypeDto("POOL", BookType.INDIVIDUAL)));

        assertEquals("facilityType.nameTaken", e.getKey());
        assertEquals("POOL", e.getArgs()[0]);
        verify(facilityDao, never()).insertType(any());
    }

    // --- Aforo mínimo ---

    @Test
    void unaInstalacionColectivaGuardaSuAforoMinimo() throws ApplicationException {
        FacilityTypeDto futbol = new FacilityTypeDto("FOOTBALL", BookType.COLLECTIVE);
        when(facilityDao.getAllTypes()).thenReturn(List.of(futbol));
        NewFacilityDto campo = new NewFacilityDto("Campo de fútbol 7", "FOOTBALL", 32, 14);
        when(facilityDao.insert(campo)).thenReturn(9L);

        assertEquals(9L, service.createFacility(campo));
    }

    @Test
    void unaInstalacionIndividualNoTieneAforoMinimo() {
        when(facilityDao.getAllTypes()).thenReturn(List.of(new FacilityTypeDto("GYM", BookType.INDIVIDUAL)));

        assertEquals("facility.minCapacityOnlyCollective", assertThrows(ValidationException.class,
                () -> service.createFacility(new NewFacilityDto("Gimnasio 2", "GYM", 30, 2))).getKey());
        verify(facilityDao, never()).insert(any());
    }

    @Test
    void elAforoMinimoEsAlMenosDos() {
        when(facilityDao.getAllTypes()).thenReturn(List.of(new FacilityTypeDto("PADEL", BookType.COLLECTIVE)));

        assertEquals("facility.minCapacityTooSmall", assertThrows(ValidationException.class,
                () -> service.createFacility(new NewFacilityDto("Pista 5", "PADEL", 4, 1))).getKey());
    }

    @Test
    void elAforoMinimoNoPuedeSuperarElAforo() {
        when(facilityDao.getAllTypes()).thenReturn(List.of(new FacilityTypeDto("PADEL", BookType.COLLECTIVE)));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createFacility(new NewFacilityDto("Pista 5", "PADEL", 4, 5)));

        assertEquals("facility.minCapacityAboveCapacity", e.getKey());
        assertEquals(4, e.getArgs()[0]);
        verify(facilityDao, never()).insert(any());
    }
}

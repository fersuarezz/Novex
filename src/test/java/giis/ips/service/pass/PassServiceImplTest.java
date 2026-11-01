package giis.ips.service.pass;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.client.ClientDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.pass.NewPassDto;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassPurchaseDto;
import giis.ips.domain.model.pass.PassPurchaseDto.Discount;
import giis.ips.domain.model.pass.PassPurchaseDto.PassDetail;
import giis.ips.domain.model.pass.PassTypeDto;
import giis.ips.service.client.ClientDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.payment.PaymentDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PassServiceImplTest {

    private static final long CLIENTE_ID = 4L;
    private static final long PAGO_ID = 30L;

    private static final NewPassDto PISCINA_5 = new NewPassDto("POOL", 5);
    private static final NewPassDto PISCINA_10 = new NewPassDto("POOL", 10);

    @Mock
    private PassDao passDao;

    @Mock
    private ClientDao clientDao;

    @Mock
    private PaymentDao paymentDao;

    @Mock
    private FacilityDao facilityDao;

    private PassServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PassServiceImpl(passDao, clientDao, paymentDao, facilityDao);
    }

    // --- Consultar el precio ---

    @Test
    void unClienteInactivoNoPuedeConsultarElPrecio() {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(false);

        assertError("forbidden", () -> service.consultPrice(CLIENTE_ID, List.of(PISCINA_5)));
        verifyNoInteractions(passDao, paymentDao, facilityDao);
    }

    @Test
    void sinBonosNoSePuedeConsultarElPrecio() {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(true);

        assertError("pass.empty", () -> service.consultPrice(CLIENTE_ID, List.of()));
        assertError("pass.empty", () -> service.consultPrice(CLIENTE_ID, null));
    }

    @Test
    void unTipoDeInstalacionQueNoEsDeBonoSeRechaza() {
        stubCliente(adulto(), false);

        assertError("pass.invalidFacilityType", () -> service.consultPrice(CLIENTE_ID, List.of(new NewPassDto("OTHER", 5))));
        assertError("pass.invalidFacilityType", () -> service.consultPrice(CLIENTE_ID, List.of(new NewPassDto("GOLF", 5))));
    }

    @Test
    void unNumeroDeUsosSinTipoDeBonoSeRechaza() {
        stubCliente(adulto(), false);

        assertError("pass.invalidType", () -> service.consultPrice(CLIENTE_ID, List.of(new NewPassDto("POOL", 7))));
    }

    @Test
    void unBonoSueltoDeUnAdultoSinFamiliaNoTieneDescuentos() throws ApplicationException {
        stubCliente(adulto(), false);

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, List.of(PISCINA_5));

        assertEquals(List.of(new PassDetail(PISCINA_5, new BigDecimal("10.00"))), compra.passes());
        assertImporte("10.00", compra.subtotal());
        assertTrue(compra.discounts().isEmpty());
        assertEquals(new BigDecimal("10.00"), compra.total());
    }

    @Test
    void devuelveElPrecioBaseDeCadaBonoEnElOrdenPedido() throws ApplicationException {
        stubCliente(adulto(), false);

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, List.of(PISCINA_10, PISCINA_5));

        assertEquals(List.of(
                new PassDetail(PISCINA_10, new BigDecimal("18.00")),
                new PassDetail(PISCINA_5, new BigDecimal("10.00"))), compra.passes());
        assertImporte("28.00", compra.subtotal());
    }

    @ParameterizedTest
    @CsvSource({
            "2, 0.20, 4.00, 16.00",
            "3, 0.25, 7.50, 22.50",
            "4, 0.30, 12.00, 28.00",
            "6, 0.30, 18.00, 42.00"
    })
    void elDescuentoPorPackDependeDelNumeroDeBonos(int bonos, String porcentaje, String descuento, String total)
            throws ApplicationException {
        stubCliente(adulto(), false);

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, Collections.nCopies(bonos, PISCINA_5));

        assertEquals(1, compra.discounts().size());
        assertDescuento("pass.discount.pack", porcentaje, descuento, compra.discounts().get(0));
        assertEquals(new BigDecimal(total), compra.total());
    }

    @Test
    void unMenorDeEdadTieneUnCincoPorCientoDeDescuento() throws ApplicationException {
        stubCliente(conEdad(16), false);

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, List.of(PISCINA_5));

        assertEquals(1, compra.discounts().size());
        assertDescuento("pass.discount.age", "0.05", "0.50", compra.discounts().get(0));
        assertEquals(new BigDecimal("9.50"), compra.total());
    }

    @Test
    void unMayorDeSesentaYCincoTieneUnCincoPorCientoDeDescuento() throws ApplicationException {
        stubCliente(conEdad(70), false);

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, List.of(PISCINA_10));

        assertDescuento("pass.discount.age", "0.05", "0.90", compra.discounts().get(0));
        assertEquals(new BigDecimal("17.10"), compra.total());
    }

    @ParameterizedTest
    @CsvSource({"18", "65"})
    void quienCumpleDieciochoOSesentaYCincoNoTieneDescuentoPorEdad(int edad) throws ApplicationException {
        stubCliente(conEdad(edad), false);

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, List.of(PISCINA_5));

        assertTrue(compra.discounts().isEmpty());
        assertEquals(new BigDecimal("10.00"), compra.total());
    }

    @Test
    void unClienteConFamiliaTieneUnCincoPorCientoDeDescuento() throws ApplicationException {
        stubCliente(adulto(), true);

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, List.of(PISCINA_5));

        assertEquals(1, compra.discounts().size());
        assertDescuento("pass.discount.family", "0.05", "0.50", compra.discounts().get(0));
        assertEquals(new BigDecimal("9.50"), compra.total());
    }

    @Test
    void losDescuentosSeAplicanUnoTrasOtroEnOrdenPackEdadYFamilia() throws ApplicationException {
        stubCliente(conEdad(14), true);

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, List.of(PISCINA_5, PISCINA_5));

        assertEquals(3, compra.discounts().size());
        assertDescuento("pass.discount.pack", "0.20", "4.00", compra.discounts().get(0));
        assertDescuento("pass.discount.age", "0.05", "0.80", compra.discounts().get(1));
        assertDescuento("pass.discount.family", "0.05", "0.76", compra.discounts().get(2));
        assertEquals(new BigDecimal("14.44"), compra.total());
    }

    @Test
    void elTotalSeRedondeaADosDecimales() throws ApplicationException {
        stubCliente(conEdad(16), false);
        when(passDao.getPriceByUsesMap()).thenReturn(Map.of(5, new BigDecimal("10.01")));

        PassPurchaseDto compra = service.consultPrice(CLIENTE_ID, List.of(PISCINA_5));

        assertEquals(new BigDecimal("9.51"), compra.total()); // 9.5095
    }

    @Test
    void consultarElPrecioNoCompraNada() throws ApplicationException {
        stubCliente(adulto(), false);

        service.consultPrice(CLIENTE_ID, List.of(PISCINA_5));

        verifyNoInteractions(paymentDao);
        verify(passDao, never()).addPass(anyLong(), anyString(), anyInt(), anyLong());
    }

    // --- Comprar ---

    @Test
    void comprarCreaUnUnicoPagoConElTotalYUnBonoPorCadaUno() throws ApplicationException {
        stubCliente(adulto(), false);
        when(paymentDao.addPayment(new BigDecimal("22.40"))).thenReturn(PAGO_ID);

        PassPurchaseDto compra = service.buyPasses(CLIENTE_ID, List.of(PISCINA_10, PISCINA_5));

        assertEquals(new BigDecimal("22.40"), compra.total());
        verify(passDao).addPass(CLIENTE_ID, "POOL", 10, PAGO_ID);
        verify(passDao).addPass(CLIENTE_ID, "POOL", 5, PAGO_ID);
    }

    @Test
    void siElPackNoEsValidoNoSeCobraNiSeCreaNingunBono() {
        stubCliente(adulto(), false);

        assertError("pass.invalidType", () -> service.buyPasses(CLIENTE_ID, List.of(PISCINA_5, new NewPassDto("POOL", 7))));
        verifyNoInteractions(paymentDao);
        verify(passDao, never()).addPass(anyLong(), anyString(), anyInt(), anyLong());
    }

    @Test
    void unClienteInactivoNoPuedeComprar() {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> service.buyPasses(CLIENTE_ID, List.of(PISCINA_5)));
        verifyNoInteractions(paymentDao);
    }

    // --- Bonos del cliente ---

    @Test
    void getPassesDevuelveLosBonosDelCliente() throws ApplicationException {
        List<PassDto> bonos = List.of(new PassDto(1, 3, LocalDateTime.of(2026, 9, 1, 10, 0), "POOL", CLIENTE_ID, PAGO_ID));
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(true);
        when(passDao.getPassesByClientId(CLIENTE_ID)).thenReturn(bonos);

        assertEquals(bonos, service.getPasses(CLIENTE_ID));
    }

    @Test
    void unClienteInactivoNoPuedeVerSusBonos() {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(false);

        assertError("forbidden", () -> service.getPasses(CLIENTE_ID));
        verifyNoInteractions(passDao);
    }

    @Test
    void getPassesFiltraPorTipoDeInstalacion() throws ApplicationException {
        PassDto piscina = new PassDto(1, 3, LocalDateTime.of(2026, 9, 1, 10, 0), "POOL", CLIENTE_ID, PAGO_ID);
        PassDto gimnasio = new PassDto(2, 5, LocalDateTime.of(2026, 10, 20, 18, 30), "GYM", CLIENTE_ID, PAGO_ID);
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(true);
        when(passDao.getPassesByClientId(CLIENTE_ID)).thenReturn(List.of(gimnasio, piscina));

        assertEquals(List.of(piscina), service.getPasses(CLIENTE_ID, "POOL"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void getPassesSinFiltroDevuelveTodosLosBonos(String facilityType) throws ApplicationException {
        List<PassDto> bonos = List.of(
                new PassDto(1, 3, LocalDateTime.of(2026, 9, 1, 10, 0), "POOL", CLIENTE_ID, PAGO_ID),
                new PassDto(2, 5, LocalDateTime.of(2026, 10, 20, 18, 30), "GYM", CLIENTE_ID, PAGO_ID));
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(true);
        when(passDao.getPassesByClientId(CLIENTE_ID)).thenReturn(bonos);

        assertEquals(bonos, service.getPasses(CLIENTE_ID, facilityType));
    }

    @Test
    void unClienteInactivoNoPuedeFiltrarSusBonos() {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(false);

        assertError("forbidden", () -> service.getPasses(CLIENTE_ID, "POOL"));
        verifyNoInteractions(passDao);
    }

    // --- Tipos de bono ---

    @Test
    void createPassTypeCreaElTipo() throws ApplicationException {
        when(passDao.getPassTypes()).thenReturn(tipos());
        when(passDao.addPassType(20, new BigDecimal("32.00"))).thenReturn(3L);

        assertEquals(3L, service.createPassType(20, new BigDecimal("32.00")));
    }

    @Test
    void createPassTypeRechazaUsosOPrecioNoValidos() {
        assertError("pass.invalidUses", () -> service.createPassType(0, BigDecimal.TEN));
        assertError("pass.invalidUses", () -> service.createPassType(-1, BigDecimal.TEN));
        assertError("pass.invalidPrice", () -> service.createPassType(5, new BigDecimal("-0.01")));
        assertError("pass.invalidPrice", () -> service.createPassType(5, null));
        verify(passDao, never()).addPassType(anyInt(), any());
    }

    @Test
    void createPassTypeAdmiteUnPrecioDeCero() throws ApplicationException {
        when(passDao.getPassTypes()).thenReturn(tipos());

        service.createPassType(1, BigDecimal.ZERO);

        verify(passDao).addPassType(1, BigDecimal.ZERO);
    }

    @Test
    void createPassTypeRechazaUnNumeroDeUsosQueYaExiste() {
        when(passDao.getPassTypes()).thenReturn(tipos());

        assertError("pass.usesTaken", () -> service.createPassType(10, BigDecimal.TEN));
        verify(passDao, never()).addPassType(anyInt(), any());
    }

    @Test
    void updatePassTypeCambiaElTipo() throws ApplicationException {
        when(passDao.getPassTypes()).thenReturn(tipos());
        when(passDao.updatePassType(1, 12, new BigDecimal("20.00"))).thenReturn(1);

        service.updatePassType(1, 12, new BigDecimal("20.00"));

        verify(passDao).updatePassType(1, 12, new BigDecimal("20.00"));
    }

    @Test
    void updatePassTypePermiteMantenerSusPropiosUsos() throws ApplicationException {
        when(passDao.getPassTypes()).thenReturn(tipos());
        when(passDao.updatePassType(1, 5, new BigDecimal("11.00"))).thenReturn(1);

        service.updatePassType(1, 5, new BigDecimal("11.00"));

        verify(passDao).updatePassType(1, 5, new BigDecimal("11.00"));
    }

    @Test
    void updatePassTypeRechazaLosUsosDeOtroTipo() {
        when(passDao.getPassTypes()).thenReturn(tipos());

        assertError("pass.usesTaken", () -> service.updatePassType(1, 10, BigDecimal.TEN));
        verify(passDao, never()).updatePassType(anyLong(), anyInt(), any());
    }

    @Test
    void updatePassTypeRechazaUsosOPrecioNoValidos() {
        assertError("pass.invalidUses", () -> service.updatePassType(1, 0, BigDecimal.TEN));
        assertError("pass.invalidPrice", () -> service.updatePassType(1, 5, new BigDecimal("-1")));
        verify(passDao, never()).updatePassType(anyLong(), anyInt(), any());
    }

    @Test
    void updatePassTypeDeUnTipoInexistenteEsNoEncontrado() {
        when(passDao.getPassTypes()).thenReturn(tipos());
        when(passDao.updatePassType(99, 12, BigDecimal.TEN)).thenReturn(0);

        assertThrows(NotFoundException.class, () -> service.updatePassType(99, 12, BigDecimal.TEN));
    }

    @Test
    void deletePassTypeBorraElTipo() throws ApplicationException {
        when(passDao.deletePassType(1)).thenReturn(1);

        service.deletePassType(1);

        verify(passDao).deletePassType(1);
    }

    @Test
    void deletePassTypeDeUnTipoInexistenteEsNoEncontrado() {
        when(passDao.deletePassType(99)).thenReturn(0);

        assertError("pass.typeNotFound", () -> service.deletePassType(99));
    }

    // --- Utilidades ---

    private void stubCliente(ClientDto cliente, boolean conFamilia) {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(true);
        when(clientDao.getById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
        when(facilityDao.getAllTypes()).thenReturn(List.of(
                new FacilityTypeDto("POOL", BookType.PASS), new FacilityTypeDto("OTHER", BookType.NONE)));
        lenient().when(clientDao.hasFamily(CLIENTE_ID)).thenReturn(conFamilia);
        lenient().when(passDao.getPriceByUsesMap())
                .thenReturn(Map.of(5, new BigDecimal("10.00"), 10, new BigDecimal("18.00")));
    }

    private static ClientDto adulto() {
        return conEdad(30);
    }

    // La edad se calcula con la fecha de hoy, así que el nacimiento también
    private static ClientDto conEdad(int edad) {
        return new ClientDto(CLIENTE_ID, "Carla", "Soto Mora", true, LocalDate.now().minusYears(edad),
                "ES9121000418450200051332", null);
    }

    private static List<PassTypeDto> tipos() {
        return List.of(new PassTypeDto(1, 5, new BigDecimal("10.00")), new PassTypeDto(2, 10, new BigDecimal("18.00")));
    }

    // Los descuentos no se redondean, así que se comparan por valor y no por escala
    private static void assertImporte(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "Esperado " + esperado + " y es " + real);
    }

    private static void assertDescuento(String descripcion, String porcentaje, String importe, Discount descuento) {
        assertEquals(descripcion, descuento.description());
        assertImporte(porcentaje, descuento.percent());
        assertImporte(importe, descuento.amount());
    }

    private void assertError(String clave, ThrowingCall llamada) {
        ApplicationException e = assertThrows(ApplicationException.class, llamada::run);
        assertEquals(clave, e.getKey());
    }

    private interface ThrowingCall {
        void run() throws ApplicationException;
    }
}

package giis.ips.controller.audit;

import giis.ips.config.WebConfig;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditExport;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.AuditModule;
import giis.ips.domain.model.audit.AuditSortField;
import giis.ips.domain.model.audit.ExportFormat;
import giis.ips.domain.model.audit.ExportRequest;
import giis.ips.domain.model.audit.ExportSection;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.audit.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Vista del auditor externo: el registro de acciones (con filtros, orden, páginas y exportación) y los resúmenes del
 * club. Es de solo lectura; lo único que escribe es la constancia de cada exportación.
 */
@Controller
@RequestMapping("/audit")
@RequiresRole(Role.AUDITOR)
@RequiredArgsConstructor
public class AuditController {

    static final String LOG_VIEW = "audit/index";
    static final String SUMMARY_VIEW = "audit/summary";
    static final List<Integer> PAGE_SIZES = List.of(WebConfig.DEFAULT_PAGE_SIZE, 25, WebConfig.MAX_PAGE_SIZE);
    /** Sin elegir orden: de la más reciente a la más antigua. */
    static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, AuditSortField.OCCURRED_AT.property());

    /** En la ventana de exportar, primero el registro y luego los resúmenes, como en las pestañas. */
    static final List<ExportSection> EXPORT_SECTIONS = List.of(ExportSection.LOG, ExportSection.ECONOMIC,
            ExportSection.INCIDENTS, ExportSection.USAGE, ExportSection.REPAIRS);
    /** No hay usuario con id 0: filtrar por él no encuentra nada. */
    static final long NOBODY = 0;

    private final AuditService auditService;

    /** Al entrar se ve el registro. */
    @GetMapping
    public String home() {
        return "redirect:/audit/log";
    }

    /** Sin ningún parámetro (al entrar), el mes en curso; quitando los filtros se ve todo. */
    @GetMapping("/log")
    public String log(AuditQuery query, Pageable pageable, HttpServletRequest request, Model model) {
        if (request.getParameterMap().isEmpty()) {
            DateRange month = auditService.defaultRange();
            return "redirect:/audit/log?from=" + month.from() + "&to=" + month.to();
        }
        Sort sort = validSort(pageable.getSort());
        Page<AuditEntryDto> page = auditService.search(filter(query),
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort));
        Sort.Order order = sort.iterator().next();

        model.addAttribute("query", query);
        model.addAttribute("filterParams", query.params());
        model.addAttribute("invalidRange", query.invalidRange());
        model.addAttribute("entries", page.getContent());
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", PAGE_SIZES);
        model.addAttribute("sortProperty", order.getProperty());
        model.addAttribute("sortDirection", order.getDirection().name().toLowerCase(Locale.ROOT));
        model.addAttribute("actors", auditService.actors());
        model.addAttribute("roles", ActorRole.values());
        model.addAttribute("modules", AuditModule.values());
        model.addAttribute("actionsByModule", actionsByModule());
        DateRange month = auditService.defaultRange();
        addExportOptions(model, "log", new DateRange(
                query.from() != null && !query.invalidRange() ? query.from() : month.from(),
                query.to() != null && !query.invalidRange() ? query.to() : month.to()));
        return LOG_VIEW;
    }

    /**
     * Descarga lo marcado del periodo elegido. El registro va con los filtros y el orden de la tabla. Si no se marca
     * nada que admita el formato o el periodo no vale, se vuelve a la página con un aviso.
     */
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(AuditQuery query,
                                         @RequestParam(name = "sections", required = false) Set<ExportSection> sections,
                                         @RequestParam ExportFormat format,
                                         @RequestParam(required = false) String sort,
                                         @RequestParam(required = false) String view,
                                         Locale locale, HttpServletRequest request, HttpServletResponse response) {
        // Sin fechas (la ventana las pide, pero puede llegar sin ellas), las del mes en curso
        DateRange month = auditService.defaultRange();
        LocalDate from = query.from() == null ? month.from() : query.from();
        LocalDate to = query.to() == null ? month.to() : query.to();
        if (from.isAfter(to)) {
            return backWithError(query, view, "audit.export.invalidRange", request, response);
        }
        DateRange range = new DateRange(from, to);
        ExportRequest exportRequest = new ExportRequest(range, filter(query), validSort(parseSort(sort)),
                sections == null ? Set.of() : sections, format);
        try {
            AuditExport export = auditService.export(exportRequest, locale);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(format.contentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                            .filename(export.fileName(), StandardCharsets.UTF_8).build().toString())
                    .body(export.content());
        } catch (ValidationException e) {
            return backWithError(query, view, e.getKey(), request, response);
        }
    }

    @GetMapping("/summary")
    public String summary(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        boolean invalidRange = from != null && to != null && from.isAfter(to);
        DateRange range = from != null && to != null && !invalidRange
                ? new DateRange(from, to)
                : auditService.defaultRange();
        model.addAttribute("invalidRange", invalidRange);
        model.addAttribute("range", range);
        model.addAttribute("summary", auditService.summary(range));
        model.addAttribute("ticketTypes", TicketType.values());
        model.addAttribute("filterParams", Map.of());
        addExportOptions(model, "summary", range);
        return SUMMARY_VIEW;
    }

    /** Lo que necesita la ventana de exportar: el periodo con el que empieza, las partes y los formatos. */
    private static void addExportOptions(Model model, String view, DateRange range) {
        model.addAttribute("exportView", view);
        model.addAttribute("exportRange", range);
        model.addAttribute("exportSections", EXPORT_SECTIONS);
        model.addAttribute("formats", ExportFormat.values());
    }

    /** Los filtros de la consulta, con el usuario del seudónimo. Un seudónimo que no es de nadie no encuentra nada. */
    private AuditFilter filter(AuditQuery query) {
        Long actorId = query.hasActor()
                ? auditService.actorId(query.actor().trim()).orElse(NOBODY)
                : null;
        return query.filter(actorId);
    }

    /** Vuelve a la página desde la que se exportaba, con los mismos filtros y un aviso. */
    private static ResponseEntity<byte[]> backWithError(AuditQuery query, String view, String errorKey,
                                                        HttpServletRequest request, HttpServletResponse response) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromPath(request.getContextPath())
                .path("summary".equals(view) ? "/audit/summary" : "/audit/log");
        if ("summary".equals(view)) {
            if (query.from() != null && query.to() != null && !query.invalidRange()) {
                uri.queryParam("from", query.from()).queryParam("to", query.to());
            }
        } else {
            query.params().forEach(uri::queryParam);
            if (query.params().isEmpty()) {
                uri.queryParam("size", WebConfig.DEFAULT_PAGE_SIZE);
            }
        }
        String location = uri.encode().build().toUriString();
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("exportErrorKey", errorKey);
        RequestContextUtils.saveOutputFlashMap(location, request, response);
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(URI.create(location)).build();
    }

    /** Solo las columnas que se pueden ordenar; si no queda ninguna, el orden por defecto. */
    static Sort validSort(Sort requested) {
        List<Sort.Order> valid = requested.stream()
                .filter(order -> AuditSortField.ofProperty(order.getProperty()).isPresent())
                .toList();
        return valid.isEmpty() ? DEFAULT_SORT : Sort.by(valid);
    }

    /** El orden de la tabla tal como viaja en el formulario de exportar: {@code propiedad,asc|desc}. */
    static Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.unsorted();
        }
        String[] parts = sort.split(",");
        Sort.Direction direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, parts[0].trim());
    }

    private static Map<AuditModule, List<AuditAction>> actionsByModule() {
        Map<AuditModule, List<AuditAction>> byModule = new LinkedHashMap<>();
        Arrays.stream(AuditModule.values()).forEach(module -> byModule.put(module, AuditAction.of(module)));
        return byModule;
    }
}

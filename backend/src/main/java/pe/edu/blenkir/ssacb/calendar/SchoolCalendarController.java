package pe.edu.blenkir.ssacb.calendar;
import pe.edu.blenkir.ssacb.config.*;
import pe.edu.blenkir.ssacb.security.*;
import pe.edu.blenkir.ssacb.common.*;
import pe.edu.blenkir.ssacb.identity.*;
import pe.edu.blenkir.ssacb.student.*;
import pe.edu.blenkir.ssacb.guardian.*;
import pe.edu.blenkir.ssacb.staff.*;
import pe.edu.blenkir.ssacb.academic.*;
import pe.edu.blenkir.ssacb.year.*;
import pe.edu.blenkir.ssacb.period.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.enrollment.*;
import pe.edu.blenkir.ssacb.evaluation.*;
import pe.edu.blenkir.ssacb.grade.*;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.attendance.*;
import pe.edu.blenkir.ssacb.schedule.*;
import pe.edu.blenkir.ssacb.calendar.*;
import pe.edu.blenkir.ssacb.finance.*;
import pe.edu.blenkir.ssacb.communication.*;
import pe.edu.blenkir.ssacb.reporting.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/calendar")
public class SchoolCalendarController {
    private final SchoolCalendarEventRepository events;
    private final AuditService audit;

    public SchoolCalendarController(SchoolCalendarEventRepository events, AuditService audit) {
        this.events=events;
        this.audit=audit;
    }

    public record EventInput(@NotBlank String title, String description,
                             @NotBlank String eventType,
                             @NotNull LocalDate startDate,
                             @NotNull LocalDate endDate,
                             boolean allDay) {}

    @GetMapping
    public List<SchoolCalendarEvent> list(@RequestParam(required=false) LocalDate start,
                                          @RequestParam(required=false) LocalDate end) {
        if(start==null || end==null) return events.findAll();
        if(end.isBefore(start)) throw new IllegalArgumentException("El rango de fechas es inválido.");
        return events.findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(end,start);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public SchoolCalendarEvent create(@Valid @RequestBody EventInput request, Authentication authentication) {
        validate(request);
        var event=SchoolCalendarEvent.builder()
                .title(request.title().trim())
                .description(request.description())
                .eventType(request.eventType().trim().toUpperCase())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .allDay(request.allDay())
                .createdBy(authentication.getName())
                .build();
        var saved=java.util.Objects.requireNonNull(events.save(java.util.Objects.requireNonNull(event)));
        audit.log(authentication.getName(),"CREAR","EVENTO_CALENDARIO",saved.getId());
        return saved;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public SchoolCalendarEvent update(@PathVariable Long id,
                                      @Valid @RequestBody EventInput request,
                                      Authentication authentication) {
        validate(request);
        var event=events.findById(java.util.Objects.requireNonNull(id)).orElseThrow(()->new IllegalArgumentException("Evento no encontrado."));
        event.setTitle(request.title().trim());
        event.setDescription(request.description());
        event.setEventType(request.eventType().trim().toUpperCase());
        event.setStartDate(request.startDate());
        event.setEndDate(request.endDate());
        event.setAllDay(request.allDay());
        var saved=events.save(event);
        audit.log(authentication.getName(),"ACTUALIZAR","EVENTO_CALENDARIO",saved.getId());
        return saved;
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public void delete(@PathVariable Long id, Authentication authentication) {
        Long safeId=java.util.Objects.requireNonNull(id);
        if(!events.existsById(safeId)) throw new IllegalArgumentException("Evento no encontrado.");
        events.deleteById(safeId);
        audit.log(authentication.getName(),"ELIMINAR","EVENTO_CALENDARIO",id);
    }

    private void validate(EventInput request) {
        if(request.endDate().isBefore(request.startDate()))
            throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial.");
        if(!Set.of("EXAMEN","REUNION","ACTIVIDAD","FERIADO","VACACIONES","NO_LABORABLE","INSTITUCIONAL")
                .contains(request.eventType().trim().toUpperCase()))
            throw new IllegalArgumentException("Tipo de evento inválido.");
    }
}

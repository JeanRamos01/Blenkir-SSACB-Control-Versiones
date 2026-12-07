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
import pe.edu.blenkir.ssacb.year.*;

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
import java.util.Objects;

@RestController
@RequestMapping("/api/calendar")
public class SchoolCalendarController {
    private final SchoolCalendarEventRepository events;
    private final AcademicYearRepository years;
    private final AcademicPeriodRepository periods;
    private final AuditService audit;

    public SchoolCalendarController(SchoolCalendarEventRepository events,AcademicYearRepository years,
                                    AcademicPeriodRepository periods,
                                    AuditService audit) {
        this.events=events;
        this.years=years;
        this.periods=periods;
        this.audit=audit;
    }

    public record EventInput(@NotBlank String title, String description,
                             @NotBlank String eventType,
                             @NotNull LocalDate startDate,
                             @NotNull LocalDate endDate,
                             boolean allDay,@NotNull Long academicYearId) {}
    public record EventDto(Long id,String title,String description,String eventType,LocalDate startDate,
                           LocalDate endDate,boolean allDay,String createdBy,Long academicYearId,Integer year) {}
    public record YearOption(Long id,Integer year,String status) {}
    public record PeriodOption(Long id,Integer number,String name,String status) {}

    private static EventDto dto(SchoolCalendarEvent event){
        return new EventDto(event.getId(),event.getTitle(),event.getDescription(),event.getEventType(),
                event.getStartDate(),event.getEndDate(),event.isAllDay(),event.getCreatedBy(),
                event.getAcademicYear()==null?null:event.getAcademicYear().getId(),
                event.getAcademicYear()==null?null:event.getAcademicYear().getYear());
    }

    @GetMapping("/years")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA','DOCENTE','ESTUDIANTE')")
    @Transactional(readOnly=true)
    public List<YearOption> years(){
        return years.findAll().stream()
                .sorted(java.util.Comparator.comparing((@org.springframework.lang.NonNull AcademicYear year)->year.getYear()).reversed())
                .map(year->new YearOption(year.getId(),year.getYear(),year.getStatus().name())).toList();
    }

    @GetMapping("/years/{yearId}/periods")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA','DOCENTE')")
    @Transactional(readOnly=true)
    public List<PeriodOption> periods(@PathVariable Long yearId){
        if(years.findById(Objects.requireNonNull(yearId)).isEmpty()){
            throw new IllegalArgumentException("Año escolar no encontrado.");
        }
        return periods.findByAcademicYear_IdOrderByNumberAsc(yearId).stream()
                .map(period->new PeriodOption(period.getId(),period.getNumber(),period.getName(),
                        period.getStatus().name())).toList();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA','DOCENTE','ESTUDIANTE')")
    @Transactional(readOnly=true)
    public List<EventDto> list(@RequestParam(required=false) Long academicYearId,
                               @RequestParam(required=false) LocalDate start,
                               @RequestParam(required=false) LocalDate end) {
        if(academicYearId==null){
            if(start==null||end==null)
                return events.findAll().stream().map(SchoolCalendarController::dto).toList();
            if(end.isBefore(start))throw new IllegalArgumentException("El rango de fechas es inválido.");
            return events.findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(end,start)
                    .stream().map(SchoolCalendarController::dto).toList();
        }
        if(years.findById(Objects.requireNonNull(academicYearId)).isEmpty())
            throw new IllegalArgumentException("Año escolar no encontrado.");
        if(start==null || end==null)
            return events.findByAcademicYear_IdOrderByStartDateAsc(academicYearId).stream()
                    .map(SchoolCalendarController::dto).toList();
        if(end.isBefore(start)) throw new IllegalArgumentException("El rango de fechas es inválido.");
        return events.findByAcademicYear_IdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(
                academicYearId,end,start).stream().map(SchoolCalendarController::dto).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public EventDto create(@Valid @RequestBody EventInput request, Authentication authentication) {
        var year=yearFor(request);
        var event=SchoolCalendarEvent.builder()
                .title(request.title().trim())
                .description(request.description())
                .eventType(request.eventType().trim().toUpperCase())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .allDay(request.allDay())
                .createdBy(authentication.getName())
                .academicYear(year)
                .build();
        var saved=java.util.Objects.requireNonNull(events.save(java.util.Objects.requireNonNull(event)));
        audit.log(authentication.getName(),"CREAR","EVENTO_CALENDARIO",saved.getId());
        return dto(saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public EventDto update(@PathVariable Long id,
                                      @Valid @RequestBody EventInput request,
                                      Authentication authentication) {
        var year=yearFor(request);
        var event=events.findById(java.util.Objects.requireNonNull(id)).orElseThrow(()->new IllegalArgumentException("Evento no encontrado."));
        event.setTitle(request.title().trim());
        event.setDescription(request.description());
        event.setEventType(request.eventType().trim().toUpperCase());
        event.setStartDate(request.startDate());
        event.setEndDate(request.endDate());
        event.setAllDay(request.allDay());
        event.setAcademicYear(year);
        var saved=events.save(event);
        audit.log(authentication.getName(),"ACTUALIZAR","EVENTO_CALENDARIO",saved.getId());
        return dto(saved);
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

    private AcademicYear yearFor(EventInput request) {
        if(request.endDate().isBefore(request.startDate()))
            throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial.");
        if(!Set.of("EXAMEN","REUNION","ACTIVIDAD","FERIADO","VACACIONES","NO_LABORABLE",
                "INSTITUCIONAL","SEMANA_LECTIVA","SEMANA_GESTION","FECHA_LIMITE_NOTAS","CIERRE_ACADEMICO")
                .contains(request.eventType().trim().toUpperCase()))
            throw new IllegalArgumentException("Tipo de evento inválido.");
        var year=years.findById(Objects.requireNonNull(request.academicYearId()))
                .orElseThrow(()->new IllegalArgumentException("Año escolar no encontrado."));
        if(request.startDate().isBefore(year.getStartDate())||request.endDate().isAfter(year.getEndDate()))
            throw new IllegalArgumentException("El evento debe quedar dentro del año escolar seleccionado.");
        return year;
    }
}

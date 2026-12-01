package pe.edu.blenkir.ssacb.period;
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
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/academic-periods")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AcademicPeriodController {
    private final AcademicYearRepository years;
    private final AcademicPeriodService service;
    private final AuditService audit;

    public AcademicPeriodController(AcademicYearRepository years, AcademicPeriodService service, AuditService audit) {
        this.years = years;
        this.service = service;
        this.audit = audit;
    }

    public record CreateYear(@NotNull Integer year,
                             @NotNull LocalDate startDate,
                             @NotNull LocalDate endDate) {}
    public record ConfigurePeriod(@NotNull LocalDate startDate,
                                  @NotNull LocalDate endDate) {}
    public record ClosePeriod(@NotBlank String reason) {}
    public record ReopenPeriod(@NotBlank String reason) {}

    @GetMapping("/years")
    public List<AcademicYear> years() {
        return years.findAll();
    }

    @PostMapping("/years")
    public AcademicYear createYear(@Valid @RequestBody CreateYear request) {
        return service.createYear(request.year(), request.startDate(), request.endDate());
    }

    @GetMapping("/years/{yearId}")
    public List<AcademicPeriod> periods(@PathVariable Long yearId) {
        if (years.findById(Objects.requireNonNull(yearId)).isEmpty()) {
            throw new IllegalArgumentException("Año escolar no encontrado.");
        }
        return service.periods(yearId);
    }

    @PutMapping("/{periodId}")
    public AcademicPeriod configure(@PathVariable Long periodId,
                                    @Valid @RequestBody ConfigurePeriod request) {
        return service.configurePeriod(periodId, request.startDate(), request.endDate());
    }

    @PostMapping("/{periodId}/open")
    public AcademicPeriod open(@PathVariable Long periodId, Authentication authentication) {
        return service.openPeriod(periodId, authentication.getName());
    }

    @PostMapping("/{periodId}/close")
    public AcademicPeriod close(@PathVariable Long periodId,
                                @Valid @RequestBody ClosePeriod request,
                                Authentication authentication) {
        return service.closePeriod(periodId, authentication.getName(), request.reason());
    }

    @PostMapping("/{periodId}/reopen")
    public AcademicPeriod reopen(@PathVariable Long periodId,
                                 @Valid @RequestBody ReopenPeriod request,
                                 Authentication authentication) {
        AcademicPeriod period = service.reopenPeriod(periodId, authentication.getName(), request.reason());
        audit.logWithReason(authentication.getName(), "REAPERTURA_PERIODO", "PERIODO_ACADEMICO", periodId, request.reason());
        return period;
    }
}

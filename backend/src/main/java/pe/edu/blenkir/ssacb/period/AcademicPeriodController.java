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
import pe.edu.blenkir.ssacb.common.AuditService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/academic-periods")
public class AcademicPeriodController {
    private final AcademicYearRepository years;
    private final AcademicPeriodService service;
    private final AcademicYearStructureService structures;
    private final AcademicPeriodWorkflowService workflow;
    private final AuditService audit;

    public AcademicPeriodController(AcademicYearRepository years,AcademicPeriodService service,
                                    AcademicYearStructureService structures,
                                    AcademicPeriodWorkflowService workflow,AuditService audit) {
        this.years = years;
        this.service = service;
        this.structures=structures;
        this.workflow=workflow;
        this.audit=audit;
    }

    public record CreateYear(@NotNull Integer year,
                             @NotNull LocalDate startDate,
                             @NotNull LocalDate endDate,
                             @NotBlank @Size(max=40) String educationLevel,
                             @Min(1) @Max(12) Integer periodCount) {}
    public record CopyStructure(@NotNull Long sourceYearId,boolean copyTeacherAssignments) {}
    public record ConfigurePeriod(@NotNull LocalDate startDate,
                                  @NotNull LocalDate endDate) {}
    public record ClosePeriod(@NotBlank String reason) {}
    public record ReopenPeriod(@NotBlank String reason) {}
    public record RankingMethodInput(@NotNull AcademicYear.RankingMethod method) {}
    public record AcademicYearSummary(Long id,Integer year,String educationLevel,LocalDate startDate,
                                      LocalDate endDate,String status,String rankingMethod) {}
    public record AcademicPeriodSummary(Long id,Integer number,String name,LocalDate startDate,
                                        LocalDate endDate,String status) {}

    @GetMapping("/years")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<AcademicYearSummary> years() {
        return years.findAll().stream()
                .map(AcademicPeriodController::yearSummary).toList();
    }

    @PostMapping("/years")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicYear createYear(@Valid @RequestBody CreateYear request) {
        return service.createYear(request.year(),request.startDate(),request.endDate(),
                request.educationLevel(),request.periodCount());
    }

    @PutMapping("/years/{yearId}/ranking-method")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicYearSummary configureRankingMethod(@PathVariable Long yearId,
            @Valid @RequestBody RankingMethodInput request,Authentication authentication) {
        AcademicYear year=years.findById(Objects.requireNonNull(yearId))
                .orElseThrow(() -> new IllegalArgumentException("Año escolar no encontrado."));
        AcademicYear.RankingMethod previous=year.getRankingMethod();
        year.setRankingMethod(request.method());
        AcademicYear saved=years.save(year);
        audit.logChange(authentication.getName(),"CONFIGURAR_METODO_RANKING","AÑO_ESCOLAR",yearId,
                java.util.Map.of("rankingMethod",previous.name()),
                java.util.Map.of("rankingMethod",saved.getRankingMethod().name()),null,null);
        return yearSummary(saved);
    }

    private static AcademicYearSummary yearSummary(AcademicYear year) {
        return new AcademicYearSummary(year.getId(),year.getYear(),year.getEducationLevel(),
                year.getStartDate(),year.getEndDate(),year.getStatus().name(),year.getRankingMethod().name());
    }

    private static AcademicPeriodSummary periodSummary(AcademicPeriod period) {
        return new AcademicPeriodSummary(period.getId(),period.getNumber(),period.getName(),
                period.getStartDate(),period.getEndDate(),period.getStatus().name());
    }

    @PostMapping("/years/{targetYearId}/copy-structure")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicYearStructureService.CopyResult copyStructure(@PathVariable Long targetYearId,
            @Valid @RequestBody CopyStructure request,Authentication authentication) {
        return structures.copyStructure(request.sourceYearId(),targetYearId,
                request.copyTeacherAssignments(),authentication.getName());
    }

    @GetMapping("/years/{yearId}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<AcademicPeriodSummary> periods(@PathVariable Long yearId) {
        if (years.findById(Objects.requireNonNull(yearId)).isEmpty()) {
            throw new IllegalArgumentException("Año escolar no encontrado.");
        }
        return service.periods(yearId).stream()
                .map(AcademicPeriodController::periodSummary)
                .toList();
    }

    @PutMapping("/{periodId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicPeriodSummary configure(@PathVariable Long periodId,
                                           @Valid @RequestBody ConfigurePeriod request,
                                           Authentication authentication) {
        return periodSummary(service.configurePeriod(periodId,request.startDate(),request.endDate(),
                authentication.getName()));
    }

    @PostMapping("/{periodId}/open")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicPeriodSummary open(@PathVariable Long periodId, Authentication authentication) {
        return periodSummary(service.openPeriod(periodId,authentication.getName()));
    }

    @PostMapping("/{periodId}/close")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicPeriodSummary close(@PathVariable Long periodId,
                                       @Valid @RequestBody ClosePeriod request,
                                       Authentication authentication) {
        return periodSummary(workflow.close(periodId,authentication.getName(),request.reason()));
    }

    @PostMapping("/{periodId}/reopen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicPeriodSummary reopen(@PathVariable Long periodId,
                                        @Valid @RequestBody ReopenPeriod request,
                                        Authentication authentication) {
        return periodSummary(workflow.reopen(periodId,authentication.getName(),request.reason()));
    }

    @GetMapping("/{periodId}/readiness")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicPeriodWorkflowService.Readiness readiness(@PathVariable Long periodId) {
        return workflow.readiness(periodId);
    }

    @GetMapping("/{periodId}/snapshots")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<AcademicPeriodWorkflowService.SnapshotDto> snapshots(@PathVariable Long periodId,
            @RequestParam(required=false) Long revision) {
        return workflow.snapshots(periodId,revision);
    }
}

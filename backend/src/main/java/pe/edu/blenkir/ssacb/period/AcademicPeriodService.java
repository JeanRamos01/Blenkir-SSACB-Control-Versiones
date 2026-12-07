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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@SuppressWarnings("null")
public class AcademicPeriodService {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final AcademicYearRepository years;
    private final AcademicPeriodRepository periods;
    private final AuditService audit;
    private final Clock clock;

    public AcademicPeriodService(AcademicYearRepository years,AcademicPeriodRepository periods,AuditService audit) {
        this.years = years;
        this.periods = periods;
        this.audit=audit;
        this.clock = Clock.system(LIMA);
    }

    @Transactional
    public AcademicYear createYear(Integer year, LocalDate startDate, LocalDate endDate) {
        return createYear(year,startDate,endDate,null,4);
    }

    @Transactional
    public AcademicYear createYear(Integer year, LocalDate startDate, LocalDate endDate,
                                   String educationLevel,Integer periodCount) {
        int configuredPeriods=periodCount==null?4:periodCount;
        if (year == null || startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Fechas o año escolar inválidos.");
        }
        if(configuredPeriods<1||configuredPeriods>12)
            throw new IllegalArgumentException("La cantidad de periodos debe estar entre 1 y 12.");
        if (years.findByYear(year).isPresent()) {
            throw new IllegalArgumentException("El año escolar ya existe.");
        }

        AcademicYear academicYear = AcademicYear.builder()
                .year(year)
                .educationLevel(educationLevel==null||educationLevel.isBlank()?null:educationLevel.trim())
                .startDate(startDate)
                .endDate(endDate)
                .status(AcademicYear.Status.PLANNING)
                .build();
        academicYear = Objects.requireNonNull(years.save(academicYear));

        long totalDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
        for (int number = 1; number <= configuredPeriods; number++) {
            long segmentStart = (totalDays * (number - 1)) / configuredPeriods;
            long segmentEnd = (totalDays * number) / configuredPeriods - 1;
            LocalDate periodStart = startDate.plusDays(segmentStart);
            LocalDate periodEnd = number == configuredPeriods ? endDate : startDate.plusDays(segmentEnd);
            if (periodEnd.isBefore(periodStart)) {
                throw new IllegalArgumentException("Las fechas del año no permiten la cantidad de periodos configurada.");
            }
            AcademicPeriod period = Objects.requireNonNull(AcademicPeriod.builder()
                    .academicYear(academicYear)
                    .number(number)
                    .name("Periodo " + number)
                    .startDate(periodStart)
                    .endDate(periodEnd)
                    .status(AcademicPeriod.Status.SCHEDULED)
                    .build());
            periods.save(Objects.requireNonNull(period));
        }
        return academicYear;
    }

    @Transactional
    public AcademicPeriod configurePeriod(Long periodId,LocalDate startDate,LocalDate endDate,String username) {
        AcademicPeriod period = periods.findByIdForUpdate(Objects.requireNonNull(periodId))
                .orElseThrow(() -> new IllegalArgumentException("Periodo académico no encontrado."));
        validatePeriodDates(period, startDate, endDate);
        var before=Map.of("inicio",period.getStartDate(),"fin",period.getEndDate());
        period.setStartDate(startDate);
        period.setEndDate(endDate);
        var saved=periods.save(period);
        audit.logChange(username,"CONFIGURAR_PERIODO","PERIODO_ACADEMICO",periodId,before,
                Map.of("inicio",saved.getStartDate(),"fin",saved.getEndDate()),null,username);
        return saved;
    }

    @Transactional
    public AcademicPeriod openPeriod(Long periodId, String username) {
        AcademicPeriod period = periods.findByIdForUpdate(Objects.requireNonNull(periodId))
                .orElseThrow(() -> new IllegalArgumentException("Periodo académico no encontrado."));
        var previousStatus=period.getStatus();
        if(previousStatus!=AcademicPeriod.Status.SCHEDULED)
            throw new IllegalArgumentException("Solo se puede abrir un periodo programado; use la reapertura autorizada si ya fue cerrado.");
        if (!LocalDate.now(clock).isBefore(period.getStartDate()) && !LocalDate.now(clock).isAfter(period.getEndDate())) {
            period.setStatus(AcademicPeriod.Status.OPEN);
            period.setReopenedForCorrection(false);
            if (period.getAcademicYear().getStatus() == AcademicYear.Status.PLANNING) {
                period.getAcademicYear().setStatus(AcademicYear.Status.ACTIVE);
                years.save(Objects.requireNonNull(period.getAcademicYear()));
            }
            var opened=Objects.requireNonNull(periods.save(period));
            audit.logChange(username,"ABRIR_PERIODO","PERIODO_ACADEMICO",periodId,
                    Map.of("estado",previousStatus.name()),Map.of("estado",opened.getStatus().name()),null,username);
            return opened;
        }
        throw new IllegalArgumentException("El periodo no corresponde a la fecha actual.");
    }

    public boolean canWrite(AcademicPeriod period) {
        return period != null && period.isWritable(LocalDate.now(clock));
    }

    public List<AcademicPeriod> periods(Long academicYearId) {
        return periods.findByAcademicYear_IdOrderByNumberAsc(academicYearId);
    }

    private void validatePeriodDates(AcademicPeriod period, LocalDate startDate, LocalDate endDate) {
        AcademicYear year = period.getAcademicYear();
        if (period.getStatus() == AcademicPeriod.Status.CLOSED) {
            throw new IllegalArgumentException("No se puede modificar un periodo cerrado.");
        }
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Fechas de periodo inválidas.");
        }
        if (startDate.isBefore(year.getStartDate()) || endDate.isAfter(year.getEndDate())) {
            throw new IllegalArgumentException("El periodo debe quedar dentro del año escolar.");
        }
        for (AcademicPeriod other : periods.findByAcademicYear_IdOrderByNumberAsc(year.getId())) {
            if (!other.getId().equals(period.getId())
                    && startDate.isBefore(other.getEndDate().plusDays(1))
                    && endDate.isAfter(other.getStartDate().minusDays(1))) {
                throw new IllegalArgumentException("Las fechas se superponen con otro periodo.");
            }
        }
    }
}

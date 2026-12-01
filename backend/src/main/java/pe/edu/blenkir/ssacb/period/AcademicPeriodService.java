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
import java.util.Objects;

@Service
@SuppressWarnings("null")
public class AcademicPeriodService {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final AcademicYearRepository years;
    private final AcademicPeriodRepository periods;
    private final Clock clock;

    public AcademicPeriodService(AcademicYearRepository years, AcademicPeriodRepository periods) {
        this.years = years;
        this.periods = periods;
        this.clock = Clock.system(LIMA);
    }

    @Transactional
    public AcademicYear createYear(Integer year, LocalDate startDate, LocalDate endDate) {
        if (year == null || startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Fechas o año escolar inválidos.");
        }
        if (years.findByYear(year).isPresent()) {
            throw new IllegalArgumentException("El año escolar ya existe.");
        }

        AcademicYear academicYear = AcademicYear.builder()
                .year(year)
                .startDate(startDate)
                .endDate(endDate)
                .status(AcademicYear.Status.PLANNING)
                .build();
        academicYear = Objects.requireNonNull(years.save(academicYear));

        long totalDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
        for (int number = 1; number <= 4; number++) {
            long segmentStart = (totalDays * (number - 1)) / 4;
            long segmentEnd = (totalDays * number) / 4 - 1;
            LocalDate periodStart = startDate.plusDays(segmentStart);
            LocalDate periodEnd = number == 4 ? endDate : startDate.plusDays(segmentEnd);
            if (periodEnd.isBefore(periodStart)) {
                throw new IllegalArgumentException("Las fechas del año no permiten cuatro periodos.");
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
    public AcademicPeriod configurePeriod(Long periodId, LocalDate startDate, LocalDate endDate) {
        AcademicPeriod period = periods.findByIdForUpdate(Objects.requireNonNull(periodId))
                .orElseThrow(() -> new IllegalArgumentException("Periodo académico no encontrado."));
        validatePeriodDates(period, startDate, endDate);
        period.setStartDate(startDate);
        period.setEndDate(endDate);
        return periods.save(period);
    }

    @Transactional
    public AcademicPeriod openPeriod(Long periodId, String username) {
        AcademicPeriod period = periods.findByIdForUpdate(Objects.requireNonNull(periodId))
                .orElseThrow(() -> new IllegalArgumentException("Periodo académico no encontrado."));
        if (!LocalDate.now(clock).isBefore(period.getStartDate()) && !LocalDate.now(clock).isAfter(period.getEndDate())) {
            period.setStatus(AcademicPeriod.Status.OPEN);
            if (period.getAcademicYear().getStatus() == AcademicYear.Status.PLANNING) {
                period.getAcademicYear().setStatus(AcademicYear.Status.ACTIVE);
                years.save(Objects.requireNonNull(period.getAcademicYear()));
            }
            return Objects.requireNonNull(periods.save(period));
        }
        throw new IllegalArgumentException("El periodo no corresponde a la fecha actual.");
    }

    @Transactional
    public AcademicPeriod closePeriod(Long periodId, String username, String reason) {
        AcademicPeriod period = periods.findByIdForUpdate(Objects.requireNonNull(periodId))
                .orElseThrow(() -> new IllegalArgumentException("Periodo académico no encontrado."));
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El cierre anticipado requiere una justificación.");
        }
        period.setStatus(AcademicPeriod.Status.CLOSED);
        period.setClosedAt(LocalDateTime.now(clock));
        period.setClosedBy(username);
        return periods.save(period);
    }

    @Transactional
    public int closeExpiredPeriods() {
        LocalDate today = LocalDate.now(clock);
        int closed = 0;
        for (AcademicPeriod period : periods.findByStatusAndEndDateLessThan(AcademicPeriod.Status.OPEN, today)) {
            period.setStatus(AcademicPeriod.Status.CLOSED);
            period.setClosedAt(LocalDateTime.now(clock));
            period.setClosedBy("SYSTEM");
            periods.save(period);
            closed++;
        }
        return closed;
    }

    @Transactional
    public AcademicPeriod reopenPeriod(Long periodId, String username, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("La reapertura requiere un motivo obligatorio.");
        }
        AcademicPeriod period = periods.findByIdForUpdate(Objects.requireNonNull(periodId))
                .orElseThrow(() -> new IllegalArgumentException("Periodo académico no encontrado."));
        if (period.getStatus() != AcademicPeriod.Status.CLOSED) {
            throw new IllegalArgumentException("Solo puede reabrirse un periodo cerrado.");
        }
        period.setStatus(AcademicPeriod.Status.OPEN);
        period.setClosedAt(null);
        period.setClosedBy(null);
        return Objects.requireNonNull(periods.save(period));
    }

    public boolean canWrite(AcademicPeriod period) {
        if (period == null) return false;
        LocalDate today = LocalDate.now(clock);
        if (period.getStatus() == AcademicPeriod.Status.OPEN && today.isAfter(period.getEndDate())) {
            closePeriod(period.getId(), "SYSTEM", "Cierre automático por fecha de finalización.");
            return false;
        }
        return period.isWritable(today);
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

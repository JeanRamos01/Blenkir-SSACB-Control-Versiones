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

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SuppressWarnings("null")
class AcademicPeriodServiceTest {
    private final AcademicYearRepository years = mock(AcademicYearRepository.class);
    private final AcademicPeriodRepository periods = mock(AcademicPeriodRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final AcademicPeriodService service = new AcademicPeriodService(years, periods,audit);

    @Test
    void createsExactlyFourPeriodsForAnAcademicYear() {
        when(years.findByYear(2026)).thenReturn(Optional.empty());
        when(years.save(any(AcademicYear.class))).thenAnswer(invocation -> {
            AcademicYear year = invocation.getArgument(0);
            year.setId(10L);
            return year;
        });
        when(periods.save(any(AcademicPeriod.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AcademicYear year = service.createYear(2026,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 12, 18));

        verify(periods, times(4)).save(any(AcademicPeriod.class));
        assertEquals(2026, year.getYear());
    }

    @Test
    void configuredPeriodCountUsesTheFullSchoolYearRange() {
        when(years.findByYear(2026)).thenReturn(Optional.empty());
        when(years.save(any(AcademicYear.class))).thenAnswer(invocation -> {
            AcademicYear year = invocation.getArgument(0);
            year.setId(10L);
            return year;
        });
        when(periods.save(any(AcademicPeriod.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.createYear(2026,LocalDate.of(2026,3,1),LocalDate.of(2026,12,18),"EBR",3);

        var savedPeriods=org.mockito.ArgumentCaptor.forClass(AcademicPeriod.class);
        verify(periods,times(3)).save(savedPeriods.capture());
        assertEquals(LocalDate.of(2026,12,18),savedPeriods.getAllValues().get(2).getEndDate());
    }

    @Test
    void rejectsClosedPeriodModification() {
        AcademicPeriod period = AcademicPeriod.builder()
                .id(3L)
                .number(3)
                .startDate(LocalDate.of(2026, 8, 1))
                .endDate(LocalDate.of(2026, 10, 31))
                .status(AcademicPeriod.Status.CLOSED)
                .academicYear(AcademicYear.builder()
                        .id(10L)
                        .startDate(LocalDate.of(2026, 3, 1))
                        .endDate(LocalDate.of(2026, 12, 18))
                        .build())
                .build();
        when(periods.findById(3L)).thenReturn(Optional.of(period));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.configurePeriod(3L,
                        LocalDate.of(2026, 8, 1),
                        LocalDate.of(2026, 10, 31),"admin"));
    }

    @Test
    void expiredOpenPeriodIsReadOnlyUntilAuthorizedReopening(){
        AcademicPeriod period=AcademicPeriod.builder().status(AcademicPeriod.Status.OPEN)
                .startDate(LocalDate.now(java.time.ZoneId.of("America/Lima")).minusMonths(2))
                .endDate(LocalDate.now(java.time.ZoneId.of("America/Lima")).minusDays(1)).build();

        assertFalse(service.canWrite(period));
        assertEquals(AcademicPeriod.Status.OPEN,period.getStatus());
    }

    @Test
    void cannotUseOpenEndpointToBypassAuthorizedReopening(){
        AcademicPeriod period=AcademicPeriod.builder().id(8L).status(AcademicPeriod.Status.CLOSED).build();
        when(periods.findByIdForUpdate(8L)).thenReturn(Optional.of(period));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                ()->service.openPeriod(8L,"admin"));

        verify(periods,never()).save(any(AcademicPeriod.class));
    }
}

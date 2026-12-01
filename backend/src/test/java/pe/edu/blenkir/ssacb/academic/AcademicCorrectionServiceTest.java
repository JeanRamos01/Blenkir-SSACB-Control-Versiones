package pe.edu.blenkir.ssacb.academic;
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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SuppressWarnings("null")
class AcademicCorrectionServiceTest {
    private final AcademicCorrectionRequestRepository requests = mock(AcademicCorrectionRequestRepository.class);
    private final AcademicHistoryRepository history = mock(AcademicHistoryRepository.class);
    private final GradeRepository grades = mock(GradeRepository.class);
    private final CompetencyResultRepository results = mock(CompetencyResultRepository.class);
    private final TeacherRepository teachers = mock(TeacherRepository.class);
    private final AcademicCorrectionService service =
            new AcademicCorrectionService(requests, history, grades, results, teachers);

    @Test
    void approvingNumericCorrectionUpdatesGradeAndCreatesHistory() {
        Grade grade = Grade.builder().id(50L).nota(10.0).build();
        AcademicCorrectionRequest request = AcademicCorrectionRequest.builder()
                .id(7L)
                .recordType(AcademicCorrectionRequest.RecordType.NUMERIC)
                .recordId(50L)
                .requestedBy("docente")
                .reason("Error de digitación")
                .previousValue("10.0")
                .proposedValue("15.00")
                .status(AcademicCorrectionRequest.Status.PENDING)
                .build();

        when(requests.findById(7L)).thenReturn(Optional.of(request));
        when(grades.findById(50L)).thenReturn(Optional.of(grade));
        when(grades.save(any(Grade.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(requests.save(any(AcademicCorrectionRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.approve(7L, "Corregido", "admin");

        assertEquals(15.0, grade.getNota());
        verify(history).save(argThat(entry ->
                entry.getRecordType().equals("NUMERIC")
                        && "15.00".equals(entry.getNewValue())
                        && "admin".equals(entry.getApprovedBy())));
        verify(requests).save(request);
    }
}

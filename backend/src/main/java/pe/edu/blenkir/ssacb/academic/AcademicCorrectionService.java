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

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

@Service
public class AcademicCorrectionService {
    private final AcademicCorrectionRequestRepository requests;
    private final AcademicHistoryRepository history;
    private final GradeRepository grades;
    private final CompetencyResultRepository results;
    private final TeacherRepository teachers;

    public AcademicCorrectionService(AcademicCorrectionRequestRepository requests,
                                     AcademicHistoryRepository history,
                                     GradeRepository grades,
                                     CompetencyResultRepository results,
                                     TeacherRepository teachers) {
        this.requests = requests;
        this.history = history;
        this.grades = grades;
        this.results = results;
        this.teachers = teachers;
    }

    @Transactional
    public AcademicCorrectionRequest requestNumericCorrection(Long gradeId, String proposedValue,
                                                               String reason, String username) {
        Grade grade = grades.findById(java.util.Objects.requireNonNull(gradeId))
                .orElseThrow(() -> new IllegalArgumentException("Nota no encontrada."));
        if(grade.getEvaluation().getAcademicPeriod()==null||
                grade.getEvaluation().getAcademicPeriod().getStatus()!=AcademicPeriod.Status.CLOSED)
            throw new IllegalArgumentException("Solo se pueden corregir notas de periodos cerrados.");
        var teacher=teachers.findByUser_Username(username)
                .orElseThrow(()->new IllegalArgumentException("Docente no encontrado."));
        var course=grade.getEvaluation().getCourse();
        if(!teacher.isActivo()||course.getTeacher()==null||!java.util.Objects.equals(course.getTeacher().getId(),teacher.getId()))
            throw new IllegalArgumentException("No puede solicitar correcciones para otro curso.");
        double proposed;
        try {
            proposed = Double.parseDouble(proposedValue);
        } catch (Exception ex) {
            throw new IllegalArgumentException("El valor propuesto no es una nota válida.");
        }
        if (proposed < 0 || proposed > 20) {
            throw new IllegalArgumentException("La nota debe estar entre 0 y 20.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El motivo de corrección es obligatorio.");
        }
        AcademicCorrectionRequest request = java.util.Objects.requireNonNull(AcademicCorrectionRequest.builder()
                .recordType(AcademicCorrectionRequest.RecordType.NUMERIC)
                .recordId(gradeId)
                .requestedBy(username)
                .reason(reason.trim())
                .previousValue(String.valueOf(grade.getNota()))
                .proposedValue(String.format(Locale.US, "%.2f", proposed))
                .status(AcademicCorrectionRequest.Status.PENDING)
                .createdAt(LocalDateTime.now())
                .build());
        return java.util.Objects.requireNonNull(requests.save(request));
    }

    @Transactional
    public AcademicCorrectionRequest requestCompetencyCorrection(Long resultId, String proposedValue,
                                                                  String reason, String username) {
        CompetencyResult result = results.findById(java.util.Objects.requireNonNull(resultId))
                .orElseThrow(() -> new IllegalArgumentException("Resultado por competencias no encontrado."));
        if(result.getAcademicPeriod()==null||
                result.getAcademicPeriod().getStatus()!=AcademicPeriod.Status.CLOSED)
            throw new IllegalArgumentException("Solo se pueden corregir resultados de periodos cerrados.");
        var teacher=teachers.findByUser_Username(username)
                .orElseThrow(()->new IllegalArgumentException("Docente no encontrado."));
        var course=result.getCompetency().getCourse();
        if(!teacher.isActivo()||course.getTeacher()==null||!java.util.Objects.equals(course.getTeacher().getId(),teacher.getId()))
            throw new IllegalArgumentException("No puede solicitar correcciones para otro curso.");
        String proposed = proposedValue == null ? "" : proposedValue.toUpperCase(Locale.ROOT);
        if (!Set.of("AD", "A", "B", "C").contains(proposed)) {
            throw new IllegalArgumentException("El nivel propuesto debe ser AD, A, B o C.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El motivo de corrección es obligatorio.");
        }
        AcademicCorrectionRequest request = java.util.Objects.requireNonNull(AcademicCorrectionRequest.builder()
                .recordType(AcademicCorrectionRequest.RecordType.COMPETENCY)
                .recordId(resultId)
                .requestedBy(username)
                .reason(reason.trim())
                .previousValue(result.getNivel())
                .proposedValue(proposed)
                .status(AcademicCorrectionRequest.Status.PENDING)
                .createdAt(LocalDateTime.now())
                .build());
        return java.util.Objects.requireNonNull(requests.save(request));
    }

    @Transactional
    public AcademicCorrectionRequest approve(Long requestId, String adminResponse, String adminUsername) {
        AcademicCorrectionRequest request = getPending(requestId);
        if (request.getRecordType() == AcademicCorrectionRequest.RecordType.NUMERIC) {
            Grade grade = grades.findById(java.util.Objects.requireNonNull(request.getRecordId()))
                    .orElseThrow(() -> new IllegalArgumentException("Nota no encontrada."));
            double previous = grade.getNota();
            grade.setNota(Double.parseDouble(request.getProposedValue()));
            grades.save(grade);
            saveHistory("NUMERIC", grade.getId(), String.valueOf(previous),
                    request.getProposedValue(), request.getId(), adminUsername,
                    request.getReason(), adminUsername);
        } else {
            CompetencyResult result = results.findById(java.util.Objects.requireNonNull(request.getRecordId()))
                    .orElseThrow(() -> new IllegalArgumentException("Resultado no encontrado."));
            String previous = result.getNivel();
            result.setNivel(request.getProposedValue());
            results.save(result);
            saveHistory("COMPETENCY", result.getId(), previous,
                    request.getProposedValue(), request.getId(), adminUsername,
                    request.getReason(), adminUsername);
        }
        request.setStatus(AcademicCorrectionRequest.Status.APPROVED);
        request.setReviewedBy(adminUsername);
        request.setReviewedAt(LocalDateTime.now());
        request.setAdminResponse(adminResponse);
        return requests.save(request);
    }

    @Transactional
    public AcademicCorrectionRequest reject(Long requestId, String adminResponse, String adminUsername) {
        AcademicCorrectionRequest request = getPending(requestId);
        request.setStatus(AcademicCorrectionRequest.Status.REJECTED);
        request.setReviewedBy(adminUsername);
        request.setReviewedAt(LocalDateTime.now());
        request.setAdminResponse(adminResponse);
        return requests.save(request);
    }

    public Page<AcademicCorrectionRequest> pending(Pageable pageable) {
        return requests.findByStatus(AcademicCorrectionRequest.Status.PENDING, java.util.Objects.requireNonNull(pageable));
    }

    public Page<AcademicCorrectionRequest> mine(String username, Pageable pageable) {
        return requests.findByRequestedBy(username, java.util.Objects.requireNonNull(pageable));
    }

    public Page<AcademicHistory> history(String recordType, Long recordId, Pageable pageable) {
        return history.findByRecordTypeAndRecordId(recordType, java.util.Objects.requireNonNull(recordId), java.util.Objects.requireNonNull(pageable));
    }

    private AcademicCorrectionRequest getPending(Long requestId) {
        AcademicCorrectionRequest request = requests.findById(java.util.Objects.requireNonNull(requestId))
                .orElseThrow(() -> new IllegalArgumentException("Solicitud no encontrada."));
        if (request.getStatus() != AcademicCorrectionRequest.Status.PENDING) {
            throw new IllegalArgumentException("La solicitud ya fue revisada.");
        }
        return request;
    }

    private void saveHistory(String recordType, Long recordId, String previousValue, String newValue,
                             Long correctionRequestId, String responsibleUser, String reason,
                             String approvedBy) {
        AcademicHistory entry = java.util.Objects.requireNonNull(AcademicHistory.builder()
                .recordType(recordType)
                .recordId(recordId)
                .previousValue(previousValue)
                .newValue(newValue)
                .responsibleUser(responsibleUser)
                .eventAt(LocalDateTime.now())
                .reason(reason)
                .correctionRequestId(correctionRequestId)
                .approvedBy(approvedBy)
                .build());
        history.save(java.util.Objects.requireNonNull(entry));
    }
}

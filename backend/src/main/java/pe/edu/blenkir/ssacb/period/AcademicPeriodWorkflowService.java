package pe.edu.blenkir.ssacb.period;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.blenkir.ssacb.academic.AcademicHistory;
import pe.edu.blenkir.ssacb.academic.AcademicHistoryRepository;
import pe.edu.blenkir.ssacb.common.*;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.enrollment.*;
import pe.edu.blenkir.ssacb.evaluation.*;
import pe.edu.blenkir.ssacb.grade.*;
import pe.edu.blenkir.ssacb.staff.*;
import java.time.*;
import java.util.*;

@Service
public class AcademicPeriodWorkflowService {
    private static final ZoneId LIMA=ZoneId.of("America/Lima");
    private final AcademicPeriodRepository periods;
    private final AcademicPeriodCourseSubmissionRepository submissions;
    private final AcademicPeriodSnapshotRepository snapshots;
    private final CourseRepository courses;
    private final TeacherRepository teachers;
    private final EnrollmentRepository enrollments;
    private final EvaluationRepository evaluations;
    private final GradeRepository grades;
    private final CompetencyRepository competencies;
    private final CompetencyResultRepository results;
    private final AuditService audit;
    private final ObjectMapper objectMapper;

    public AcademicPeriodWorkflowService(AcademicPeriodRepository periods,
            AcademicPeriodCourseSubmissionRepository submissions,AcademicPeriodSnapshotRepository snapshots,
            CourseRepository courses,TeacherRepository teachers,EnrollmentRepository enrollments,
            EvaluationRepository evaluations,GradeRepository grades,CompetencyRepository competencies,
            CompetencyResultRepository results,AuditService audit,ObjectMapper objectMapper) {
        this.periods=periods;this.submissions=submissions;this.snapshots=snapshots;this.courses=courses;
        this.teachers=teachers;this.enrollments=enrollments;this.evaluations=evaluations;
        this.grades=grades;this.competencies=competencies;this.results=results;this.audit=audit;
        this.objectMapper=objectMapper;
    }

    public record CourseReadiness(Long courseId,String course,String teacher,boolean submitted,
            int missingGrades,int missingCompetencyResults,String status) {}
    public record Readiness(Long periodId,String period,int courses,int submissions,int missingGrades,
            int missingCompetencyResults,List<CourseReadiness> details,boolean ready) {}
    public record SubmissionDto(Long id,Long periodId,Long courseId,String course,String submittedBy,
            LocalDateTime submittedAt) {}
    public record SubmissionStatusDto(Long courseId,boolean submitted,LocalDateTime submittedAt) {}
    public record SnapshotDto(Long id,String recordType,Long sourceId,Long studentId,Long courseId,
            Long closureRevision,String value,LocalDateTime capturedAt,String capturedBy) {}

    private AcademicPeriod period(Long periodId,boolean lock){
        return (lock?periods.findByIdForUpdate(Objects.requireNonNull(periodId))
                    :periods.findById(Objects.requireNonNull(periodId)))
                .orElseThrow(()->new IllegalArgumentException("Periodo académico no encontrado."));
    }

    private boolean isTeacher(Authentication auth){
        return auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_DOCENTE"));
    }

    private Teacher teacher(Authentication auth){
        return teachers.findByUser_Username(auth.getName())
                .orElseThrow(()->new IllegalArgumentException("Docente no encontrado."));
    }

    @Transactional(readOnly=true)
    public Readiness readiness(Long periodId){
        return readinessFor(period(periodId,false));
    }

    private Readiness readinessFor(AcademicPeriod period){
        var activeCourses=courses.findByAcademicYear_IdAndActivoTrue(period.getAcademicYear().getId());
        var submittedCourses=submissions.findByAcademicPeriod_IdAndCurrentTrue(period.getId()).stream()
                .map(item->item.getCourse().getId()).collect(java.util.stream.Collectors.toSet());
        int missingGrades=0,missingCompetencies=0;
        var details=new ArrayList<CourseReadiness>();
        for(var course:activeCourses){
            int courseMissingGrades=countMissingGrades(course,period);
            int courseMissingCompetencies=countMissingCompetencyResults(course,period);
            missingGrades+=courseMissingGrades;
            missingCompetencies+=courseMissingCompetencies;
            boolean submitted=submittedCourses.contains(course.getId());
            String teacherName=course.getTeacher()==null?null:
                    course.getTeacher().getNombres()+" "+course.getTeacher().getApellidos();
            String status=course.getTeacher()==null||!course.getTeacher().isActivo()?"SIN_DOCENTE":
                    courseMissingGrades>0||courseMissingCompetencies>0?"REGISTROS_PENDIENTES":
                    submitted?"CONFIRMADO":"PENDIENTE_CONFIRMACION";
            details.add(new CourseReadiness(course.getId(),course.getNombre(),teacherName,submitted,
                    courseMissingGrades,courseMissingCompetencies,status));
        }
        int submissionCount=(int)details.stream().filter(detail->java.util.Objects.requireNonNull(detail).submitted()).count();
        boolean ready=details.stream().allMatch(item->item.status().equals("CONFIRMADO"));
        return new Readiness(period.getId(),period.getName(),activeCourses.size(),submissionCount,
                missingGrades,missingCompetencies,List.copyOf(details),ready);
    }

    private int countMissingGrades(Course course,AcademicPeriod period){
        var roster=enrollments.findByCourse_IdAndActivoTrue(course.getId());
        int missing=0;
        for(var evaluation:evaluations.findByCourse_IdAndAcademicPeriod_Id(course.getId(),period.getId()))
            for(var enrollment:roster)
                if(grades.findByEvaluation_IdAndStudent_Id(evaluation.getId(),
                        Objects.requireNonNull(enrollment).getStudent().getId()).isEmpty())missing++;
        return missing;
    }

    private int countMissingCompetencyResults(Course course,AcademicPeriod period){
        var roster=enrollments.findByCourse_IdAndActivoTrue(course.getId());
        int missing=0;
        for(var competency:competencies.findByCourse_IdAndActivoTrue(course.getId()))
            for(var enrollment:roster)
                if(results.findByCompetency_IdAndStudent_IdAndAcademicPeriod_Id(competency.getId(),
                        Objects.requireNonNull(enrollment).getStudent().getId(),period.getId()).isEmpty())missing++;
        return missing;
    }

    @Transactional
    public SubmissionDto submitCourse(Long periodId,Long courseId,Authentication auth){
        var period=period(periodId,true);
        if(period.getStatus()!=AcademicPeriod.Status.OPEN)
            throw new IllegalArgumentException("Solo se puede confirmar el registro de un periodo abierto.");
        if(!period.isWritable(LocalDate.now(LIMA)))
            throw new ConflictException("El plazo de registro del periodo ya terminó.");
        if(!isTeacher(auth))throw new AccessDeniedException("Solo el docente asignado puede confirmar sus registros.");
        var teacher=teacher(auth);
        if(!teacher.isActivo())throw new AccessDeniedException("La cuenta docente está inactiva.");
        var course=courses.findById(Objects.requireNonNull(courseId))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado."));
        if(!course.isActivo()||course.getTeacher()==null
                ||!Objects.equals(course.getTeacher().getId(),teacher.getId())
                ||course.getAcademicYear()==null
                ||!Objects.equals(course.getAcademicYear().getId(),period.getAcademicYear().getId()))
            throw new AccessDeniedException("El curso no está asignado al docente en este año escolar.");
        if(countMissingGrades(course,period)>0||countMissingCompetencyResults(course,period)>0)
            throw new IllegalArgumentException("Complete las calificaciones y resultados por competencias pendientes antes de confirmar el periodo.");
        var existing=submissions.findByAcademicPeriod_IdAndCourse_IdAndCurrentTrue(periodId,courseId);
        if(existing.isPresent())return submissionDto(existing.get());
        var saved=submissions.save(Objects.requireNonNull(AcademicPeriodCourseSubmission.builder()
                .academicPeriod(period).course(course).submittedBy(auth.getName())
                .submittedAt(LocalDateTime.now(LIMA)).current(true).build()));
        audit.logChange(auth.getName(),"CONFIRMAR_REGISTRO_DOCENTE","PERIODO_ACADEMICO",
                periodId,null,Map.of("cursoId",course.getId(),"confirmado",true),null,null);
        return submissionDto(saved);
    }

    private SubmissionDto submissionDto(AcademicPeriodCourseSubmission item){
        return new SubmissionDto(item.getId(),item.getAcademicPeriod().getId(),item.getCourse().getId(),
                item.getCourse().getNombre(),item.getSubmittedBy(),item.getSubmittedAt());
    }

    @Transactional(readOnly=true)
    public List<SubmissionStatusDto> mySubmissions(Long periodId,Authentication auth){
        if(!isTeacher(auth))throw new AccessDeniedException("Solo el docente puede consultar sus confirmaciones.");
        var period=period(periodId,false);
        var teacher=teacher(auth);
        var assignedCourseIds=courses.findByTeacher_IdAndActivoTrue(teacher.getId()).stream()
                .filter(course->course.getAcademicYear()!=null
                        &&Objects.equals(course.getAcademicYear().getId(),period.getAcademicYear().getId()))
                .map(course->java.util.Objects.requireNonNull(course).getId()).collect(java.util.stream.Collectors.toSet());
        return submissions.findByAcademicPeriod_IdAndCurrentTrue(periodId).stream()
                .filter(item->assignedCourseIds.contains(item.getCourse().getId()))
                .map(item->new SubmissionStatusDto(item.getCourse().getId(),true,item.getSubmittedAt()))
                .toList();
    }

    @Transactional
    public AcademicPeriod close(Long periodId,String username,String reason){
        var period=period(periodId,true);
        if(period.getStatus()!=AcademicPeriod.Status.OPEN)
            throw new IllegalArgumentException("Solo se puede cerrar un periodo abierto.");
        if(reason==null||reason.isBlank())
            throw new IllegalArgumentException("El cierre requiere un motivo obligatorio.");
        var readiness=readinessFor(period);
        if(!readiness.ready())
            throw new ConflictException("No se puede cerrar el periodo: faltan confirmaciones docentes o registros académicos.");
        long revision=period.getClosureRevision()+1;
        LocalDateTime now=LocalDateTime.now(LIMA);
        for(var course:courses.findByAcademicYear_IdAndActivoTrue(period.getAcademicYear().getId())){
            for(var evaluation:evaluations.findByCourse_IdAndAcademicPeriod_Id(course.getId(),periodId)){
                for(var grade:grades.findByEvaluation_Id(evaluation.getId())){
                    var value=new LinkedHashMap<String,Object>();
                    value.put("nota",grade.getNota());
                    value.put("observacion",grade.getObservacion());
                    value.put("evaluacion",evaluation.getNombre());
                    saveSnapshot(period,revision,"NUMERIC",grade.getId(),grade.getStudent(),course,
                            value,now,username);
                }
            }
        }
        for(var result:results.findByAcademicPeriod_Id(periodId)){
            var course=result.getCompetency().getCourse();
            saveSnapshot(period,revision,"COMPETENCY",result.getId(),result.getStudent(),course,
                    Map.of("nivel",result.getNivel(),"conclusion",Objects.toString(result.getConclusion(),""),
                            "fortalezas",Objects.toString(result.getFortalezas(),""),
                            "dificultades",Objects.toString(result.getDificultades(),""),
                            "aspectosMejora",Objects.toString(result.getAspectosMejora(),""),
                            "sugerencias",Objects.toString(result.getSugerencias(),""),
                            "recomendaciones",Objects.toString(result.getRecomendaciones(),""),
                            "evidencias",Objects.toString(result.getEvidencias(),""),
                            "avance",Objects.toString(result.getAvance(),"")),now,username);
        }
        var previous=period.getStatus();
        period.setStatus(AcademicPeriod.Status.CLOSED);
        period.setClosedAt(now);period.setClosedBy(username);period.setClosureRevision(revision);
        period.setReopenedForCorrection(false);
        var closed=periods.saveAndFlush(period);
        audit.logChange(username,"CERRAR_PERIODO","PERIODO_ACADEMICO",periodId,
                Map.of("estado",previous.name()),Map.of("estado",closed.getStatus().name(),
                        "revision",revision),reason.trim(),username);
        return closed;
    }

    private void saveSnapshot(AcademicPeriod period,long revision,String type,Long sourceId,
            pe.edu.blenkir.ssacb.student.Student student,Course course,Map<String,?> value,
            LocalDateTime capturedAt,String username){
        try{
            snapshots.save(Objects.requireNonNull(AcademicPeriodSnapshot.builder()
                    .academicPeriod(period).recordType(type).sourceId(sourceId).closureRevision(revision)
                    .student(student).course(course).value(objectMapper.writeValueAsString(value))
                    .capturedAt(capturedAt).capturedBy(username).build()));
        }catch(JsonProcessingException ex){
            throw new IllegalStateException("No se pudo conservar la versión académica del cierre.",ex);
        }
    }

    @Transactional
    public AcademicPeriod reopen(Long periodId,String username,String reason){
        if(reason==null||reason.isBlank())
            throw new IllegalArgumentException("La reapertura requiere un motivo obligatorio.");
        var period=period(periodId,true);
        if(period.getStatus()!=AcademicPeriod.Status.CLOSED)
            throw new IllegalArgumentException("Solo puede reabrirse un periodo cerrado.");
        submissions.findByAcademicPeriod_IdAndCurrentTrue(periodId).forEach(item->item.setCurrent(false));
        var previous=period.getStatus();period.setStatus(AcademicPeriod.Status.OPEN);
        period.setClosedAt(null);period.setClosedBy(null);
        period.setReopenedForCorrection(true);
        var reopened=periods.saveAndFlush(period);
        audit.logChange(username,"REAPERTURA_PERIODO","PERIODO_ACADEMICO",periodId,
                Map.of("estado",previous.name()),Map.of("estado",reopened.getStatus().name()),
                reason.trim(),username);
        return reopened;
    }

    @Transactional(readOnly=true)
    public List<SnapshotDto> snapshots(Long periodId,Long revision){
        var selectedRevision=revision==null?period(periodId,false).getClosureRevision():revision;
        return snapshots.findByAcademicPeriod_IdAndClosureRevisionOrderById(periodId,selectedRevision)
                .stream().map(s->new SnapshotDto(s.getId(),s.getRecordType(),s.getSourceId(),
                        s.getStudent().getId(),s.getCourse().getId(),s.getClosureRevision(),s.getValue(),
                        s.getCapturedAt(),s.getCapturedBy())).toList();
    }

    @Transactional(readOnly=true)
    public boolean isCourseSubmitted(Long periodId,Long courseId){
        return submissions.findByAcademicPeriod_IdAndCourse_IdAndCurrentTrue(periodId,courseId).isPresent();
    }

    @Transactional
    public void ensureCourseNotSubmitted(Long periodId,Long courseId){
        var lockedPeriod=period(periodId,true);
        if(!lockedPeriod.isWritable(LocalDate.now(LIMA)))
            throw new ConflictException("El periodo ya no admite modificaciones.");
        if(isCourseSubmitted(periodId,courseId))
            throw new ConflictException("El docente ya confirmó este curso. Solicita la reapertura del periodo para corregir registros.");
    }
}

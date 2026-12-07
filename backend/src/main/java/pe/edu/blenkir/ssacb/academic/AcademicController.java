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
import pe.edu.blenkir.ssacb.institutional.SchoolInstitutionConfigRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/academic")
public class AcademicController {
    private final EvaluationRepository evaluations; private final GradeRepository grades; private final AttendanceRepository attendances; private final CourseRepository courses; private final StudentRepository students; private final TeacherRepository teachers; private final EnrollmentRepository enrollments; private final AcademicRiskService academicRisk; private final AuditService audit; private final AcademicPeriodRepository periods; private final AcademicPeriodService periodService; private final AcademicPeriodWorkflowService periodWorkflow; private final AcademicHistoryRepository history; private final SchoolInstitutionConfigRepository institutionConfigs;
    public AcademicController(EvaluationRepository evaluations,GradeRepository grades,AttendanceRepository attendances,CourseRepository courses,StudentRepository students,TeacherRepository teachers,EnrollmentRepository enrollments,AcademicRiskService academicRisk,AuditService audit,AcademicPeriodRepository periods,AcademicPeriodService periodService,AcademicPeriodWorkflowService periodWorkflow,AcademicHistoryRepository history,SchoolInstitutionConfigRepository institutionConfigs){this.evaluations=evaluations;this.grades=grades;this.attendances=attendances;this.courses=courses;this.students=students;this.teachers=teachers;this.enrollments=enrollments;this.academicRisk=academicRisk;this.audit=audit;this.periods=periods;this.periodService=periodService;this.periodWorkflow=periodWorkflow;this.history=history;this.institutionConfigs=institutionConfigs;}

    public record EvaluationDto(Long id,Long cursoId,String curso,String nombre,String tipo,LocalDate fecha,Integer peso,Long periodoId){}
    public record SaveEvaluation(@NotNull Long cursoId,@NotBlank String nombre,String tipo,@NotNull LocalDate fecha,Integer peso,@NotNull Long periodoId){}
    public record GradeDto(Long id,Long evaluacionId,String evaluacion,Long cursoId,String curso,Long estudianteId,String estudiante,Double nota,String observacion,LocalDate fecha,Long version){}
    public record SaveGrade(@NotNull Long evaluacionId,@NotNull Long estudianteId,@NotNull @DecimalMin("0") @DecimalMax("20") Double nota,String observacion,Long version){}
    public record BulkGrade(@NotNull Long evaluacionId,@NotNull List<SaveGradeItem> notas){}
    public record SaveGradeItem(@NotNull Long estudianteId,@NotNull @DecimalMin("0") @DecimalMax("20") Double nota,String observacion,Long version){}
    public record FinalGrade(Double promedio,Integer pesoAcumulado){}
    public record AlertStatus(@NotBlank String estado){}
    public record AttendanceDto(Long id,Long cursoId,String curso,Long estudianteId,String estudiante,LocalDate fecha,String estado,String observacion,String justificationReference,LocalTime earlyDepartureTime){}
    public record SaveAttendance(@NotNull Long cursoId,@NotNull Long estudianteId,@NotNull LocalDate fecha,@NotBlank String estado,String observacion,@Size(max=500) String justificationReference,LocalTime earlyDepartureTime){}
    public record BulkAttendance(@NotNull Long cursoId,@NotNull LocalDate fecha,@NotNull List<SaveAttendanceItem> estudiantes){}
    public record SaveAttendanceItem(@NotNull Long estudianteId,@NotBlank String estado,String observacion,@Size(max=500) String justificationReference,LocalTime earlyDepartureTime){}
    public record AttendanceSummary(Long cursoId,String curso,Long estudianteId,String estudiante,String grado,String seccion,
            long total,long ausencias,long tardanzas,double attendancePercentage,long consecutiveAbsences,int alertThreshold){}

    static EvaluationDto evaluationDto(Evaluation e){return new EvaluationDto(e.getId(),e.getCourse().getId(),e.getCourse().getNombre(),e.getNombre(),e.getTipo(),e.getFecha(),e.getPeso(),e.getAcademicPeriod()==null?null:e.getAcademicPeriod().getId());}
    public static GradeDto gradeDto(Grade g){var e=g.getEvaluation();var s=g.getStudent();return new GradeDto(g.getId(),e.getId(),e.getNombre(),e.getCourse().getId(),e.getCourse().getNombre(),s.getId(),s.getNombres()+" "+s.getApellidos(),g.getNota(),g.getObservacion(),e.getFecha(),g.getVersion());}
    public static AttendanceDto attendanceDto(Attendance x){return new AttendanceDto(x.getId(),x.getCourse().getId(),x.getCourse().getNombre(),x.getStudent().getId(),x.getStudent().getNombres()+" "+x.getStudent().getApellidos(),x.getFecha(),x.getEstado().name(),x.getObservacion(),x.getJustificationReference(),x.getEarlyDepartureTime());}

    @GetMapping("/evaluations") @Transactional(readOnly = true) @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<EvaluationDto> evaluations(@RequestParam(required=false) Long courseId,Authentication a){
        if(courseId!=null){var c=courses.findById(courseId).orElseThrow();ensureCourseAllowed(c,a);return evaluations.findByCourse_IdOrderByFechaDesc(courseId).stream().map(AcademicController::evaluationDto).toList();}
        if(isRole(a,"DOCENTE")){var t=teachers.findByUser_Username(a.getName()).orElseThrow();return evaluations.findByCourse_Teacher_IdOrderByFechaDesc(t.getId()).stream().map(AcademicController::evaluationDto).toList();}
        return evaluations.findAll().stream().map(AcademicController::evaluationDto).toList();
    }

    @PostMapping("/evaluations") @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public EvaluationDto createEvaluation(@Valid @RequestBody SaveEvaluation x,Authentication a){
        var course=courses.findById(Objects.requireNonNull(x.cursoId())).orElseThrow();
        ensureCourseAllowed(course,a);
        var period=periods.findById(Objects.requireNonNull(x.periodoId()))
                .orElseThrow(()->new IllegalArgumentException("Periodo académico no encontrado."));
        ensureCoursePeriod(course,period);
        if(!periodService.canWrite(period))throw new IllegalArgumentException("El periodo académico está cerrado.");
        periodWorkflow.ensureCourseNotSubmitted(period.getId(),course.getId());
        Integer peso=x.peso()==null?100:x.peso();
        if(peso<1||peso>100)throw new IllegalArgumentException("El peso debe estar entre 1 y 100.");
        Integer accumulated=Objects.requireNonNull(evaluations.sumPesoByCourseAndPeriod(course.getId(),period.getId(),null));
        if(accumulated+peso>100)throw new IllegalArgumentException("Los pesos acumulados no pueden superar 100.");
        var evaluation=Objects.requireNonNull(Evaluation.builder().course(course).nombre(x.nombre())
                .tipo(x.tipo()).fecha(x.fecha()).peso(peso).academicPeriod(period).build());
        return evaluationDto(evaluations.save(evaluation));
    }

    @PutMapping("/evaluations/{id}") @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public EvaluationDto updateEvaluation(@PathVariable Long id,@Valid @RequestBody SaveEvaluation x,Authentication a){
        var evaluation=evaluations.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Evaluación no encontrada."));
        if(evaluation.getAcademicPeriod()==null||!periodService.canWrite(evaluation.getAcademicPeriod()))
            throw new IllegalArgumentException("No se puede editar una evaluación de un periodo cerrado.");
        var course=courses.findById(Objects.requireNonNull(x.cursoId())).orElseThrow();
        ensureCourseAllowed(course,a);
        var period=periods.findById(Objects.requireNonNull(x.periodoId()))
                .orElseThrow(()->new IllegalArgumentException("Periodo académico no encontrado."));
        ensureCoursePeriod(course,period);
        if(!periodService.canWrite(period))throw new IllegalArgumentException("El periodo académico está cerrado.");
        periodWorkflow.ensureCourseNotSubmitted(evaluation.getAcademicPeriod().getId(),evaluation.getCourse().getId());
        periodWorkflow.ensureCourseNotSubmitted(period.getId(),course.getId());
        Integer peso=x.peso()==null?100:x.peso();
        if(peso<1||peso>100)throw new IllegalArgumentException("El peso debe estar entre 1 y 100.");
        Integer accumulated=Objects.requireNonNull(evaluations.sumPesoByCourseAndPeriod(course.getId(),period.getId(),id));
        if(accumulated+peso>100)throw new IllegalArgumentException("Los pesos acumulados no pueden superar 100.");
        evaluation.setCourse(course);evaluation.setAcademicPeriod(period);evaluation.setNombre(x.nombre());
        evaluation.setTipo(x.tipo());evaluation.setFecha(x.fecha());evaluation.setPeso(peso);
        return evaluationDto(evaluations.save(evaluation));
    }

    @GetMapping("/grades") @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<GradeDto> grades(@RequestParam(required=false) Long courseId,Authentication a){
        List<GradeDto> result;
        if(courseId!=null){var c=courses.findById(courseId).orElseThrow();ensureCourseAllowed(c,a);result=grades.findByEvaluation_Course_IdOrderByEvaluation_FechaDesc(courseId).stream().map(AcademicController::gradeDto).toList();}
        else if(isRole(a,"DOCENTE")){var t=teachers.findByUser_Username(a.getName()).orElseThrow();result=courses.findByTeacher_IdAndActivoTrue(t.getId()).stream().flatMap(c->grades.findByEvaluation_Course_IdOrderByEvaluation_FechaDesc(c.getId()).stream()).map(AcademicController::gradeDto).toList();}
        else result=grades.findAll().stream().map(AcademicController::gradeDto).toList();
        audit.logChange(a.getName(),"CONSULTAR_CALIFICACIONES","CALIFICACION",
                courseId==null?"LISTA":courseId,null,Map.of("registros",result.size()),null,null);
        return result;
    }

    @PostMapping("/grades") @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public GradeDto saveGrade(@Valid @RequestBody SaveGrade x,Authentication a){
        var evaluation=evaluations.findById(Objects.requireNonNull(x.evaluacionId())).orElseThrow();
        ensureCourseAllowed(evaluation.getCourse(),a);
        if(evaluation.getAcademicPeriod()==null || !periodService.canWrite(evaluation.getAcademicPeriod()))
            throw new IllegalArgumentException("No se pueden modificar notas de un periodo cerrado.");
        periodWorkflow.ensureCourseNotSubmitted(evaluation.getAcademicPeriod().getId(),evaluation.getCourse().getId());
        var student=students.findById(Objects.requireNonNull(x.estudianteId())).orElseThrow();
        if(enrollments.findByStudent_IdAndCourse_Id(student.getId(),evaluation.getCourse().getId())
                .filter(enrollment->Objects.requireNonNull(enrollment).isActivo()).isEmpty()){
            throw new IllegalArgumentException("El estudiante no está matriculado en el curso.");
        }
        var grade=grades.findByEvaluation_IdAndStudent_Id(evaluation.getId(),student.getId())
                .orElse(Grade.builder().evaluation(evaluation).student(student).build());
        if(grade.getId()!=null&&(x.version()==null||!Objects.equals(x.version(),grade.getVersion())))
            throw new ConflictException("La calificación fue modificada desde la última consulta. Actualiza la lista antes de guardar.");
        String previousValue=grade.getNota()==null?null:String.valueOf(grade.getNota());
        grade.setNota(x.nota());
        grade.setObservacion(x.observacion());
        var saved=grades.saveAndFlush(grade);
        audit.logChange(a.getName(),"GUARDAR_CALIFICACION","CALIFICACION",saved.getId(),
                previousValue==null?null:Map.of("nota",previousValue),
                Map.of("nota",saved.getNota()),null,a.getName());
        history.save(java.util.Objects.requireNonNull(AcademicHistory.builder()
                .recordType("NUMERIC").recordId(saved.getId())
                .previousValue(previousValue).newValue(String.valueOf(saved.getNota()))
                .responsibleUser(a.getName()).eventAt(java.time.LocalDateTime.now())
                .reason("Registro o modificación normal de nota").build()));
        academicRisk.evaluateStudent(student.getId());
        return gradeDto(saved);
    }

    @PostMapping("/grades/bulk") @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<GradeDto> saveBulkGrades(@Valid @RequestBody BulkGrade request,Authentication authentication){
        var evaluation=evaluations.findById(Objects.requireNonNull(request.evaluacionId()))
                .orElseThrow(()->new IllegalArgumentException("Evaluación no encontrada."));
        ensureCourseAllowed(evaluation.getCourse(),authentication);
        if(evaluation.getAcademicPeriod()==null||!periodService.canWrite(evaluation.getAcademicPeriod()))
            throw new IllegalArgumentException("No se pueden registrar notas en un periodo cerrado.");
        var saved=new ArrayList<GradeDto>();
        for(var item:request.notas()){
            saved.add(saveGrade(new SaveGrade(evaluation.getId(),item.estudianteId(),item.nota(),item.observacion(),item.version()),authentication));
        }
        return saved;
    }

    @GetMapping("/grades/final")
    @Transactional(readOnly=true)
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public FinalGrade finalGrade(@RequestParam Long courseId,@RequestParam Long periodId,@RequestParam Long studentId,Authentication authentication){
        var course=courses.findById(Objects.requireNonNull(courseId)).orElseThrow();
        ensureCourseAllowed(course,authentication);
        double numerator=0;
        int denominator=0;
        for(var evaluation:evaluations.findByCourse_IdOrderByFechaDesc(courseId)){
            if(evaluation.getAcademicPeriod()==null||!Objects.equals(evaluation.getAcademicPeriod().getId(),periodId))continue;
            var grade=grades.findByEvaluation_IdAndStudent_Id(evaluation.getId(),studentId);
            if(grade.isPresent()){
                denominator+=evaluation.getPeso();
                numerator+=grade.get().getNota()*evaluation.getPeso();
            }
        }
        return new FinalGrade(denominator==0?null:Math.round((numerator/denominator)*100.0)/100.0,denominator);
    }

    @GetMapping("/alerts") @Transactional(readOnly = true) @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<AcademicRiskService.AlertDto> alerts(Authentication auth){
        if(isRole(auth,"DOCENTE"))return academicRisk.listForTeacher(auth.getName());
        return academicRisk.listForAdministrator();
    }

    @PatchMapping("/alerts/{id}/status") @Transactional @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicRiskService.AlertDto updateAlertStatus(@PathVariable Long id,
            @Valid @RequestBody AlertStatus request,Authentication auth){
        var updated=academicRisk.updateStatus(id,request.estado());
        audit.log(auth.getName(),"ACTUALIZAR_ESTADO","ALERTA_ACADEMICA",id);
        return updated;
    }

    @GetMapping("/attendance") @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<AttendanceDto> attendance(@RequestParam(required=false) Long courseId,
            @RequestParam(required=false) Long studentId,@RequestParam(required=false) LocalDate from,
            @RequestParam(required=false) LocalDate to,Authentication a){
        if(from!=null&&to!=null&&from.isAfter(to))throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final.");
        List<Attendance> records;
        if(courseId!=null){var c=courses.findById(courseId).orElseThrow();ensureCourseAllowed(c,a);records=attendances.findByCourse_IdOrderByFechaDesc(courseId);}
        else if(isRole(a,"DOCENTE")){var t=teachers.findByUser_Username(a.getName()).orElseThrow();records=courses.findByTeacher_IdAndActivoTrue(t.getId()).stream().flatMap(c->attendances.findByCourse_IdOrderByFechaDesc(c.getId()).stream()).toList();}
        else records=attendances.findAll();
        List<AttendanceDto> result=records.stream().filter(x->studentId==null||Objects.equals(x.getStudent().getId(),studentId))
                .filter(x->from==null||!x.getFecha().isBefore(from)).filter(x->to==null||!x.getFecha().isAfter(to))
                .map(AcademicController::attendanceDto).toList();
        audit.logChange(a.getName(),"CONSULTAR_ASISTENCIAS","ASISTENCIA",
                courseId==null?"LISTA":courseId,null,Map.of("registros",result.size()),null,null);
        return result;
    }

    @GetMapping("/attendance/summary") @Transactional(readOnly=true) @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<AttendanceSummary> attendanceSummary(@RequestParam(required=false) Long courseId,
            @RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,Authentication auth){
        if(from!=null&&to!=null&&from.isAfter(to))throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final.");
        List<Course> allowedCourses;
        if(courseId!=null){
            Course course=courses.findById(Objects.requireNonNull(courseId)).orElseThrow();
            ensureCourseAllowed(course,auth);allowedCourses=List.of(course);
        }else if(isRole(auth,"DOCENTE")){
            var teacher=teachers.findByUser_Username(auth.getName()).orElseThrow();
            allowedCourses=courses.findByTeacher_IdAndActivoTrue(teacher.getId());
        }else allowedCourses=courses.findAll().stream().filter(course->java.util.Objects.requireNonNull(course).isActivo()).toList();
        int threshold=institutionConfigs.findAll().stream().findFirst()
                .map(config->config.getConsecutiveAbsenceThreshold()==null?3:config.getConsecutiveAbsenceThreshold()).orElse(3);
        return allowedCourses.stream().flatMap(course->{
            var byStudent=attendances.findByCourse_IdOrderByFechaDesc(course.getId()).stream()
                    .filter(x->from==null||!x.getFecha().isBefore(from))
                    .filter(x->to==null||!x.getFecha().isAfter(to))
                    .collect(Collectors.groupingBy(x->x.getStudent().getId()));
            return byStudent.entrySet().stream().map(entry->{
                var records=entry.getValue().stream().sorted(Comparator.comparing(
                        (Attendance attendance)->java.util.Objects.requireNonNull(attendance).getFecha()).reversed()).toList();
                var student=records.get(0).getStudent();
                long absences=records.stream().filter(x->x.getEstado()==Attendance.Estado.AUSENTE
                        ||x.getEstado()==Attendance.Estado.JUSTIFICADO).count();
                long tardies=records.stream().filter(x->x.getEstado()==Attendance.Estado.TARDANZA).count();
                long consecutive=records.stream().takeWhile(x->x.getEstado()==Attendance.Estado.AUSENTE).count();
                long attended=records.stream().filter(x->x.getEstado()==Attendance.Estado.PRESENTE
                        ||x.getEstado()==Attendance.Estado.TARDANZA).count();
                double percentage=records.isEmpty()?100.0:Math.round(attended*10000.0/records.size())/100.0;
                return new AttendanceSummary(course.getId(),course.getNombre(),student.getId(),
                        student.getNombres()+" "+student.getApellidos(),student.getGrado(),student.getSeccion(),
                        records.size(),absences,tardies,percentage,consecutive,threshold);
            });
        }).toList();
    }

    @PostMapping("/attendance") @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public AttendanceDto saveAttendance(@Valid @RequestBody SaveAttendance x,Authentication a){
        var course=courses.findById(Objects.requireNonNull(x.cursoId())).orElseThrow();
        ensureCourseAllowed(course,a);
        var student=students.findById(Objects.requireNonNull(x.estudianteId())).orElseThrow();
        if(enrollments.findByStudent_IdAndCourse_Id(student.getId(),course.getId())
                .filter(enrollment->Objects.requireNonNull(enrollment).isActivo()).isEmpty()){
            throw new IllegalArgumentException("El estudiante no está matriculado en el curso.");
        }
        Attendance.Estado estado;
        try{
            estado=Attendance.Estado.valueOf(x.estado().toUpperCase());
        }catch(Exception ex){
            throw new IllegalArgumentException("Estado de asistencia inválido");
        }
        if(estado==Attendance.Estado.JUSTIFICADO&&(x.justificationReference()==null||x.justificationReference().isBlank()))
            throw new IllegalArgumentException("Registre la referencia del sustento para justificar la inasistencia.");
        var item=attendances.findByCourse_IdAndStudent_IdAndFecha(course.getId(),student.getId(),x.fecha())
                .orElse(Attendance.builder().course(course).student(student).fecha(x.fecha()).build());
        item.setEstado(estado);
        item.setObservacion(x.observacion());
        item.setJustificationReference(x.justificationReference());
        item.setEarlyDepartureTime(x.earlyDepartureTime());
        return attendanceDto(attendances.save(item));
    }

    @PostMapping("/attendance/bulk") @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<AttendanceDto> saveBulkAttendance(@Valid @RequestBody BulkAttendance request, Authentication authentication) {
        var course=courses.findById(java.util.Objects.requireNonNull(request.cursoId()))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado."));
        ensureCourseAllowed(course,authentication);
        var saved=new ArrayList<AttendanceDto>();
        for(var item:request.estudiantes()){
            var student=students.findById(java.util.Objects.requireNonNull(item.estudianteId()))
                    .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado."));
            if(enrollments.findByStudent_IdAndCourse_Id(student.getId(),course.getId())
                    .filter(enrollment->Objects.requireNonNull(enrollment).isActivo()).isEmpty())
                throw new IllegalArgumentException("Estudiante no matriculado en el curso.");
            Attendance.Estado estado;
            try {
                estado=Attendance.Estado.valueOf(item.estado().toUpperCase());
            } catch(Exception ex) {
                throw new IllegalArgumentException("Estado de asistencia inválido.");
            }
            if(estado==Attendance.Estado.JUSTIFICADO&&(item.justificationReference()==null||item.justificationReference().isBlank()))
                throw new IllegalArgumentException("Registre la referencia del sustento para justificar la inasistencia.");
            var attendance=attendances.findByCourse_IdAndStudent_IdAndFecha(course.getId(),student.getId(),request.fecha())
                    .orElse(Attendance.builder().course(course).student(student).fecha(request.fecha()).build());
            attendance.setEstado(estado);
            attendance.setObservacion(item.observacion());
            attendance.setJustificationReference(item.justificationReference());
            attendance.setEarlyDepartureTime(item.earlyDepartureTime());
            saved.add(attendanceDto(attendances.save(attendance)));
        }
        return saved;
    }

    private void ensureCourseAllowed(Course c,Authentication a){if(isRole(a,"DOCENTE")){var t=teachers.findByUser_Username(a.getName()).orElseThrow();if(!t.isActivo())throw new IllegalArgumentException("El docente está inactivo.");if(c.getTeacher()==null||!Objects.equals(c.getTeacher().getId(),t.getId()))throw new IllegalArgumentException("El curso no está asignado al docente actual.");}}
    private void ensureCoursePeriod(Course course,AcademicPeriod period){
        if(course.getAcademicYear()==null
                ||!Objects.equals(course.getAcademicYear().getId(),period.getAcademicYear().getId()))
            throw new IllegalArgumentException("El curso y el periodo deben pertenecer al mismo año escolar.");
    }
    private boolean isRole(Authentication a,String role){return a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_"+role));}
}

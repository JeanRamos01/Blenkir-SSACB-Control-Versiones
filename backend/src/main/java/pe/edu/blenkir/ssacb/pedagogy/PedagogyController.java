package pe.edu.blenkir.ssacb.pedagogy;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import pe.edu.blenkir.ssacb.common.*;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.enrollment.*;
import pe.edu.blenkir.ssacb.evaluation.*;
import pe.edu.blenkir.ssacb.period.*;
import pe.edu.blenkir.ssacb.staff.*;
import pe.edu.blenkir.ssacb.student.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/pedagogy")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
public class PedagogyController {
    private static final ZoneId LIMA=ZoneId.of("America/Lima");
    private final LearningPlanRepository plans;
    private final AssessmentInstrumentRepository instruments;
    private final PedagogicalFollowUpRepository followUps;
    private final CourseRepository courses;
    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final CompetencyRepository competencies;
    private final CompetencyCapacityRepository capacities;
    private final AcademicPeriodRepository periods;
    private final EvaluationRepository evaluations;
    private final AuditService audit;

    public PedagogyController(LearningPlanRepository plans,AssessmentInstrumentRepository instruments,
            PedagogicalFollowUpRepository followUps,CourseRepository courses,TeacherRepository teachers,
            StudentRepository students,EnrollmentRepository enrollments,CompetencyRepository competencies,
            CompetencyCapacityRepository capacities,AcademicPeriodRepository periods,
            EvaluationRepository evaluations,AuditService audit) {
        this.plans=plans;this.instruments=instruments;this.followUps=followUps;this.courses=courses;
        this.teachers=teachers;this.students=students;this.enrollments=enrollments;
        this.competencies=competencies;this.capacities=capacities;this.periods=periods;
        this.evaluations=evaluations;this.audit=audit;
    }

    public record PlanInput(@NotNull Long courseId,Long academicPeriodId,Long parentPlanId,
            @NotBlank String planType,@NotBlank @Size(max=200) String title,
            @Size(max=4000) String learningPurpose,@Size(max=4000) String criteria,
            @Size(max=4000) String evidence,@Size(max=4000) String instruments,
            List<Long> competencyIds,List<Long> capacityIds,Long version) {}
    public record PlanDto(Long id,Long courseId,String course,Integer academicYear,Long academicYearId,
            Long academicPeriodId,Long parentPlanId,String planType,String title,String learningPurpose,
            String criteria,String evidence,String instruments,List<Long> competencyIds,
            List<Long> capacityIds,String createdBy,Long version) {}
    public record InstrumentInput(@NotNull Long courseId,@NotNull Long academicPeriodId,Long competencyId,
            Long evaluationId,@NotBlank String instrumentType,@NotBlank @Size(max=200) String title,
            @NotBlank @Size(max=4000) String criteria,@Size(max=4000) String evidence,
            @Size(max=10000) String rubric,Long version) {}
    public record InstrumentDto(Long id,Long courseId,String course,Integer academicYear,Long academicYearId,
            Long academicPeriodId,Long competencyId,String competency,Long evaluationId,String instrumentType,
            String title,String criteria,String evidence,String rubric,String createdBy,Long version) {}
    public record FollowUpInput(@NotNull Long studentId,@NotNull Long courseId,@NotNull Long competencyId,
            @NotNull Long academicPeriodId,Long teacherId,@NotNull LocalDate identifiedAt,
            @NotBlank @Size(max=2000) String reason,@NotBlank @Size(max=4000) String reinforcementAction,
            LocalDate followUpDate,@Size(max=2000) String outcome,@Size(max=2000) String observations) {}
    public record FollowUpUpdate(@NotNull Long version,@NotBlank String reinforcementAction,
            LocalDate followUpDate,@Size(max=2000) String outcome,@Size(max=2000) String observations,
            @NotBlank String status) {}
    public record FollowUpDto(Long id,Long studentId,String student,Long courseId,String course,
            Long competencyId,String competency,Long academicPeriodId,Integer academicYear,
            Long teacherId,String teacher,LocalDate identifiedAt,String reason,String reinforcementAction,
            LocalDate followUpDate,String outcome,String observations,String status,String createdBy,
            Long version) {}

    private boolean isTeacher(Authentication auth){
        return auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_DOCENTE"));
    }

    private Teacher currentTeacher(Authentication auth){
        return teachers.findByUser_Username(auth.getName())
                .orElseThrow(()->new IllegalArgumentException("Docente no encontrado."));
    }

    private Course authorizedCourse(Long courseId,Authentication auth){
        var course=courses.findById(Objects.requireNonNull(courseId))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado."));
        if(isTeacher(auth)){
            var teacher=currentTeacher(auth);
            if(!teacher.isActivo()||course.getTeacher()==null
                    ||!Objects.equals(course.getTeacher().getId(),teacher.getId()))
                throw new AccessDeniedException("El curso no está asignado al docente.");
        }
        return course;
    }

    private AcademicPeriod periodForCourse(Long periodId,Course course){
        var period=periods.findById(Objects.requireNonNull(periodId))
                .orElseThrow(()->new IllegalArgumentException("Periodo académico no encontrado."));
        if(course.getAcademicYear()==null
                ||!Objects.equals(course.getAcademicYear().getId(),period.getAcademicYear().getId()))
            throw new IllegalArgumentException("El curso y el periodo deben pertenecer al mismo año escolar.");
        return period;
    }

    private LearningPlan.PlanType planType(String value){
        try{return LearningPlan.PlanType.valueOf(value.trim().toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException ex){throw new IllegalArgumentException("Tipo de planificación inválido.");}
    }

    private Set<Competency> selectedCompetencies(List<Long> ids,Course course){
        var safeIds=ids==null?List.<Long>of():ids.stream().filter(Objects::nonNull).distinct().toList();
        var selected=competencies.findAllById(java.util.Objects.requireNonNull(safeIds)).stream().collect(Collectors.toSet());
        if(selected.size()!=safeIds.size()||selected.stream().anyMatch(c->!Objects.equals(c.getCourse().getId(),course.getId())))
            throw new IllegalArgumentException("Todas las competencias deben pertenecer al curso seleccionado.");
        return selected;
    }

    private Set<CompetencyCapacity> selectedCapacities(List<Long> ids,Course course,Set<Competency> selectedCompetencies){
        var safeIds=ids==null?List.<Long>of():ids.stream().filter(Objects::nonNull).distinct().toList();
        var selected=capacities.findAllById(java.util.Objects.requireNonNull(safeIds)).stream().collect(Collectors.toSet());
        if(selected.size()!=safeIds.size()||selected.stream().anyMatch(c->
                !Objects.equals(c.getCompetency().getCourse().getId(),course.getId())
                        ||!selectedCompetencies.contains(c.getCompetency())))
            throw new IllegalArgumentException("Las capacidades deben corresponder a competencias del curso seleccionadas.");
        return selected;
    }

    private PlanDto planDto(LearningPlan plan){
        var year=plan.getCourse().getAcademicYear();
        return new PlanDto(plan.getId(),plan.getCourse().getId(),plan.getCourse().getNombre(),
                year==null?null:year.getYear(),year==null?null:year.getId(),
                plan.getAcademicPeriod()==null?null:plan.getAcademicPeriod().getId(),
                plan.getParentPlan()==null?null:plan.getParentPlan().getId(),plan.getPlanType().name(),
                plan.getTitle(),plan.getLearningPurpose(),plan.getCriteria(),plan.getEvidence(),
                plan.getInstruments(),plan.getCompetencies().stream().map(competency->java.util.Objects.requireNonNull(competency).getId()).sorted().toList(),
                plan.getCapacities().stream().map(capacity->java.util.Objects.requireNonNull(capacity).getId()).sorted().toList(),
                plan.getCreatedBy(),plan.getVersion());
    }

    private InstrumentDto instrumentDto(AssessmentInstrument instrument){
        var year=instrument.getCourse().getAcademicYear();
        return new InstrumentDto(instrument.getId(),instrument.getCourse().getId(),
                instrument.getCourse().getNombre(),year==null?null:year.getYear(),
                year==null?null:year.getId(),instrument.getAcademicPeriod().getId(),
                instrument.getCompetency()==null?null:instrument.getCompetency().getId(),
                instrument.getCompetency()==null?null:instrument.getCompetency().getNombre(),
                instrument.getEvaluation()==null?null:instrument.getEvaluation().getId(),
                instrument.getInstrumentType().name(),instrument.getTitle(),instrument.getCriteria(),
                instrument.getEvidence(),instrument.getRubric(),instrument.getCreatedBy(),instrument.getVersion());
    }

    private FollowUpDto followUpDto(PedagogicalFollowUp item){
        return new FollowUpDto(item.getId(),item.getStudent().getId(),
                item.getStudent().getNombres()+" "+item.getStudent().getApellidos(),
                item.getCourse().getId(),item.getCourse().getNombre(),item.getCompetency().getId(),
                item.getCompetency().getNombre(),item.getAcademicPeriod().getId(),
                item.getAcademicPeriod().getAcademicYear().getYear(),item.getTeacher().getId(),
                item.getTeacher().getNombres()+" "+item.getTeacher().getApellidos(),
                item.getIdentifiedAt(),item.getReason(),item.getReinforcementAction(),item.getFollowUpDate(),
                item.getOutcome(),item.getObservations(),item.getStatus().name(),item.getCreatedBy(),
                item.getVersion());
    }

    @GetMapping("/plans") @Transactional(readOnly=true)
    public List<PlanDto> listPlans(Authentication auth,@RequestParam(required=false) Long academicYearId,
            @RequestParam(required=false) Long courseId,@RequestParam(required=false) Long academicPeriodId,
            @RequestParam(required=false) String planType){
        List<Long> visibleCourses=null;
        if(isTeacher(auth))visibleCourses=courses.findByTeacher_IdAndActivoTrue(currentTeacher(auth).getId())
                .stream().map(course->java.util.Objects.requireNonNull(course).getId()).toList();
        var selectedCourseIds=visibleCourses;
        return plans.findAll().stream()
                .filter(p->selectedCourseIds==null||selectedCourseIds.contains(p.getCourse().getId()))
                .filter(p->courseId==null||Objects.equals(p.getCourse().getId(),courseId))
                .filter(p->academicYearId==null||p.getCourse().getAcademicYear()!=null
                        &&Objects.equals(p.getCourse().getAcademicYear().getId(),academicYearId))
                .filter(p->academicPeriodId==null||p.getAcademicPeriod()!=null
                        &&Objects.equals(p.getAcademicPeriod().getId(),academicPeriodId))
                .filter(p->planType==null||planType.isBlank()
                        ||p.getPlanType()==planType(planType))
                .map(this::planDto).toList();
    }

    @PostMapping("/plans") @Transactional
    public PlanDto createPlan(@Valid @RequestBody PlanInput request,Authentication auth){
        var course=authorizedCourse(request.courseId(),auth);
        var period=request.academicPeriodId()==null?null:periodForCourse(request.academicPeriodId(),course);
        var type=planType(request.planType());
        if(type!=LearningPlan.PlanType.ANNUAL&&period==null)
            throw new IllegalArgumentException("Las unidades y sesiones deben asociarse a un periodo académico.");
        var selected=selectedCompetencies(request.competencyIds(),course);
        var selectedCapacities=selectedCapacities(request.capacityIds(),course,selected);
        LearningPlan parent=null;
        if(request.parentPlanId()!=null){
            parent=plans.findById(Objects.requireNonNull(request.parentPlanId()))
                    .orElseThrow(()->new IllegalArgumentException("Plan principal no encontrado."));
            if(!Objects.equals(parent.getCourse().getId(),course.getId())
                    ||type==LearningPlan.PlanType.ANNUAL
                    ||type==LearningPlan.PlanType.UNIT&&parent.getPlanType()!=LearningPlan.PlanType.ANNUAL
                    ||type==LearningPlan.PlanType.SESSION&&parent.getPlanType()!=LearningPlan.PlanType.UNIT)
                throw new IllegalArgumentException("El plan principal no corresponde a la jerarquía seleccionada.");
        }else if(type!=LearningPlan.PlanType.ANNUAL){
            throw new IllegalArgumentException("Las unidades y sesiones deben vincularse a un plan principal.");
        }
        var now=LocalDateTime.now(LIMA);
        var plan=LearningPlan.builder().course(course).academicPeriod(period).parentPlan(parent)
                .planType(type).title(request.title().trim()).learningPurpose(request.learningPurpose())
                .criteria(request.criteria()).evidence(request.evidence()).instruments(request.instruments())
                .competencies(selected).capacities(selectedCapacities).createdBy(auth.getName())
                .createdAt(now).updatedAt(now).build();
        var saved=plans.save(Objects.requireNonNull(plan));
        audit.logChange(auth.getName(),"CREAR_PLAN_PEDAGOGICO","PLAN_PEDAGOGICO",saved.getId(),null,
                Map.of("tipo",type.name(),"cursoId",course.getId()),null,auth.getName());
        return planDto(saved);
    }

    @PutMapping("/plans/{id}") @Transactional
    public PlanDto updatePlan(@PathVariable Long id,@Valid @RequestBody PlanInput request,Authentication auth){
        var plan=plans.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Plan pedagógico no encontrado."));
        if(request.version()==null||!Objects.equals(request.version(),plan.getVersion()))
            throw new ConflictException("La planificación cambió desde su consulta. Actualiza antes de guardar.");
        var course=authorizedCourse(request.courseId(),auth);
        if(!Objects.equals(plan.getCourse().getId(),course.getId()))
            throw new IllegalArgumentException("No se puede mover una planificación a otro curso.");
        var period=request.academicPeriodId()==null?null:periodForCourse(request.academicPeriodId(),course);
        var type=planType(request.planType());
        if(type!=plan.getPlanType())
            throw new IllegalArgumentException("No se puede cambiar el tipo de una planificación existente.");
        if(type!=LearningPlan.PlanType.ANNUAL&&period==null)
            throw new IllegalArgumentException("Las unidades y sesiones deben asociarse a un periodo académico.");
        var selected=selectedCompetencies(request.competencyIds(),course);
        var selectedCapacities=selectedCapacities(request.capacityIds(),course,selected);
        if((type==LearningPlan.PlanType.ANNUAL)!=(request.parentPlanId()==null))
            throw new IllegalArgumentException("La jerarquía del plan no puede cambiar.");
        if(request.parentPlanId()!=null&&!Objects.equals(request.parentPlanId(),
                plan.getParentPlan()==null?null:plan.getParentPlan().getId()))
            throw new IllegalArgumentException("No se puede cambiar el plan principal.");
        var before=Map.of("titulo",plan.getTitle(),"version",plan.getVersion());
        plan.setAcademicPeriod(period);plan.setTitle(request.title().trim());
        plan.setLearningPurpose(request.learningPurpose());plan.setCriteria(request.criteria());
        plan.setEvidence(request.evidence());plan.setInstruments(request.instruments());
        plan.setCompetencies(selected);plan.setCapacities(selectedCapacities);
        plan.setUpdatedAt(LocalDateTime.now(LIMA));
        var saved=plans.saveAndFlush(plan);
        audit.logChange(auth.getName(),"ACTUALIZAR_PLAN_PEDAGOGICO","PLAN_PEDAGOGICO",id,before,
                Map.of("titulo",saved.getTitle(),"version",saved.getVersion()),null,auth.getName());
        return planDto(saved);
    }

    private AssessmentInstrument.InstrumentType instrumentType(String value){
        try{return AssessmentInstrument.InstrumentType.valueOf(value.trim().toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException ex){throw new IllegalArgumentException("Tipo de instrumento inválido.");}
    }

    @GetMapping("/instruments") @Transactional(readOnly=true)
    public List<InstrumentDto> listInstruments(Authentication auth,
            @RequestParam(required=false) Long academicYearId,@RequestParam(required=false) Long courseId,
            @RequestParam(required=false) Long academicPeriodId){
        List<Long> visibleCourses=null;
        if(isTeacher(auth))visibleCourses=courses.findByTeacher_IdAndActivoTrue(currentTeacher(auth).getId())
                .stream().map(course->java.util.Objects.requireNonNull(course).getId()).toList();
        var selectedCourseIds=visibleCourses;
        return instruments.findAll().stream()
                .filter(i->selectedCourseIds==null||selectedCourseIds.contains(i.getCourse().getId()))
                .filter(i->courseId==null||Objects.equals(i.getCourse().getId(),courseId))
                .filter(i->academicYearId==null||i.getCourse().getAcademicYear()!=null
                        &&Objects.equals(i.getCourse().getAcademicYear().getId(),academicYearId))
                .filter(i->academicPeriodId==null||Objects.equals(i.getAcademicPeriod().getId(),academicPeriodId))
                .map(this::instrumentDto).toList();
    }

    @PostMapping("/instruments") @Transactional
    public InstrumentDto createInstrument(@Valid @RequestBody InstrumentInput request,Authentication auth){
        var instrument=buildInstrument(null,request,auth);
        var saved=instruments.save(Objects.requireNonNull(instrument));
        audit.logChange(auth.getName(),"CREAR_INSTRUMENTO","INSTRUMENTO_EVALUACION",saved.getId(),null,
                Map.of("tipo",saved.getInstrumentType().name(),"cursoId",saved.getCourse().getId()),
                null,auth.getName());
        return instrumentDto(saved);
    }

    @PutMapping("/instruments/{id}") @Transactional
    public InstrumentDto updateInstrument(@PathVariable Long id,@Valid @RequestBody InstrumentInput request,
                                          Authentication auth){
        var existing=instruments.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Instrumento de evaluación no encontrado."));
        if(request.version()==null||!Objects.equals(request.version(),existing.getVersion()))
            throw new ConflictException("El instrumento cambió desde su consulta. Actualiza antes de guardar.");
        String previousTitle=existing.getTitle();
        var updated=buildInstrument(existing,request,auth);
        var saved=instruments.saveAndFlush(java.util.Objects.requireNonNull(updated));
        audit.logChange(auth.getName(),"ACTUALIZAR_INSTRUMENTO","INSTRUMENTO_EVALUACION",id,
                Map.of("titulo",previousTitle),Map.of("titulo",saved.getTitle()),null,auth.getName());
        return instrumentDto(saved);
    }

    private AssessmentInstrument buildInstrument(AssessmentInstrument current,InstrumentInput request,
                                                  Authentication auth){
        var course=authorizedCourse(request.courseId(),auth);
        var period=periodForCourse(request.academicPeriodId(),course);
        Competency competency=null;
        if(request.competencyId()!=null){
            competency=competencies.findById(Objects.requireNonNull(request.competencyId()))
                    .orElseThrow(()->new IllegalArgumentException("Competencia no encontrada."));
            if(!Objects.equals(competency.getCourse().getId(),course.getId()))
                throw new IllegalArgumentException("La competencia debe pertenecer al curso seleccionado.");
        }
        Evaluation evaluation=null;
        if(request.evaluationId()!=null){
            evaluation=evaluations.findById(Objects.requireNonNull(request.evaluationId()))
                    .orElseThrow(()->new IllegalArgumentException("Evaluación no encontrada."));
            if(!Objects.equals(evaluation.getCourse().getId(),course.getId())
                    ||evaluation.getAcademicPeriod()==null
                    ||!Objects.equals(evaluation.getAcademicPeriod().getId(),period.getId()))
                throw new IllegalArgumentException("La evaluación debe corresponder al curso y periodo seleccionados.");
        }
        var target=current==null?AssessmentInstrument.builder():AssessmentInstrument.builder()
                .id(current.getId()).createdBy(current.getCreatedBy()).createdAt(current.getCreatedAt())
                .version(current.getVersion());
        return target.course(course).academicPeriod(period).competency(competency).evaluation(evaluation)
                .instrumentType(instrumentType(request.instrumentType())).title(request.title().trim())
                .criteria(request.criteria()).evidence(request.evidence()).rubric(request.rubric())
                .createdBy(current==null?auth.getName():current.getCreatedBy())
                .createdAt(current==null?LocalDateTime.now(LIMA):current.getCreatedAt())
                .updatedAt(LocalDateTime.now(LIMA)).build();
    }

    @GetMapping("/follow-ups") @Transactional(readOnly=true)
    public List<FollowUpDto> listFollowUps(Authentication auth,@RequestParam(required=false) Long studentId,
            @RequestParam(required=false) Long courseId,@RequestParam(required=false) Long academicPeriodId){
        Long ownTeacherId=isTeacher(auth)?currentTeacher(auth).getId():null;
        return followUps.findAll().stream()
                .filter(f->ownTeacherId==null||Objects.equals(f.getTeacher().getId(),ownTeacherId))
                .filter(f->studentId==null||Objects.equals(f.getStudent().getId(),studentId))
                .filter(f->courseId==null||Objects.equals(f.getCourse().getId(),courseId))
                .filter(f->academicPeriodId==null||Objects.equals(f.getAcademicPeriod().getId(),academicPeriodId))
                .map(this::followUpDto).toList();
    }

    @PostMapping("/follow-ups") @Transactional
    public FollowUpDto createFollowUp(@Valid @RequestBody FollowUpInput request,Authentication auth){
        var course=authorizedCourse(request.courseId(),auth);
        var period=periodForCourse(request.academicPeriodId(),course);
        var competency=competencies.findById(Objects.requireNonNull(request.competencyId()))
                .orElseThrow(()->new IllegalArgumentException("Competencia no encontrada."));
        if(!competency.isActivo())throw new IllegalArgumentException("No se puede abrir un seguimiento para una competencia inactiva.");
        if(!Objects.equals(competency.getCourse().getId(),course.getId()))
            throw new IllegalArgumentException("La competencia debe pertenecer al curso seleccionado.");
        var student=students.findById(Objects.requireNonNull(request.studentId()))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado."));
        if(enrollments.findByStudent_IdAndCourse_Id(student.getId(),course.getId())
                .filter(enrollment->Objects.requireNonNull(enrollment).isActivo()).isEmpty())
            throw new IllegalArgumentException("El estudiante no está matriculado en el curso.");
        Teacher teacher;
        if(isTeacher(auth)){
            teacher=currentTeacher(auth);
            if(request.teacherId()!=null&&!Objects.equals(request.teacherId(),teacher.getId()))
                throw new AccessDeniedException("No puede asignar el seguimiento a otro docente.");
        }else{
            Long teacherId=request.teacherId()==null
                    ?course.getTeacher()==null?null:course.getTeacher().getId():request.teacherId();
            if(teacherId==null)throw new IllegalArgumentException("Debe asignarse un docente responsable.");
            teacher=teachers.findById(Objects.requireNonNull(teacherId))
                    .orElseThrow(()->new IllegalArgumentException("Docente no encontrado."));
            if(!teacher.isActivo()||course.getTeacher()==null
                    ||!Objects.equals(course.getTeacher().getId(),teacher.getId()))
                throw new IllegalArgumentException("El responsable debe ser el docente asignado al curso.");
        }
        var now=LocalDateTime.now(LIMA);
        var item=PedagogicalFollowUp.builder().student(student).course(course).competency(competency)
                .academicPeriod(period).teacher(teacher).identifiedAt(request.identifiedAt())
                .reason(request.reason().trim()).reinforcementAction(request.reinforcementAction().trim())
                .followUpDate(request.followUpDate()).outcome(request.outcome()).observations(request.observations())
                .createdBy(auth.getName()).createdAt(now).updatedAt(now).build();
        var saved=followUps.save(Objects.requireNonNull(item));
        audit.logChange(auth.getName(),"CREAR_SEGUIMIENTO_PEDAGOGICO","SEGUIMIENTO_PEDAGOGICO",saved.getId(),
                null,Map.of("estudianteId",student.getId(),"cursoId",course.getId(),
                        "competenciaId",competency.getId()),null,auth.getName());
        return followUpDto(saved);
    }

    @PutMapping("/follow-ups/{id}") @Transactional
    public FollowUpDto updateFollowUp(@PathVariable Long id,@Valid @RequestBody FollowUpUpdate request,
                                      Authentication auth){
        var item=followUps.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Seguimiento pedagógico no encontrado."));
        if(request.version()==null||!Objects.equals(request.version(),item.getVersion()))
            throw new ConflictException("El seguimiento cambió desde su consulta. Actualiza antes de guardar.");
        authorizedCourse(item.getCourse().getId(),auth);
        if(isTeacher(auth)&&!Objects.equals(item.getTeacher().getId(),currentTeacher(auth).getId()))
            throw new AccessDeniedException("El seguimiento está asignado a otro docente.");
        PedagogicalFollowUp.FollowUpStatus status;
        try{status=PedagogicalFollowUp.FollowUpStatus.valueOf(request.status().trim().toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException ex){throw new IllegalArgumentException("Estado de seguimiento inválido.");}
        if(status==PedagogicalFollowUp.FollowUpStatus.CLOSED
                &&(request.outcome()==null||request.outcome().isBlank()))
            throw new IllegalArgumentException("Registre el resultado antes de cerrar el seguimiento.");
        var previousStatus=item.getStatus();
        item.setReinforcementAction(request.reinforcementAction().trim());
        item.setFollowUpDate(request.followUpDate());item.setOutcome(request.outcome());
        item.setObservations(request.observations());item.setStatus(status);
        item.setUpdatedAt(LocalDateTime.now(LIMA));
        var saved=followUps.saveAndFlush(item);
        audit.logChange(auth.getName(),"ACTUALIZAR_SEGUIMIENTO_PEDAGOGICO","SEGUIMIENTO_PEDAGOGICO",id,
                Map.of("estado",previousStatus.name()),Map.of("estado",saved.getStatus().name()),
                null,auth.getName());
        return followUpDto(saved);
    }
}

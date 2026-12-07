package pe.edu.blenkir.ssacb.competency;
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
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/competencies")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
public class CompetencyController {
    private final CompetencyRepository competencies;
    private final CompetencyCapacityRepository capacities;
    private final CompetencyResultRepository results;
    private final CourseRepository courses;
    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final AuditService audit;
    private final AcademicPeriodRepository periods;
    private final AcademicPeriodService periodService;
    private final AcademicPeriodWorkflowService periodWorkflow;
    private final AcademicHistoryRepository history;
    public CompetencyController(CompetencyRepository competencies,CompetencyCapacityRepository capacities,
     CompetencyResultRepository results,CourseRepository courses,
     TeacherRepository teachers,StudentRepository students,EnrollmentRepository enrollments,AuditService audit,
     AcademicPeriodRepository periods,AcademicPeriodService periodService,
     AcademicPeriodWorkflowService periodWorkflow,AcademicHistoryRepository history){
        this.competencies=competencies;this.capacities=capacities;this.results=results;this.courses=courses;this.teachers=teachers;this.students=students;this.enrollments=enrollments;this.audit=audit;this.periods=periods;this.periodService=periodService;this.periodWorkflow=periodWorkflow;this.history=history;
    }
    public record CompetencyInput(@NotNull Long cursoId,@NotBlank String nombre,String descripcion){}
    public record ResultInput(@NotNull Long competenciaId,@NotNull Long estudianteId,@NotNull Long periodoId,
            @NotBlank String nivel,String conclusion,String fortalezas,String dificultades,String aspectosMejora,
            String sugerencias,String recomendaciones,String evidencias,String avance,Long version){}
    public record CapacityInput(@NotBlank @Size(max=200) String name,@Size(max=1000) String description){}
    public record CompetencyUpdate(@NotNull Long cursoId,@NotBlank String nombre,String descripcion){}
    public record CompetencyDto(Long id,Long cursoId,String curso,String nombre,String descripcion,boolean activo){}
    public record CapacityDto(Long id,Long competencyId,String name,String description,boolean active){}
    public record ResultDto(Long id,Long competenciaId,String competencia,Long estudianteId,String estudiante,
            String periodo,String nivel,String conclusion,String fortalezas,String dificultades,String aspectosMejora,
            String sugerencias,String recomendaciones,String evidencias,String avance,Long version,
            Long cursoId,String curso,Long academicYearId,Integer academicYear,String grado,String seccion,
            Long docenteId,Long academicPeriodId){}
    static CompetencyDto dto(Competency c){return new CompetencyDto(c.getId(),c.getCourse().getId(),c.getCourse().getNombre(),c.getNombre(),c.getDescripcion(),c.isActivo());}
    static CapacityDto dto(CompetencyCapacity c){return new CapacityDto(c.getId(),c.getCompetency().getId(),c.getName(),c.getDescription(),c.isActive());}
    static ResultDto dto(CompetencyResult r){
        var course=r.getCompetency().getCourse();
        var year=course.getAcademicYear();
        var period=r.getAcademicPeriod();
        return new ResultDto(r.getId(),r.getCompetency().getId(),r.getCompetency().getNombre(),
                r.getStudent().getId(),r.getStudent().getNombres()+" "+r.getStudent().getApellidos(),
                r.getPeriodo(),r.getNivel(),r.getConclusion(),r.getFortalezas(),r.getDificultades(),
                r.getAspectosMejora(),r.getSugerencias(),r.getRecomendaciones(),r.getEvidencias(),
                r.getAvance(),r.getVersion(),course.getId(),course.getNombre(),year==null?null:year.getId(),
                year==null?null:year.getYear(),course.getGrado(),course.getSeccion(),
                course.getTeacher()==null?null:course.getTeacher().getId(),period==null?null:period.getId());
    }
    private Map<String,Object> snapshot(CompetencyResult result){
        var value=new LinkedHashMap<String,Object>();
        value.put("nivel",result.getNivel());
        value.put("conclusion",result.getConclusion());
        value.put("fortalezas",result.getFortalezas());
        value.put("dificultades",result.getDificultades());
        value.put("aspectosMejora",result.getAspectosMejora());
        value.put("sugerencias",result.getSugerencias());
        value.put("recomendaciones",result.getRecomendaciones());
        value.put("evidencias",result.getEvidencias());
        value.put("avance",result.getAvance());
        return value;
    }

    private void allowed(Course c,Authentication a){
        if(a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_DOCENTE"))){
            var t=teachers.findByUser_Username(a.getName()).orElseThrow();
            if(!t.isActivo())throw new IllegalArgumentException("El docente está inactivo.");
            if(c.getTeacher()==null||!Objects.equals(c.getTeacher().getId(),t.getId()))throw new org.springframework.security.access.AccessDeniedException("Curso no asignado");
        }
    }
    @GetMapping @Transactional(readOnly=true)
    public List<CompetencyDto> list(Authentication a){
        if(a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_DOCENTE"))){
            var t=teachers.findByUser_Username(a.getName()).orElseThrow();
            var ids=courses.findByTeacher_IdAndActivoTrue(t.getId()).stream()
                    .map(course->Objects.requireNonNull(course).getId()).toList();
            return competencies.findAll().stream().filter(c->ids.contains(c.getCourse().getId())).map(CompetencyController::dto).toList();
        }
        return competencies.findAll().stream().map(CompetencyController::dto).toList();
    }
    @PostMapping @Transactional
    public CompetencyDto create(@Valid @RequestBody CompetencyInput r,Authentication a){
        var course=courses.findById(Objects.requireNonNull(r.cursoId()))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        allowed(course,a);
        var competency=Objects.requireNonNull(Competency.builder().course(course).nombre(r.nombre())
                .descripcion(r.descripcion()).build());
        var c=competencies.save(competency);
        audit.log(a.getName(),"CREAR","COMPETENCIA",c.getId());return dto(c);
    }
    @GetMapping("/{id}/capacities") @Transactional(readOnly=true)
    public List<CapacityDto> capacities(@PathVariable Long id,Authentication a){
        var competency=competencies.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Competencia no encontrada."));
        allowed(competency.getCourse(),a);
        return capacities.findByCompetency_IdOrderById(id).stream()
                .map(CompetencyController::dto).toList();
    }
    @PostMapping("/{id}/capacities") @Transactional
    public CapacityDto addCapacity(@PathVariable Long id,@Valid @RequestBody CapacityInput request,
                                   Authentication a){
        var competency=competencies.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Competencia no encontrada."));
        allowed(competency.getCourse(),a);
        if(!competency.isActivo())throw new IllegalArgumentException("No se puede ampliar una competencia inactiva.");
        if(capacities.findByCompetency_IdOrderById(id).stream()
                .anyMatch(existing->existing.getName().equalsIgnoreCase(request.name().trim())))
            throw new IllegalArgumentException("La capacidad ya existe en esta competencia.");
        var saved=capacities.save(Objects.requireNonNull(CompetencyCapacity.builder()
                .competency(competency).name(request.name().trim()).description(request.description()).build()));
        audit.log(a.getName(),"CREAR","CAPACIDAD_COMPETENCIA",saved.getId());
        return dto(saved);
    }
    @PutMapping("/{id}") @Transactional
    public CompetencyDto update(@PathVariable Long id,@Valid @RequestBody CompetencyUpdate r,Authentication a){
        var competency=competencies.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Competencia no encontrada"));
        var course=courses.findById(Objects.requireNonNull(r.cursoId()))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        allowed(course,a);
        competency.setCourse(course);competency.setNombre(r.nombre());competency.setDescripcion(r.descripcion());
        var saved=competencies.save(competency);
        audit.log(a.getName(),"ACTUALIZAR","COMPETENCIA",saved.getId());
        return dto(saved);
    }
    @PatchMapping("/{id}/status") @Transactional
    public CompetencyDto status(@PathVariable Long id,@RequestParam boolean active,Authentication a){
        var competency=competencies.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Competencia no encontrada"));
        allowed(competency.getCourse(),a);
        if(!active&&!results.findByCompetency_Id(competency.getId()).isEmpty())
            throw new IllegalArgumentException("No se puede desactivar una competencia con resultados históricos.");
        competency.setActivo(active);
        var saved=competencies.save(competency);
        audit.log(a.getName(),active?"ACTIVAR":"DESACTIVAR","COMPETENCIA",saved.getId());
        return dto(saved);
    }
    @GetMapping("/results") @Transactional
    public List<ResultDto> results(Authentication a,
            @RequestParam(required=false) Long studentId,
            @RequestParam(required=false) Long courseId,
            @RequestParam(required=false) String grade,
            @RequestParam(required=false) String section,
            @RequestParam(required=false) Long teacherId,
            @RequestParam(required=false) Long academicYearId,
            @RequestParam(required=false) Long academicPeriodId){
        List<ResultDto> response;
        List<Long> allowedCourseIds=null;
        Long effectiveTeacherId=teacherId;
        if(a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_DOCENTE"))){
            var t=teachers.findByUser_Username(a.getName()).orElseThrow();
            allowedCourseIds=courses.findByTeacher_IdAndActivoTrue(t.getId()).stream()
                    .map(course->Objects.requireNonNull(course).getId()).toList();
            if(effectiveTeacherId!=null&&!Objects.equals(effectiveTeacherId,t.getId()))return List.of();
            effectiveTeacherId=t.getId();
        }
        final List<Long> visibleCourseIds=allowedCourseIds;
        final Long filteredTeacherId=effectiveTeacherId;
        response=results.findAll().stream()
                .filter(r->visibleCourseIds==null||visibleCourseIds.contains(r.getCompetency().getCourse().getId()))
                .filter(r->studentId==null||Objects.equals(r.getStudent().getId(),studentId))
                .filter(r->courseId==null||Objects.equals(r.getCompetency().getCourse().getId(),courseId))
                .filter(r->grade==null||grade.isBlank()||Objects.equals(r.getCompetency().getCourse().getGrado(),grade))
                .filter(r->section==null||section.isBlank()||Objects.equals(r.getCompetency().getCourse().getSeccion(),section))
                .filter(r->filteredTeacherId==null||r.getCompetency().getCourse().getTeacher()!=null
                        &&Objects.equals(r.getCompetency().getCourse().getTeacher().getId(),filteredTeacherId))
                .filter(r->academicYearId==null||r.getCompetency().getCourse().getAcademicYear()!=null
                        &&Objects.equals(r.getCompetency().getCourse().getAcademicYear().getId(),academicYearId))
                .filter(r->academicPeriodId==null||r.getAcademicPeriod()!=null
                        &&Objects.equals(r.getAcademicPeriod().getId(),academicPeriodId))
                .map(CompetencyController::dto).toList();
        audit.logChange(a.getName(),"CONSULTAR_LOGROS","COMPETENCIA_RESULTADO","LISTA",null,
                Map.of("registros",response.size()),null,null);
        return response;
    }
    @PostMapping("/results") @Transactional
    public ResultDto save(@Valid @RequestBody ResultInput r,Authentication a){
        if(!Set.of("AD","A","B","C").contains(r.nivel()))throw new IllegalArgumentException("El nivel debe ser AD, A, B o C");
        var c=competencies.findById(Objects.requireNonNull(r.competenciaId()))
                .orElseThrow(()->new IllegalArgumentException("Competencia no encontrada"));
        if(!c.isActivo())throw new IllegalArgumentException("La competencia está desactivada.");
        allowed(c.getCourse(),a);
        var period=periods.findById(Objects.requireNonNull(r.periodoId()))
                .orElseThrow(()->new IllegalArgumentException("Periodo académico no encontrado"));
        if(c.getCourse().getAcademicYear()==null
                ||!Objects.equals(c.getCourse().getAcademicYear().getId(),period.getAcademicYear().getId()))
            throw new IllegalArgumentException("La competencia y el periodo deben pertenecer al mismo año escolar.");
        if(!periodService.canWrite(period))throw new IllegalArgumentException("El periodo académico está cerrado.");
        periodWorkflow.ensureCourseNotSubmitted(period.getId(),c.getCourse().getId());
        var s=students.findById(Objects.requireNonNull(r.estudianteId()))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado"));
        if(enrollments.findByStudent_IdAndCourse_Id(s.getId(),c.getCourse().getId())
                .filter(enrollment->Objects.requireNonNull(enrollment).isActivo()).isEmpty())
            throw new IllegalArgumentException("Estudiante no matriculado en el curso");
        var result=results.findByCompetency_IdAndStudent_IdAndAcademicPeriod_Id(c.getId(),s.getId(),period.getId())
                .orElse(CompetencyResult.builder().competency(c).student(s).periodo(period.getName()).academicPeriod(period).build());
        if(result.getId()!=null&&(r.version()==null||!Objects.equals(r.version(),result.getVersion())))
            throw new ConflictException("El logro fue modificado desde la última consulta. Actualiza los resultados antes de guardar.");
        String previousValue=result.getNivel();
        var before=result.getId()==null?null:snapshot(result);
        result.setNivel(r.nivel());result.setConclusion(r.conclusion());
        result.setFortalezas(r.fortalezas());result.setDificultades(r.dificultades());
        result.setAspectosMejora(r.aspectosMejora());result.setSugerencias(r.sugerencias());
        result.setRecomendaciones(r.recomendaciones());result.setEvidencias(r.evidencias());
        result.setAvance(r.avance());var saved=results.saveAndFlush(result);
        audit.logChange(a.getName(),"GUARDAR_LOGRO","COMPETENCIA_RESULTADO",saved.getId(),
                before,snapshot(saved),
                null,a.getName());
        history.save(java.util.Objects.requireNonNull(AcademicHistory.builder()
                .recordType("COMPETENCY").recordId(saved.getId())
                .previousValue(previousValue).newValue(saved.getNivel())
                .responsibleUser(a.getName()).eventAt(java.time.LocalDateTime.now())
                .reason("Registro o modificación normal de competencia").build()));
        audit.log(a.getName(),"GUARDAR_LOGRO","COMPETENCIA_RESULTADO",saved.getId());return dto(saved);
    }
}

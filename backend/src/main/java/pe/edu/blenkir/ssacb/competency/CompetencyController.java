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
    private final CompetencyResultRepository results;
    private final CourseRepository courses;
    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final AuditService audit;
    private final AcademicPeriodRepository periods;
    private final AcademicPeriodService periodService;
    private final AcademicHistoryRepository history;
    public CompetencyController(CompetencyRepository competencies,CompetencyResultRepository results,CourseRepository courses,
     TeacherRepository teachers,StudentRepository students,EnrollmentRepository enrollments,AuditService audit,
     AcademicPeriodRepository periods,AcademicPeriodService periodService,AcademicHistoryRepository history){
        this.competencies=competencies;this.results=results;this.courses=courses;this.teachers=teachers;this.students=students;this.enrollments=enrollments;this.audit=audit;this.periods=periods;this.periodService=periodService;this.history=history;
    }
    public record CompetencyInput(@NotNull Long cursoId,@NotBlank String nombre,String descripcion){}
    public record ResultInput(@NotNull Long competenciaId,@NotNull Long estudianteId,@NotNull Long periodoId,@NotBlank String nivel,String conclusion){}
    public record CompetencyUpdate(@NotNull Long cursoId,@NotBlank String nombre,String descripcion){}
    public record CompetencyDto(Long id,Long cursoId,String curso,String nombre,String descripcion,boolean activo){}
    public record ResultDto(Long id,Long competenciaId,String competencia,Long estudianteId,String estudiante,String periodo,String nivel,String conclusion){}
    static CompetencyDto dto(Competency c){return new CompetencyDto(c.getId(),c.getCourse().getId(),c.getCourse().getNombre(),c.getNombre(),c.getDescripcion(),c.isActivo());}
    static ResultDto dto(CompetencyResult r){return new ResultDto(r.getId(),r.getCompetency().getId(),r.getCompetency().getNombre(),r.getStudent().getId(),r.getStudent().getNombres()+" "+r.getStudent().getApellidos(),r.getPeriodo(),r.getNivel(),r.getConclusion());}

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
    @GetMapping("/results") @Transactional(readOnly=true)
    public List<ResultDto> results(Authentication a){
        if(a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_DOCENTE"))){
            var t=teachers.findByUser_Username(a.getName()).orElseThrow();
            var ids=courses.findByTeacher_IdAndActivoTrue(t.getId()).stream()
                    .map(course->Objects.requireNonNull(course).getId()).toList();
            return results.findAll().stream().filter(r->ids.contains(r.getCompetency().getCourse().getId())).map(CompetencyController::dto).toList();
        }
        return results.findAll().stream().map(CompetencyController::dto).toList();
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
        if(!periodService.canWrite(period))throw new IllegalArgumentException("El periodo académico está cerrado.");
        var s=students.findById(Objects.requireNonNull(r.estudianteId()))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado"));
        if(enrollments.findByStudent_IdAndCourse_Id(s.getId(),c.getCourse().getId())
                .filter(enrollment->Objects.requireNonNull(enrollment).isActivo()).isEmpty())
            throw new IllegalArgumentException("Estudiante no matriculado en el curso");
        var result=results.findByCompetency_IdAndStudent_IdAndAcademicPeriod_Id(c.getId(),s.getId(),period.getId())
                .orElse(CompetencyResult.builder().competency(c).student(s).periodo(period.getName()).academicPeriod(period).build());
        String previousValue=result.getNivel();
        result.setNivel(r.nivel());result.setConclusion(r.conclusion());var saved=results.save(result);
        history.save(java.util.Objects.requireNonNull(AcademicHistory.builder()
                .recordType("COMPETENCY").recordId(saved.getId())
                .previousValue(previousValue).newValue(saved.getNivel())
                .responsibleUser(a.getName()).eventAt(java.time.LocalDateTime.now())
                .reason("Registro o modificación normal de competencia").build()));
        audit.log(a.getName(),"GUARDAR_LOGRO","COMPETENCIA_RESULTADO",saved.getId());return dto(saved);
    }
}

package pe.edu.blenkir.ssacb.enrollment;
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

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/enrollments")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')")
public class EnrollmentController {
    private final EnrollmentRepository enrollments;private final CourseRepository courses;
    private final StudentRepository students;private final AuditService audit;
    public EnrollmentController(EnrollmentRepository enrollments,CourseRepository courses,StudentRepository students,AuditService audit){this.enrollments=enrollments;this.courses=courses;this.students=students;this.audit=audit;}
    public record EnrollmentDto(Long id,Long estudianteId,String estudiante,Long cursoId,String curso,String grado,String seccion,boolean activo,Long version){}
    static EnrollmentDto dto(Enrollment e){return new EnrollmentDto(e.getId(),e.getStudent().getId(),e.getStudent().getNombres()+" "+e.getStudent().getApellidos(),e.getCourse().getId(),e.getCourse().getNombre(),e.getCourse().getGrado(),e.getCourse().getSeccion(),e.isActivo(),e.getVersion());}
    @GetMapping @Transactional(readOnly=true)
    public List<EnrollmentDto> list(){return enrollments.findAll().stream().map(EnrollmentController::dto).toList();}
    @GetMapping("/page") @Transactional(readOnly=true)
    public Page<EnrollmentDto> page(@RequestParam(required=false) Boolean active,
                                   @PageableDefault(size=20,sort="id") Pageable pageable){
        Pageable safePageable=java.util.Objects.requireNonNull(pageable);
        Page<Enrollment> result=active==null?enrollments.findAll(safePageable):enrollments.findByActivo(active,safePageable);
        return result.map(EnrollmentController::dto);
    }
    @PostMapping @Transactional
    public EnrollmentDto enroll(@RequestParam Long studentId,@RequestParam Long courseId,Authentication auth){
        var student=students.findById(Objects.requireNonNull(studentId))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado"));
        var course=courses.findById(Objects.requireNonNull(courseId))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        if(!student.isActivo()||!course.isActivo())throw new IllegalArgumentException("Estudiante o curso inactivo");
        if(!java.util.Objects.equals(student.getGrado(),course.getGrado()) || !java.util.Objects.equals(student.getSeccion(),course.getSeccion()))
            throw new IllegalArgumentException("El grado y sección del estudiante deben coincidir con el curso");
        var e=enrollments.findByStudent_IdAndCourse_Id(studentId,courseId).orElse(Enrollment.builder().student(student).course(course).build());
        boolean previous=e.isActivo();
        e.setActivo(true);var saved=enrollments.saveAndFlush(e);
        audit.logChange(auth.getName(),"MATRICULAR","MATRICULA",saved.getId(),
                Map.of("estudianteId",studentId,"cursoId",courseId,"activo",previous),
                Map.of("estudianteId",studentId,"cursoId",courseId,"activo",true),null,auth.getName());
        return dto(saved);
    }
    @PatchMapping("/{id}/status") @Transactional
    public EnrollmentDto status(@PathVariable Long id,@RequestParam boolean active,@RequestParam Long version,Authentication auth){
        var e=enrollments.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Matrícula no encontrada"));
        if(!Objects.equals(version,e.getVersion()))
            throw new ConflictException("La matrícula fue modificada desde la última consulta. Actualiza la lista antes de guardar.");
        boolean previous=e.isActivo();
        e.setActivo(active);
        audit.logChange(auth.getName(),active?"REACTIVAR":"DESACTIVAR","MATRICULA",id,
                Map.of("activo",previous),Map.of("activo",active),null,auth.getName());
        return dto(enrollments.saveAndFlush(e));
    }
}

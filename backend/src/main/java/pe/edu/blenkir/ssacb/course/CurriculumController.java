package pe.edu.blenkir.ssacb.course;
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
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/curriculum")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class CurriculumController {
    private final CourseRepository courses;private final TeacherRepository teachers;private final AuditService audit;
    public CurriculumController(CourseRepository courses,TeacherRepository teachers,AuditService audit){this.courses=courses;this.teachers=teachers;this.audit=audit;}
    public record Assignment(@NotNull Long cursoId,Long docenteId){}
    @GetMapping @Transactional(readOnly=true)
    public List<CourseController.CourseDto> list(){return courses.findAll().stream().map(CourseController::dto).toList();}
    @PutMapping("/assignment") @Transactional
    public CourseController.CourseDto assign(@Valid @RequestBody Assignment r,Authentication auth){
        var course=courses.findById(Objects.requireNonNull(r.cursoId()))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        Long teacherId=r.docenteId();
        var teacher=teacherId==null?null:teachers.findById(Objects.requireNonNull(teacherId))
                .orElseThrow(()->new IllegalArgumentException("Docente no encontrado"));
        if(teacher!=null&&!teacher.isActivo())throw new IllegalArgumentException("No se puede asignar un docente inactivo.");
        course.setTeacher(teacher);
        audit.log(auth.getName(),"ASIGNAR_DOCENTE","CURSO",course.getId());return CourseController.dto(courses.save(course));
    }
}

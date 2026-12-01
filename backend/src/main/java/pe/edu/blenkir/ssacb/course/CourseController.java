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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final CourseRepository courses; private final TeacherRepository teachers; private final EnrollmentRepository enrollments; private final AcademicYearRepository academicYears;
    public CourseController(CourseRepository courses,TeacherRepository teachers,EnrollmentRepository enrollments,AcademicYearRepository academicYears){this.courses=courses;this.teachers=teachers;this.enrollments=enrollments;this.academicYears=academicYears;}
    public record CourseDto(Long id,String codigo,String nombre,String grado,String seccion,String periodo,Long docenteId,String docente,boolean activo,Long academicYearId,Integer academicYear){}
    public record SaveCourse(@NotBlank String codigo,@NotBlank String nombre,String grado,String seccion,String periodo,Long docenteId,@NotNull Long academicYearId){}
    public static CourseDto dto(Course c){return new CourseDto(c.getId(),c.getCodigo(),c.getNombre(),c.getGrado(),c.getSeccion(),c.getPeriodo(),c.getTeacher()==null?null:c.getTeacher().getId(),c.getTeacher()==null?null:c.getTeacher().getNombres()+" "+c.getTeacher().getApellidos(),c.isActivo(),c.getAcademicYear()==null?null:c.getAcademicYear().getId(),c.getAcademicYear()==null?null:c.getAcademicYear().getYear());}

    @GetMapping @Transactional(readOnly = true) @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE','SECRETARIA')")
    public List<CourseDto> all(Authentication a){
        boolean teacher=a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_DOCENTE"));
        if(teacher){var t=teachers.findByUser_Username(a.getName()).orElseThrow();return courses.findByTeacher_IdAndActivoTrue(t.getId()).stream().map(CourseController::dto).toList();}
        return courses.findAll().stream().map(CourseController::dto).toList();
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA','DOCENTE')")
    public Page<CourseDto> page(@RequestParam(required=false) String q,
                                @RequestParam(required=false) Boolean active,
                                @PageableDefault(size=20,sort="id") Pageable pageable) {
        Page<Course> result;
        Pageable safePageable=java.util.Objects.requireNonNull(pageable);
        if(q!=null&&!q.isBlank())result=courses.findByCodigoContainingIgnoreCaseOrNombreContainingIgnoreCase(q,q,safePageable);
        else if(active!=null)result=courses.findByActivo(active,safePageable);
        else result=courses.findAll(safePageable);
        return result.map(CourseController::dto);
    }

    @PostMapping @Transactional @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CourseDto create(@Valid @RequestBody SaveCourse x){
        if(courses.findAll().stream().anyMatch(c->c.getCodigo().equalsIgnoreCase(x.codigo().trim())))
            throw new IllegalArgumentException("El código de curso ya existe");
        Long teacherId=x.docenteId();
        var teacher=teacherId==null?null:teachers.findById(Objects.requireNonNull(teacherId))
                .orElseThrow(()->new IllegalArgumentException("Docente no encontrado"));
        if(teacher!=null&&!teacher.isActivo())throw new IllegalArgumentException("No se puede asignar un docente inactivo.");
        var academicYear=academicYears.findById(Objects.requireNonNull(x.academicYearId()))
                .orElseThrow(()->new IllegalArgumentException("Año escolar no encontrado."));
        var course=Objects.requireNonNull(Course.builder().codigo(x.codigo()).nombre(x.nombre())
                .grado(x.grado()).seccion(x.seccion()).periodo(null).academicYear(academicYear).teacher(teacher).build());
        return dto(courses.save(course));
    }

    @PutMapping("/{id}") @Transactional @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CourseDto update(@PathVariable Long id,@Valid @RequestBody SaveCourse x){
        var course=courses.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        if(courses.findAll().stream().anyMatch(c->!Objects.equals(c.getId(),id)&&c.getCodigo().equalsIgnoreCase(x.codigo().trim())))
            throw new IllegalArgumentException("El código de curso ya existe");
        var teacher=x.docenteId()==null?null:teachers.findById(Objects.requireNonNull(x.docenteId()))
                .orElseThrow(()->new IllegalArgumentException("Docente no encontrado"));
        if(teacher!=null&&!teacher.isActivo())throw new IllegalArgumentException("No se puede asignar un docente inactivo.");
        var academicYear=academicYears.findById(Objects.requireNonNull(x.academicYearId()))
                .orElseThrow(()->new IllegalArgumentException("Año escolar no encontrado."));
        course.setCodigo(x.codigo().trim());course.setNombre(x.nombre());course.setGrado(x.grado());
        course.setSeccion(x.seccion());course.setPeriodo(null);course.setAcademicYear(academicYear);course.setTeacher(teacher);
        return dto(courses.save(course));
    }

    @PatchMapping("/{id}/status") @Transactional @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CourseDto status(@PathVariable Long id,@RequestParam boolean active){
        var course=courses.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        course.setActivo(active);
        return dto(courses.save(course));
    }

    @GetMapping("/{id}/students") @Transactional(readOnly = true) @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public List<StudentController.StudentDto> students(@PathVariable Long id,Authentication a){
        var course=courses.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        if(a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_DOCENTE"))){
            var teacher=teachers.findByUser_Username(a.getName()).orElseThrow();
            if(course.getTeacher()==null||!Objects.equals(course.getTeacher().getId(),teacher.getId()))
                throw new IllegalArgumentException("El curso no está asignado al docente actual.");
        }
        return enrollments.findByCourse_IdAndActivoTrue(id).stream()
                .map(enrollment->Objects.requireNonNull(enrollment).getStudent())
                .map(StudentController::dto).toList();
    }

}

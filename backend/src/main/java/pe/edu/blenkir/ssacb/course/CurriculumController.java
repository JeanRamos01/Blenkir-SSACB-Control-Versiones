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
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/curriculum")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class CurriculumController {
    private final CourseRepository courses;private final TeacherRepository teachers;private final AuditService audit;
    private final SchoolScheduleRepository schedules;
    public CurriculumController(CourseRepository courses,TeacherRepository teachers,AuditService audit,SchoolScheduleRepository schedules){this.courses=courses;this.teachers=teachers;this.audit=audit;this.schedules=schedules;}
    public record Assignment(@NotNull Long cursoId,Long docenteId,Integer weeklyHours,Boolean tutor){}
    public record LoadCourse(Long id,String curso,String grado,String seccion,String periodo,Long docenteId,
            String docente,Integer weeklyHours,boolean tutor,boolean sinDocente,boolean sinHorario){}
    public record LoadSchedule(Long id,Long cursoId,String curso,String docente,Integer diaSemana,
            java.time.LocalTime horaInicio,java.time.LocalTime horaFin,String aula){}
    public record CurriculumLoad(List<LoadCourse> cursos,List<LoadSchedule> horarios,
            long cursosSinDocente,long cursosSinHorario,long cursosSinHoras,long tutores){}
    @GetMapping @Transactional(readOnly=true)
    public List<CourseController.CourseDto> list(){return courses.findAll().stream().map(CourseController::dto).toList();}
    @GetMapping("/load") @Transactional(readOnly=true)
    public CurriculumLoad load(@RequestParam(required=false) Long yearId){
        var courseList=courses.findAll().stream().filter(course->java.util.Objects.requireNonNull(course).isActivo())
                .filter(course->yearId==null||course.getAcademicYear()!=null&&Objects.equals(course.getAcademicYear().getId(),yearId)).toList();
        Set<Long> ids=courseList.stream().map(course->java.util.Objects.requireNonNull(course).getId()).collect(Collectors.toSet());
        var scheduleList=ids.isEmpty()?List.<SchoolSchedule>of():schedules.findByCourse_IdInOrderByDiaSemanaAscHoraInicioAsc(List.copyOf(ids));
        Set<Long> scheduledIds=scheduleList.stream().map(schedule->schedule.getCourse().getId()).collect(Collectors.toSet());
        var courseDtos=courseList.stream().map(course->new LoadCourse(course.getId(),course.getNombre(),
                course.getGrado(),course.getSeccion(),course.getPeriodo(),
                course.getTeacher()==null?null:course.getTeacher().getId(),
                course.getTeacher()==null?null:course.getTeacher().getNombres()+" "+course.getTeacher().getApellidos(),
                course.getWeeklyHours(),course.isTutor(),course.getTeacher()==null,!scheduledIds.contains(course.getId()))).toList();
        var scheduleDtos=scheduleList.stream().map(schedule->new LoadSchedule(schedule.getId(),schedule.getCourse().getId(),
                schedule.getCourse().getNombre(),schedule.getCourse().getTeacher()==null?null:
                schedule.getCourse().getTeacher().getNombres()+" "+schedule.getCourse().getTeacher().getApellidos(),
                schedule.getDiaSemana(),schedule.getHoraInicio(),schedule.getHoraFin(),schedule.getAula())).toList();
        return new CurriculumLoad(courseDtos,scheduleDtos,courseDtos.stream().filter(course->java.util.Objects.requireNonNull(course).sinDocente()).count(),
                courseDtos.stream().filter(course->java.util.Objects.requireNonNull(course).sinHorario()).count(),
                courseDtos.stream().filter(course->course.weeklyHours()==null).count(),
                courseDtos.stream().filter(course->java.util.Objects.requireNonNull(course).tutor()).count());
    }
    @PutMapping("/assignment") @Transactional
    public CourseController.CourseDto assign(@Valid @RequestBody Assignment r,Authentication auth){
        var course=courses.findById(Objects.requireNonNull(r.cursoId()))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        Long teacherId=r.docenteId();
        var teacher=teacherId==null?null:teachers.findById(Objects.requireNonNull(teacherId))
                .orElseThrow(()->new IllegalArgumentException("Docente no encontrado"));
        if(teacher!=null&&!teacher.isActivo())throw new IllegalArgumentException("No se puede asignar un docente inactivo.");
        course.setTeacher(teacher);
        if(r.weeklyHours()!=null){
            if(r.weeklyHours()<1||r.weeklyHours()>60)throw new IllegalArgumentException("Las horas semanales deben estar entre 1 y 60.");
            course.setWeeklyHours(r.weeklyHours());
        }
        if(r.tutor()!=null)course.setTutor(r.tutor());
        audit.log(auth.getName(),"ASIGNAR_DOCENTE","CURSO",course.getId());return CourseController.dto(courses.save(course));
    }
}

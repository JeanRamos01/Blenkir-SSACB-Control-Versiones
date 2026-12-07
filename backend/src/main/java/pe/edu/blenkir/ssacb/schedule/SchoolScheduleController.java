package pe.edu.blenkir.ssacb.schedule;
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
import java.time.LocalTime;
import java.util.*;

@RestController
@RequestMapping("/api/schedules")
public class SchoolScheduleController {
    private final SchoolScheduleRepository schedules;
    private final CourseRepository courses;
    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final AuditService audit;
    public SchoolScheduleController(SchoolScheduleRepository schedules,CourseRepository courses,TeacherRepository teachers,
        StudentRepository students,EnrollmentRepository enrollments,AuditService audit){
        this.schedules=schedules;this.courses=courses;this.teachers=teachers;this.students=students;this.enrollments=enrollments;this.audit=audit;
    }
    public record ScheduleRequest(@NotNull Long cursoId,@NotNull @Min(1) @Max(7) Integer diaSemana,
        @NotNull LocalTime horaInicio,@NotNull LocalTime horaFin,String aula,Long version){}
    public record ScheduleDto(Long id,Long cursoId,String curso,String grado,String seccion,Integer diaSemana,LocalTime horaInicio,LocalTime horaFin,String aula,Long version){}
    static ScheduleDto dto(SchoolSchedule x){var c=x.getCourse();return new ScheduleDto(x.getId(),c.getId(),c.getNombre(),c.getGrado(),c.getSeccion(),x.getDiaSemana(),x.getHoraInicio(),x.getHoraFin(),x.getAula(),x.getVersion());}

    @GetMapping @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA','DOCENTE','ESTUDIANTE')") @Transactional(readOnly=true)
    public List<ScheduleDto> list(Authentication auth){
        String role=auth.getAuthorities().iterator().next().getAuthority();
        if(role.equals("ROLE_DOCENTE")){
            var teacher=teachers.findByUser_Username(auth.getName()).orElseThrow();
            var ids=courses.findByTeacher_IdAndActivoTrue(teacher.getId()).stream()
                    .map(course->Objects.requireNonNull(course).getId()).toList();
            return ids.isEmpty()?List.of():schedules.findByCourse_IdInOrderByDiaSemanaAscHoraInicioAsc(ids).stream().map(SchoolScheduleController::dto).toList();
        }
        if(role.equals("ROLE_ESTUDIANTE")){
            var student=students.findByUser_Username(auth.getName()).orElseThrow();
            var ids=enrollments.findByStudent_IdAndActivoTrue(student.getId()).stream().map(e->e.getCourse().getId()).toList();
            return ids.isEmpty()?List.of():schedules.findByCourse_IdInOrderByDiaSemanaAscHoraInicioAsc(ids).stream().map(SchoolScheduleController::dto).toList();
        }
        return schedules.findAllByOrderByDiaSemanaAscHoraInicioAsc().stream().map(SchoolScheduleController::dto).toList();
    }

    @PostMapping @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public ScheduleDto create(@Valid @RequestBody ScheduleRequest r,Authentication auth){
        if(!r.horaInicio().isBefore(r.horaFin()))throw new IllegalArgumentException("Hora final debe ser posterior a la inicial");
        var course=courses.findById(Objects.requireNonNull(r.cursoId()))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        for(var other:schedules.findAllByOrderByDiaSemanaAscHoraInicioAsc()){
            if(!other.getDiaSemana().equals(r.diaSemana()) ||
               !(r.horaInicio().isBefore(other.getHoraFin()) && other.getHoraInicio().isBefore(r.horaFin())))continue;
            var existing=other.getCourse();
            boolean sameSection=Objects.equals(existing.getGrado(),course.getGrado())&&Objects.equals(existing.getSeccion(),course.getSeccion());
            boolean sameTeacher=course.getTeacher()!=null && existing.getTeacher()!=null && Objects.equals(course.getTeacher().getId(),existing.getTeacher().getId());
            boolean sameRoom=r.aula()!=null && !r.aula().isBlank() && r.aula().equalsIgnoreCase(other.getAula());
            if(sameSection || sameTeacher || sameRoom)throw new IllegalArgumentException("Cruce de horario en sección, docente o aula");
        }
        var schedule=Objects.requireNonNull(SchoolSchedule.builder().course(course).diaSemana(r.diaSemana())
                .horaInicio(r.horaInicio()).horaFin(r.horaFin()).aula(r.aula()).build());
        var item=schedules.saveAndFlush(schedule);
        audit.logChange(auth.getName(),"CREAR","HORARIO",item.getId(),null,
                Map.of("cursoId",course.getId(),"diaSemana",item.getDiaSemana(),"horaInicio",item.getHoraInicio(),
                        "horaFin",item.getHoraFin(),"aula",Objects.toString(item.getAula(),"")),null,auth.getName());
        return dto(item);
    }

    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public ScheduleDto update(@PathVariable Long id,@Valid @RequestBody ScheduleRequest r,Authentication auth){
        if(!r.horaInicio().isBefore(r.horaFin()))throw new IllegalArgumentException("Hora final debe ser posterior a la inicial");
        var schedule=schedules.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Horario no encontrado"));
        if(r.version()==null||!Objects.equals(r.version(),schedule.getVersion()))
            throw new ConflictException("El horario fue modificado desde la última consulta. Actualiza la lista antes de guardar.");
        var course=courses.findById(Objects.requireNonNull(r.cursoId()))
                .orElseThrow(()->new IllegalArgumentException("Curso no encontrado"));
        for(var other:schedules.findAllByOrderByDiaSemanaAscHoraInicioAsc()){
            if(Objects.equals(other.getId(),id)||!other.getDiaSemana().equals(r.diaSemana())||
               !(r.horaInicio().isBefore(other.getHoraFin())&&other.getHoraInicio().isBefore(r.horaFin())))continue;
            var existing=other.getCourse();
            boolean sameSection=Objects.equals(existing.getGrado(),course.getGrado())&&Objects.equals(existing.getSeccion(),course.getSeccion());
            boolean sameTeacher=course.getTeacher()!=null&&existing.getTeacher()!=null&&Objects.equals(course.getTeacher().getId(),existing.getTeacher().getId());
            boolean sameRoom=r.aula()!=null&&!r.aula().isBlank()&&r.aula().equalsIgnoreCase(other.getAula());
            if(sameSection||sameTeacher||sameRoom)throw new IllegalArgumentException("Cruce de horario en sección, docente o aula");
        }
        var before=Map.of("cursoId",schedule.getCourse().getId(),"diaSemana",schedule.getDiaSemana(),
                "horaInicio",schedule.getHoraInicio(),"horaFin",schedule.getHoraFin(),
                "aula",Objects.toString(schedule.getAula(),""));
        schedule.setCourse(course);schedule.setDiaSemana(r.diaSemana());schedule.setHoraInicio(r.horaInicio());
        schedule.setHoraFin(r.horaFin());schedule.setAula(r.aula());
        var item=schedules.saveAndFlush(schedule);
        audit.logChange(auth.getName(),"ACTUALIZAR","HORARIO",id,before,
                Map.of("cursoId",course.getId(),"diaSemana",item.getDiaSemana(),"horaInicio",item.getHoraInicio(),
                        "horaFin",item.getHoraFin(),"aula",Objects.toString(item.getAula(),"")),null,auth.getName());
        return dto(item);
    }

    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public void delete(@PathVariable Long id,Authentication auth){
        Long scheduleId=Objects.requireNonNull(id);
        var schedule=schedules.findById(scheduleId).orElseThrow(()->new IllegalArgumentException("Horario no encontrado"));
        var before=Map.of("cursoId",schedule.getCourse().getId(),"diaSemana",schedule.getDiaSemana(),
                "horaInicio",schedule.getHoraInicio(),"horaFin",schedule.getHoraFin(),
                "aula",Objects.toString(schedule.getAula(),""));
        schedules.delete(schedule);
        audit.logChange(auth.getName(),"ELIMINAR","HORARIO",scheduleId,before,null,null,auth.getName());
    }
}

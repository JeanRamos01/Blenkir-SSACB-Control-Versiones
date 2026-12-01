package pe.edu.blenkir.ssacb.reporting;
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

import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final StudentRepository students;private final TeacherRepository teachers;private final CourseRepository courses;private final GradeRepository grades;private final TeacherRepository teacherRepo;private final EnrollmentRepository enrollments;private final GuardianRepository guardians;private final GuardianStudentRepository links;
    private final AcademicYearRepository years;
    private final AcademicPeriodRepository periods;
    private final AcademicCorrectionRequestRepository corrections;
    public DashboardController(StudentRepository students,TeacherRepository teachers,CourseRepository courses,GradeRepository grades,TeacherRepository teacherRepo,EnrollmentRepository enrollments,GuardianRepository guardians,GuardianStudentRepository links,AcademicYearRepository years,AcademicPeriodRepository periods,AcademicCorrectionRequestRepository corrections){this.students=students;this.teachers=teachers;this.courses=courses;this.grades=grades;this.teacherRepo=teacherRepo;this.enrollments=enrollments;this.guardians=guardians;this.links=links;this.years=years;this.periods=periods;this.corrections=corrections;}
    @GetMapping @Transactional(readOnly = true) public Map<String,Object> dashboard(Authentication a){var role=a.getAuthorities().stream().findFirst().map(x->x.getAuthority()).orElse("");var m=new LinkedHashMap<String,Object>();m.put("role",role.replace("ROLE_",""));
        years.findAll().stream().filter(y->y.getStatus()==AcademicYear.Status.ACTIVE).findFirst().ifPresent(y->{m.put("academicYear",y.getYear());periods.findByAcademicYear_IdOrderByNumberAsc(y.getId()).stream().filter(p->p.getStatus()==AcademicPeriod.Status.OPEN).findFirst().ifPresent(p->m.put("activePeriod",p));});
        if(role.equals("ROLE_ADMINISTRADOR")||role.equals("ROLE_SECRETARIA")){m.put("students",students.countByActivoTrue());m.put("teachers",teachers.countByActivoTrue());m.put("courses",courses.countByActivoTrue());m.put("grades",grades.count());m.put("pendingCorrections",corrections.findByStatus(AcademicCorrectionRequest.Status.PENDING,org.springframework.data.domain.PageRequest.of(0,1)).getTotalElements());}else if(role.equals("ROLE_DOCENTE")){var t=teacherRepo.findByUser_Username(a.getName()).orElseThrow();var cs=courses.findByTeacher_IdAndActivoTrue(t.getId());m.put("courses",cs.size());m.put("students",cs.stream().flatMap(c->enrollments.findByCourse_IdAndActivoTrue(c.getId()).stream()).map(e->e.getStudent().getId()).distinct().count());m.put("teacher",TeacherController.dto(t));}else if(role.equals("ROLE_ESTUDIANTE")){var s=students.findByUser_Username(a.getName()).orElseThrow();m.put("student",StudentController.dto(s));m.put("courses",enrollments.findByStudent_IdAndActivoTrue(s.getId()).size());m.put("grades",grades.findByStudent_IdOrderByEvaluation_FechaDesc(s.getId()).size());}else if(role.equals("ROLE_APODERADO")){var g=guardians.findByUser_Username(a.getName()).orElseThrow();m.put("guardian",GuardianController.dto(g));m.put("children",links.findByGuardian_IdAndAutorizadoTrue(g.getId()).size());}return m;}
}

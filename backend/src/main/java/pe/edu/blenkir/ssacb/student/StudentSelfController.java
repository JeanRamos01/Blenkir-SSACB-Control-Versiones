package pe.edu.blenkir.ssacb.student;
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
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/student/me")
@PreAuthorize("hasRole('ESTUDIANTE')")
public class StudentSelfController {
    private final StudentRepository students; private final EnrollmentRepository enrollments; private final GradeRepository grades; private final AttendanceRepository attendances; private final AcademicRiskService academicRisk; private final AuditService audit;
    public StudentSelfController(StudentRepository students,EnrollmentRepository enrollments,GradeRepository grades,AttendanceRepository attendances,AcademicRiskService academicRisk,AuditService audit){this.students=students;this.enrollments=enrollments;this.grades=grades;this.attendances=attendances;this.academicRisk=academicRisk;this.audit=audit;}

    @GetMapping("/summary") @Transactional
    public Map<String,Object> summary(Authentication a){
        var student=students.findByUser_Username(a.getName()).orElseThrow();
        audit.logChange(a.getName(),"CONSULTAR_EXPEDIENTE","ESTUDIANTE",student.getId(),
                null,null,null,null);
        var out=new LinkedHashMap<String,Object>();
        out.put("student",StudentController.dto(student));
        out.put("courses",enrollments.findByStudent_IdAndActivoTrue(student.getId()).stream()
                .map(enrollment->Objects.requireNonNull(enrollment).getCourse())
                .map(CourseController::dto).toList());
        out.put("grades",grades.findByStudent_IdOrderByEvaluation_FechaDesc(student.getId()).stream()
                .map(AcademicController::gradeDto).toList());
        out.put("attendance",attendances.findByStudent_IdOrderByFechaDesc(student.getId()).stream()
                .map(AcademicController::attendanceDto).toList());
        out.put("alerts",academicRisk.listForStudent(student.getId()));
        return out;
    }
}

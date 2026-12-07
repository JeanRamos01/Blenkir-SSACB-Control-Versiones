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
import pe.edu.blenkir.ssacb.attendance.Attendance;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.finance.*;
import pe.edu.blenkir.ssacb.evaluation.EvaluationRepository;
import pe.edu.blenkir.ssacb.institutional.*;

import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final StudentRepository students;private final TeacherRepository teachers;private final CourseRepository courses;private final GradeRepository grades;private final TeacherRepository teacherRepo;private final EnrollmentRepository enrollments;private final GuardianRepository guardians;private final GuardianStudentRepository links;
    private final AcademicYearRepository years;
    private final AcademicPeriodRepository periods;
    private final AcademicCorrectionRequestRepository corrections;
    private final CompetencyRepository competencies;
    private final CompetencyResultRepository competencyResults;
    private final EvaluationRepository evaluations;
    private final AttendanceRepository attendance;
    private final StudentChargeRepository charges;
    private final StudentPaymentRepository payments;
    private final IssuedAcademicDocumentRepository documents;
    private final AcademicRiskAlertRepository academicRiskAlerts;
    public DashboardController(StudentRepository students,TeacherRepository teachers,CourseRepository courses,
            GradeRepository grades,TeacherRepository teacherRepo,EnrollmentRepository enrollments,
            GuardianRepository guardians,GuardianStudentRepository links,AcademicYearRepository years,
            AcademicPeriodRepository periods,AcademicCorrectionRequestRepository corrections,
            CompetencyRepository competencies,CompetencyResultRepository competencyResults,
            EvaluationRepository evaluations,AttendanceRepository attendance,StudentChargeRepository charges,
            StudentPaymentRepository payments,IssuedAcademicDocumentRepository documents,
            AcademicRiskAlertRepository academicRiskAlerts){
        this.students=students;this.teachers=teachers;this.courses=courses;this.grades=grades;
        this.teacherRepo=teacherRepo;this.enrollments=enrollments;this.guardians=guardians;this.links=links;
        this.years=years;this.periods=periods;this.corrections=corrections;
        this.competencies=competencies;this.competencyResults=competencyResults;this.evaluations=evaluations;
        this.attendance=attendance;this.charges=charges;this.payments=payments;this.documents=documents;
        this.academicRiskAlerts=academicRiskAlerts;
    }

    @GetMapping @Transactional(readOnly = true)
    public Map<String,Object> dashboard(Authentication a,@RequestParam(required=false) Long academicYearId,
            @RequestParam(required=false) Long periodId,@RequestParam(required=false) String grade,
            @RequestParam(required=false) String section){
        var role=a.getAuthorities().stream().findFirst().map(x->x.getAuthority()).orElse("");
        var m=new LinkedHashMap<String,Object>();m.put("role",role.replace("ROLE_",""));
        var yearsList=years.findAll().stream().filter(y->academicYearId==null
                ?y.getStatus()==AcademicYear.Status.ACTIVE:Objects.equals(y.getId(),academicYearId)).toList();
        var selectedYear=yearsList.stream().findFirst().orElse(null);
        if(selectedYear!=null){
            m.put("academicYear",selectedYear.getYear());m.put("academicYearId",selectedYear.getId());
            var selectedPeriods=periods.findByAcademicYear_IdOrderByNumberAsc(selectedYear.getId()).stream()
                    .filter(p->periodId==null||Objects.equals(p.getId(),periodId)).toList();
            selectedPeriods.stream().filter(p->p.getStatus()==AcademicPeriod.Status.OPEN).findFirst()
                    .ifPresent(p->m.put("activePeriod",p));
            if(role.equals("ROLE_ADMINISTRADOR")||role.equals("ROLE_SECRETARIA")){
                var activeStudents=students.findAll().stream().filter(student->java.util.Objects.requireNonNull(student).isActivo())
                        .filter(s->grade==null||grade.isBlank()||Objects.equals(s.getGrado(),grade))
                        .filter(s->section==null||section.isBlank()||Objects.equals(s.getSeccion(),section)).toList();
                var activeCourses=courses.findByAcademicYear_IdAndActivoTrue(selectedYear.getId()).stream()
                        .filter(c->grade==null||grade.isBlank()||Objects.equals(c.getGrado(),grade))
                        .filter(c->section==null||section.isBlank()||Objects.equals(c.getSeccion(),section)).toList();
                var activeEnrollments=activeCourses.stream().flatMap(c->enrollments
                        .findByCourse_IdAndActivoTrue(c.getId()).stream()).toList();
                var selectedGrades=activeCourses.stream().flatMap(c->grades
                        .findByEvaluation_Course_IdOrderByEvaluation_FechaDesc(c.getId()).stream())
                        .filter(g->periodId==null||g.getEvaluation().getAcademicPeriod()!=null
                                &&Objects.equals(g.getEvaluation().getAcademicPeriod().getId(),periodId)).toList();
                var attendanceRows=activeCourses.stream().flatMap(c->attendance
                        .findByCourse_IdOrderByFechaDesc(c.getId()).stream()).toList();
                long incomplete=activeStudents.stream().filter(s->blank(s.getDni())||blank(s.getFechaNacimiento())
                        ||blank(s.getGrado())||blank(s.getSeccion())).count();
                long studentsWithoutEnrollment=activeStudents.stream().filter(s->activeEnrollments.stream()
                        .noneMatch(e->Objects.equals(e.getStudent().getId(),s.getId()))).count();
                long unassigned=activeCourses.stream().filter(c->c.getTeacher()==null).count();
                Set<Long> selectedStudentIds=activeStudents.stream().map(student->java.util.Objects.requireNonNull(student).getId()).collect(java.util.stream.Collectors.toSet());
                Set<Long> selectedCourseIds=activeCourses.stream().map(course->java.util.Objects.requireNonNull(course).getId()).collect(java.util.stream.Collectors.toSet());
                Set<String> selectedPeriodNames=selectedPeriods.stream().map(period->java.util.Objects.requireNonNull(period).getName()).collect(java.util.stream.Collectors.toSet());
                long studentsWithAcademicAlerts=selectedStudentIds.isEmpty()?0:
                        academicRiskAlerts.findByStudent_IdInOrderByFechaGeneracionDesc(selectedStudentIds).stream()
                                .filter(alert->"PENDIENTE".equals(alert.getEstado()))
                                .filter(alert->selectedCourseIds.contains(alert.getCourse().getId()))
                                .filter(alert->selectedPeriodNames.contains(alert.getPeriodo()))
                                .map(alert->alert.getStudent().getId()).distinct().count();
                long evaluationsWithoutGrades=activeCourses.stream().flatMap(c->evaluations
                        .findByCourse_IdAndAcademicPeriod_Id(c.getId(),periodId==null
                                ?selectedPeriods.stream().filter(p->p.getStatus()==AcademicPeriod.Status.OPEN)
                                    .map(period->java.util.Objects.requireNonNull(period).getId()).findFirst().orElse(-1L):periodId).stream())
                        .filter(e->grades.findByEvaluation_Id(e.getId()).isEmpty()).count();
                long pendingCompetencies=activeCourses.stream().flatMap(c->competencies
                        .findByCourse_IdAndActivoTrue(c.getId()).stream()).mapToLong(c->activeEnrollments.stream()
                        .filter(e->Objects.equals(e.getCourse().getId(),c.getCourse().getId()))
                        .filter(e->competencyResults.findByCompetency_IdAndStudent_IdAndAcademicPeriod_Id(
                                c.getId(),e.getStudent().getId(),periodId==null
                                        ?selectedPeriods.stream().filter(p->p.getStatus()==AcademicPeriod.Status.OPEN)
                                          .map(period->java.util.Objects.requireNonNull(period).getId()).findFirst().orElse(-1L):periodId).isEmpty()).count()).sum();
                long present=attendanceRows.stream().filter(x->x.getEstado()==Attendance.Estado.PRESENTE
                        ||x.getEstado()==Attendance.Estado.TARDANZA).count();
                var allCharges=charges.findAll().stream().filter(c->activeStudents.stream()
                        .anyMatch(s->Objects.equals(s.getId(),c.getStudent().getId()))).toList();
                var totalDue=allCharges.stream().map(c->c.getImporte().subtract(c.getPagado()))
                        .reduce(java.math.BigDecimal.ZERO,(left,right)->java.util.Objects.requireNonNull(left)
                                .add(java.util.Objects.requireNonNull(right)));
                m.put("students",activeStudents.size());m.put("enrollments",activeEnrollments.size());
                m.put("pendingEnrollments",studentsWithoutEnrollment);m.put("incompleteStudents",incomplete);
                m.put("teachers",teachers.countByActivoTrue());m.put("courses",activeCourses.size());
                m.put("pendingCurriculum",unassigned);m.put("unassignedCourses",unassigned);
                m.put("evaluationsWithoutGrades",evaluationsWithoutGrades);m.put("pendingCompetencies",pendingCompetencies);
                m.put("periodsNearClosing",selectedPeriods.stream().filter(p->p.getStatus()==AcademicPeriod.Status.OPEN
                        &&!p.getEndDate().isBefore(LocalDate.now(ZoneId.of("America/Lima")))
                        &&!p.getEndDate().isAfter(LocalDate.now(ZoneId.of("America/Lima")).plusDays(14))).count());
                m.put("pendingCorrections",corrections.findByStatus(AcademicCorrectionRequest.Status.PENDING,
                        org.springframework.data.domain.PageRequest.of(0,1)).getTotalElements());
                m.put("studentsWithAcademicAlerts",studentsWithAcademicAlerts);
                m.put("attendanceRate",attendanceRows.isEmpty()?null:Math.round((double)present/attendanceRows.size()*10000)/100.0);
                m.put("amountDue",totalDue);m.put("payments",payments.count());
                m.put("documentsIssued",documents.countByValidTrue());
                m.put("grades",selectedGrades.size());
            }
        }
        if(role.equals("ROLE_DOCENTE")){var t=teacherRepo.findByUser_Username(a.getName()).orElseThrow();var cs=courses.findByTeacher_IdAndActivoTrue(t.getId());m.put("courses",cs.size());m.put("students",cs.stream().flatMap(c->enrollments.findByCourse_IdAndActivoTrue(c.getId()).stream()).map(e->e.getStudent().getId()).distinct().count());m.put("teacher",TeacherController.dto(t));}
        else if(role.equals("ROLE_ESTUDIANTE")){var s=students.findByUser_Username(a.getName()).orElseThrow();m.put("student",StudentController.dto(s));m.put("courses",enrollments.findByStudent_IdAndActivoTrue(s.getId()).size());m.put("grades",grades.findByStudent_IdOrderByEvaluation_FechaDesc(s.getId()).size());}
        else if(role.equals("ROLE_APODERADO")){var g=guardians.findByUser_Username(a.getName()).orElseThrow();m.put("guardian",GuardianController.dto(g));m.put("children",links.findByGuardian_IdAndAutorizadoTrue(g.getId()).size());}
        return m;
    }

    private boolean blank(Object value){return value==null||value instanceof String text&&text.isBlank();}
}

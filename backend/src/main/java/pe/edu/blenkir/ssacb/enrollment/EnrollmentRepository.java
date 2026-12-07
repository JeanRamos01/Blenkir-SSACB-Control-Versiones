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
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import java.util.*;
public interface EnrollmentRepository extends JpaRepository<Enrollment,Long>{
    List<Enrollment> findByStudent_IdIn(List<Long> studentIds);
    interface AcademicReportBaseRow {
        Long getStudentId();
        String getDni();
        String getStudentCode();
        String getFirstName();
        String getLastName();
        boolean getStudentActive();
        Long getCourseId();
        String getCourseName();
        String getGrade();
        String getSection();
        String getTeacherName();
        boolean getEnrollmentActive();
    }

    interface RankingRow {
        Long getStudentId();
        String getDni();
        String getStudentCode();
        String getFirstName();
        String getLastName();
        String getGrade();
        String getSection();
        Long getCourseId();
        String getCourseName();
        Long getEvaluationId();
        Integer getEvaluationWeight();
        Double getScore();
        Long getEvaluationPeriodId();
        pe.edu.blenkir.ssacb.period.AcademicPeriod.Status getPeriodStatus();
    }

    @Query("""
        select s.id as studentId,s.dni as dni,s.codigo as studentCode,
               s.nombres as firstName,s.apellidos as lastName,c.grado as grade,c.seccion as section,
               c.id as courseId,c.nombre as courseName,e.id as evaluationId,e.peso as evaluationWeight,
               g.nota as score,e.academicPeriod.id as evaluationPeriodId,
               e.academicPeriod.status as periodStatus
        from Enrollment enrollment
        join enrollment.student s
        join enrollment.course c
        left join Evaluation e on e.course=c
            and (:periodId is null or e.academicPeriod.id=:periodId)
        left join Grade g on g.evaluation=e and g.student=s
        where enrollment.activo=true and s.activo=true and c.activo=true
          and c.academicYear.id=:yearId
          and (:grade is null or c.grado=:grade)
          and (:section is null or c.seccion=:section)
          and (:courseId is null or c.id=:courseId)
          and (:teacherId is null or c.teacher.id=:teacherId)
        order by c.grado,c.seccion,s.apellidos,s.nombres,c.nombre,e.fecha
        """)
    List<RankingRow> findRankingRows(@Param("yearId") Long yearId,@Param("periodId") Long periodId,
            @Param("grade") String grade,@Param("section") String section,
            @Param("courseId") Long courseId,@Param("teacherId") Long teacherId);

    @Query(value="""
        select s.id as studentId,s.dni as dni,s.codigo as studentCode,
               s.nombres as firstName,s.apellidos as lastName,s.activo as studentActive,
               c.id as courseId,c.nombre as courseName,c.grado as grade,c.seccion as section,
               case when t.id is null then null else concat(t.nombres,' ',t.apellidos) end as teacherName,
               enrollment.activo as enrollmentActive
        from Enrollment enrollment
        join enrollment.student s
        join enrollment.course c
        left join c.teacher t
        where c.academicYear.id=:yearId
          and (:grade is null or c.grado=:grade)
          and (:section is null or c.seccion=:section)
          and (:courseId is null or c.id=:courseId)
          and (:enrollmentActive is null or enrollment.activo=:enrollmentActive)
          and (:teacherId is null or c.teacher.id=:teacherId)
        order by c.grado,c.seccion,s.apellidos,s.nombres,c.nombre
        """,
        countQuery="""
        select count(enrollment.id)
        from Enrollment enrollment
        join enrollment.student s
        join enrollment.course c
        where c.academicYear.id=:yearId
          and (:grade is null or c.grado=:grade)
          and (:section is null or c.seccion=:section)
          and (:courseId is null or c.id=:courseId)
          and (:enrollmentActive is null or enrollment.activo=:enrollmentActive)
          and (:teacherId is null or c.teacher.id=:teacherId)
        """)
    Page<AcademicReportBaseRow> findAcademicReportRows(@Param("yearId") Long yearId,
            @Param("grade") String grade,@Param("section") String section,@Param("courseId") Long courseId,
            @Param("enrollmentActive") Boolean enrollmentActive,@Param("teacherId") Long teacherId,
            org.springframework.data.domain.Pageable pageable);

    List<Enrollment> findByCourse_IdAndActivoTrue(Long courseId);
    List<Enrollment> findByStudent_IdAndActivoTrue(Long studentId);
    List<Enrollment> findByStudent_IdOrderByIdDesc(Long studentId);
    Optional<Enrollment> findByStudent_IdAndCourse_Id(Long studentId,Long courseId);
    Page<Enrollment> findByActivo(boolean activo,Pageable pageable);
}

package pe.edu.blenkir.ssacb.attendance;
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
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.*;
public interface AttendanceRepository extends JpaRepository<Attendance,Long>{
    interface AcademicReportAttendanceRow {
        Long getStudentId();
        Long getCourseId();
        Long getTotal();
        Long getPresent();
        Long getAbsent();
        Long getTardy();
        Long getJustified();
    }

    List<Attendance> findByStudent_IdOrderByFechaDesc(Long studentId);
    List<Attendance> findByCourse_IdOrderByFechaDesc(Long courseId);
    List<Attendance> findByCourse_IdAndStudent_IdOrderByFechaDesc(Long courseId,Long studentId);
    Optional<Attendance> findByCourse_IdAndStudent_IdAndFecha(Long courseId,Long studentId,LocalDate fecha);

    @Query("""
        select attendance.student.id as studentId,attendance.course.id as courseId,
               count(attendance.id) as total,
               sum(case when attendance.estado=:presentStatus then 1 else 0 end) as present,
               sum(case when attendance.estado=:absentStatus then 1 else 0 end) as absent,
               sum(case when attendance.estado=:tardyStatus then 1 else 0 end) as tardy,
               sum(case when attendance.estado=:justifiedStatus then 1 else 0 end) as justified
        from Attendance attendance
        where attendance.student.id in :studentIds and attendance.course.id in :courseIds
          and attendance.fecha between :startDate and :endDate
        group by attendance.student.id,attendance.course.id
        """)
    List<AcademicReportAttendanceRow> findAcademicReportAttendance(
            @Param("studentIds") List<Long> studentIds,@Param("courseIds") List<Long> courseIds,
            @Param("startDate") LocalDate startDate,@Param("endDate") LocalDate endDate,
            @Param("presentStatus") Attendance.Estado presentStatus,
            @Param("absentStatus") Attendance.Estado absentStatus,
            @Param("tardyStatus") Attendance.Estado tardyStatus,
            @Param("justifiedStatus") Attendance.Estado justifiedStatus);
}

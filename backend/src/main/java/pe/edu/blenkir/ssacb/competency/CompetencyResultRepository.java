package pe.edu.blenkir.ssacb.competency;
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
import java.util.*;

public interface CompetencyResultRepository extends JpaRepository<CompetencyResult,Long> {
    interface AcademicReportCompetencyRow {
        Long getStudentId();
        Long getCourseId();
        String getCompetencyName();
        String getPeriodName();
        String getLevel();
        String getConclusion();
        String getStrengths();
        String getDifficulties();
        String getRecommendations();
    }

    Optional<CompetencyResult> findByCompetency_IdAndStudent_IdAndPeriodo(Long competencyId,Long studentId,String periodo);
    Optional<CompetencyResult> findByCompetency_IdAndStudent_IdAndAcademicPeriod_Id(Long competencyId,Long studentId,Long academicPeriodId);
    java.util.List<CompetencyResult> findByCompetency_Id(Long competencyId);
    java.util.List<CompetencyResult> findByAcademicPeriod_Id(Long academicPeriodId);
    java.util.List<CompetencyResult> findByStudent_IdIn(java.util.List<Long> studentIds);

    @org.springframework.data.jpa.repository.Query("""
        select result.student.id as studentId,course.id as courseId,
               competency.nombre as competencyName,result.periodo as periodName,result.nivel as level,
               result.conclusion as conclusion,result.fortalezas as strengths,
               result.dificultades as difficulties,result.recomendaciones as recommendations
        from CompetencyResult result
        join result.competency competency
        join competency.course course
        where result.student.id in :studentIds and course.id in :courseIds
          and course.academicYear.id=:yearId
          and (:periodId is null or result.academicPeriod.id=:periodId)
        order by result.student.id,course.id,competency.nombre
        """)
    java.util.List<AcademicReportCompetencyRow> findAcademicReportCompetencies(
            @org.springframework.data.repository.query.Param("yearId") Long yearId,
            @org.springframework.data.repository.query.Param("periodId") Long periodId,
            @org.springframework.data.repository.query.Param("studentIds") java.util.List<Long> studentIds,
            @org.springframework.data.repository.query.Param("courseIds") java.util.List<Long> courseIds);
}

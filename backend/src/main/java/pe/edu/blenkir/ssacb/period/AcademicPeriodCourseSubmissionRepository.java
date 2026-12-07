package pe.edu.blenkir.ssacb.period;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AcademicPeriodCourseSubmissionRepository
        extends JpaRepository<AcademicPeriodCourseSubmission,Long> {
    Optional<AcademicPeriodCourseSubmission> findByAcademicPeriod_IdAndCourse_IdAndCurrentTrue(
            Long periodId,Long courseId);
    List<AcademicPeriodCourseSubmission> findByAcademicPeriod_IdAndCurrentTrue(Long periodId);
}

package pe.edu.blenkir.ssacb.period;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.blenkir.ssacb.course.Course;
import java.time.LocalDateTime;

@Entity
@Table(name="academic_period_course_submissions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AcademicPeriodCourseSubmission {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="academic_period_id",nullable=false)
    private AcademicPeriod academicPeriod;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="course_id",nullable=false)
    private Course course;

    @Column(name="submitted_by",nullable=false,length=80)
    private String submittedBy;

    @Column(name="submitted_at",nullable=false)
    private LocalDateTime submittedAt;

    @Column(nullable=false)
    @Builder.Default
    private boolean current=true;
}

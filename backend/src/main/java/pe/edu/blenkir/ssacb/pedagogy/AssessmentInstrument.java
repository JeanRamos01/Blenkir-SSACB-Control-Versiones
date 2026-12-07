package pe.edu.blenkir.ssacb.pedagogy;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.blenkir.ssacb.competency.Competency;
import pe.edu.blenkir.ssacb.course.Course;
import pe.edu.blenkir.ssacb.evaluation.Evaluation;
import pe.edu.blenkir.ssacb.period.AcademicPeriod;
import java.time.LocalDateTime;

@Entity
@Table(name="assessment_instruments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AssessmentInstrument {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="course_id",nullable=false)
    private Course course;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="academic_period_id",nullable=false)
    private AcademicPeriod academicPeriod;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="competency_id")
    private Competency competency;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="evaluation_id")
    private Evaluation evaluation;

    @Enumerated(EnumType.STRING)
    @Column(name="instrument_type",nullable=false,length=30)
    private InstrumentType instrumentType;

    @Column(nullable=false,length=200)
    private String title;

    @Column(nullable=false,length=4000)
    private String criteria;

    @Column(length=4000)
    private String evidence;

    @Column(length=10000)
    private String rubric;

    @Column(name="created_by",nullable=false,length=80)
    private String createdBy;

    @Column(name="created_at",nullable=false)
    private LocalDateTime createdAt;

    @Column(name="updated_at",nullable=false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public enum InstrumentType { RUBRIC, CHECKLIST, OBSERVATION, RATING_SCALE }
}

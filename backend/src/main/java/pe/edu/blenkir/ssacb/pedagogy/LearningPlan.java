package pe.edu.blenkir.ssacb.pedagogy;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.course.Course;
import pe.edu.blenkir.ssacb.period.AcademicPeriod;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="learning_plans")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LearningPlan {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="course_id",nullable=false)
    private Course course;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="academic_period_id")
    private AcademicPeriod academicPeriod;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="parent_plan_id")
    private LearningPlan parentPlan;

    @Enumerated(EnumType.STRING)
    @Column(name="plan_type",nullable=false,length=20)
    private PlanType planType;

    @Column(nullable=false,length=200)
    private String title;

    @Column(name="learning_purpose",length=4000)
    private String learningPurpose;

    @Column(length=4000)
    private String criteria;

    @Column(length=4000)
    private String evidence;

    @Column(length=4000)
    private String instruments;

    @ManyToMany
    @JoinTable(name="learning_plan_competencies",
        joinColumns=@JoinColumn(name="plan_id"),inverseJoinColumns=@JoinColumn(name="competency_id"))
    @Builder.Default
    private Set<Competency> competencies=new HashSet<>();

    @ManyToMany
    @JoinTable(name="learning_plan_capacities",
        joinColumns=@JoinColumn(name="plan_id"),inverseJoinColumns=@JoinColumn(name="capacity_id"))
    @Builder.Default
    private Set<CompetencyCapacity> capacities=new HashSet<>();

    @Column(name="created_by",nullable=false,length=80)
    private String createdBy;

    @Column(name="created_at",nullable=false)
    private LocalDateTime createdAt;

    @Column(name="updated_at",nullable=false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public enum PlanType { ANNUAL, UNIT, SESSION }
}

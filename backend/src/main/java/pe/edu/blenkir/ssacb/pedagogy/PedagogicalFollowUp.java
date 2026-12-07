package pe.edu.blenkir.ssacb.pedagogy;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.blenkir.ssacb.competency.Competency;
import pe.edu.blenkir.ssacb.course.Course;
import pe.edu.blenkir.ssacb.period.AcademicPeriod;
import pe.edu.blenkir.ssacb.staff.Teacher;
import pe.edu.blenkir.ssacb.student.Student;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="pedagogical_follow_ups")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PedagogicalFollowUp {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="student_id",nullable=false)
    private Student student;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="course_id",nullable=false)
    private Course course;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="competency_id",nullable=false)
    private Competency competency;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="academic_period_id",nullable=false)
    private AcademicPeriod academicPeriod;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="teacher_id",nullable=false)
    private Teacher teacher;

    @Column(name="identified_at",nullable=false)
    private LocalDate identifiedAt;

    @Column(nullable=false,length=2000)
    private String reason;

    @Column(name="reinforcement_action",nullable=false,length=4000)
    private String reinforcementAction;

    @Column(name="follow_up_date")
    private LocalDate followUpDate;

    @Column(length=2000)
    private String outcome;

    @Column(length=2000)
    private String observations;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false,length=20)
    @Builder.Default
    private FollowUpStatus status=FollowUpStatus.OPEN;

    @Column(name="created_by",nullable=false,length=80)
    private String createdBy;

    @Column(name="created_at",nullable=false)
    private LocalDateTime createdAt;

    @Column(name="updated_at",nullable=false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public enum FollowUpStatus { OPEN, IN_PROGRESS, CLOSED }
}

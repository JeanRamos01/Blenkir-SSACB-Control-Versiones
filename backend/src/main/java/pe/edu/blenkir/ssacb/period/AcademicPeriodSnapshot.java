package pe.edu.blenkir.ssacb.period;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.blenkir.ssacb.course.Course;
import pe.edu.blenkir.ssacb.student.Student;
import java.time.LocalDateTime;

@Entity
@Table(name="academic_period_snapshots",
       uniqueConstraints=@UniqueConstraint(name="uk_period_snapshot_record",
               columnNames={"academic_period_id","record_type","source_id","closure_revision"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AcademicPeriodSnapshot {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="academic_period_id",nullable=false)
    private AcademicPeriod academicPeriod;

    @Column(name="record_type",nullable=false,length=20)
    private String recordType;

    @Column(name="source_id",nullable=false)
    private Long sourceId;

    @Column(name="closure_revision",nullable=false)
    private Long closureRevision;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="student_id",nullable=false)
    private Student student;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="course_id",nullable=false)
    private Course course;

    @Column(nullable=false,columnDefinition="text")
    private String value;

    @Column(name="captured_at",nullable=false)
    private LocalDateTime capturedAt;

    @Column(name="captured_by",nullable=false,length=80)
    private String capturedBy;
}

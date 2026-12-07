package pe.edu.blenkir.ssacb.institutional;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.blenkir.ssacb.student.Student;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="student_procedures")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StudentProcedure {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="student_id",nullable=false)
    private Student student;
    @Enumerated(EnumType.STRING) @Column(name="procedure_type",nullable=false,length=20)
    private Type type;
    @Column(name="requested_at",nullable=false) private LocalDate requestedAt;
    @Column(name="completed_at") private LocalDate completedAt;
    @Column(nullable=false,length=2000) private String reason;
    @Column(name="destination_institution",length=200) private String destinationInstitution;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) @Builder.Default
    private Status status=Status.REQUESTED;
    @Column(name="responsible_user",nullable=false,length=80) private String responsibleUser;
    @Column(name="document_reference",length=500) private String documentReference;
    @Column(name="created_by",nullable=false,length=80) private String createdBy;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
    public enum Type { TRANSFER, WITHDRAWAL }
    public enum Status { REQUESTED, IN_REVIEW, APPROVED, COMPLETED, REJECTED }
}

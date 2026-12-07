package pe.edu.blenkir.ssacb.institutional;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.blenkir.ssacb.student.Student;
import java.time.LocalDateTime;

@Entity
@Table(name="issued_academic_documents")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IssuedAcademicDocument {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="student_id",nullable=false)
    private Student student;
    @Enumerated(EnumType.STRING) @Column(name="document_type",nullable=false,length=30)
    private Type type;
    @Column(name="verification_code",nullable=false,unique=true,length=64)
    private String verificationCode;
    @Column(name="issued_at",nullable=false) private LocalDateTime issuedAt;
    @Column(name="issued_by",nullable=false,length=80) private String issuedBy;
    @Column(nullable=false,columnDefinition="text") private String payload;
    @Column(nullable=false) @Builder.Default private boolean valid=true;
    public enum Type { ENROLLMENT, STUDIES, ENROLLMENT_FORM, GRADES, ACADEMIC_HISTORY, ATTENDANCE, ACCOUNT }
}

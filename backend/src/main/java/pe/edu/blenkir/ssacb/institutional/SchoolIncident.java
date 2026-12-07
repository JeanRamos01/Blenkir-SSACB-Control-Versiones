package pe.edu.blenkir.ssacb.institutional;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.blenkir.ssacb.student.Student;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="school_incidents")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SchoolIncident {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="occurred_at",nullable=false) private LocalDateTime occurredAt;
    @Column(nullable=false,length=200) private String place;
    @Column(name="objective_description",nullable=false,length=4000) private String description;
    @Column(name="responsible_user",nullable=false,length=80) private String responsibleUser;
    @Column(name="actions_taken",length=4000) private String actionsTaken;
    @Column(length=4000) private String followUp;
    @Enumerated(EnumType.STRING) @Column(name="case_status",nullable=false,length=20)
    @Builder.Default private Status status=Status.OPEN;
    @Column(nullable=false) @Builder.Default private boolean confidential=true;
    @Column(name="created_by",nullable=false,length=80) private String createdBy;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
    @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt;
    @Version private Long version;
    @ManyToMany(fetch=FetchType.LAZY)
    @JoinTable(name="school_incident_students",joinColumns=@JoinColumn(name="incident_id"),
            inverseJoinColumns=@JoinColumn(name="student_id"))
    @Builder.Default private Set<Student> students=new HashSet<>();
    public enum Status { OPEN, IN_PROGRESS, REFERRED, CLOSED }
}

package pe.edu.blenkir.ssacb.communication;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name="notification_read_receipts",
       uniqueConstraints=@UniqueConstraint(name="uk_notification_reader",
               columnNames={"notification_id","username"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class NotificationReadReceipt {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="notification_id",nullable=false)
    private SchoolNotification notification;

    @Column(nullable=false,length=80)
    private String username;

    @Column(name="read_at",nullable=false)
    private LocalDateTime readAt;
}

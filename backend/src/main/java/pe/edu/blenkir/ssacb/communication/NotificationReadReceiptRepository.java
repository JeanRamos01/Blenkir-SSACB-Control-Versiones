package pe.edu.blenkir.ssacb.communication;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface NotificationReadReceiptRepository extends JpaRepository<NotificationReadReceipt,Long> {
    Optional<NotificationReadReceipt> findByNotification_IdAndUsername(Long notificationId,String username);
}

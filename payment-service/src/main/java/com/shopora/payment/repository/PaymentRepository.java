package com.shopora.payment.repository;

import com.shopora.payment.model.Payment;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, String> {
  Optional<Payment> findByOrderId(String orderId);

  Optional<Payment> findByOrderIdAndUserId(String orderId, String userId);

  Optional<Payment> findByIdAndUserId(String id, String userId);

  List<Payment> findByStatusAndCreatedAtBefore(String status, LocalDateTime cutoff);

  List<Payment> findByStatusInAndNotifiedAtIsNull(List<String> statuses);
}

package com.shopora.user.repository;

import com.shopora.user.entity.PasswordResetToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, String> {

  Optional<PasswordResetToken> findByToken(String token);

  @Modifying
  @Transactional
  @Query("update PasswordResetToken t set t.status = com.shopora.user.entity.PasswordResetToken.UsedStatus.USED where t.id = :id")
  void markUsed(@Param("id") String id);

  @Modifying
  @Transactional
  @Query("delete from PasswordResetToken t where t.expiryDate < :expiryDate")
  void deleteExpiredBefore(@Param("expiryDate") java.time.Instant expiryDate);
}

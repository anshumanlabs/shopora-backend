package com.shopora.user.repository;

import com.shopora.user.entity.RefreshToken;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

  Optional<RefreshToken> findByToken(String token);

  List<RefreshToken> findByUserIdAndStatus(String userId, RefreshToken.RevokedStatus status);

  @Modifying
  @Transactional
  @Query("update RefreshToken r set r.status = com.shopora.user.entity.RefreshToken.RevokedStatus.REVOKED where r.userId = :userId")
  void revokeAllByUserId(@Param("userId") String userId);

  @Modifying
  @Transactional
  @Query("delete from RefreshToken r where r.expiryDate < :expiryDate")
  void deleteExpiredBefore(@Param("expiryDate") java.time.Instant expiryDate);
}

package com.shopora.user.repository;

import com.shopora.user.entity.TokenBlacklist;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface TokenBlacklistRepository extends JpaRepository<TokenBlacklist, String> {

  Optional<TokenBlacklist> findByJti(String jti);

  @Modifying
  @Transactional
  @Query("delete from TokenBlacklist t where t.expiryDate < :expiryDate")
  void deleteExpiredBefore(@Param("expiryDate") Instant expiryDate);
}

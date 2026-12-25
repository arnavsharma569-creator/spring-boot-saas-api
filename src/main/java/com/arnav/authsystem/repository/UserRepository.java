package com.arnav.authsystem.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import com.arnav.authsystem.entities.UserInfo;

@Repository
public interface UserRepository extends JpaRepository<UserInfo, String> {
    Optional<UserInfo> findByUsername(String username);
    Optional<UserInfo> findByEmail(String email);

    // Serialize booking/cancellation operations for the same provider.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserInfo u where u.userId = :userId")
    Optional<UserInfo> findByUserIdForUpdate(@Param("userId") String userId);
}

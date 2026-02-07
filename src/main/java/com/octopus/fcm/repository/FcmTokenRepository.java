package com.octopus.fcm.repository;

import com.octopus.fcm.entity.FcmToken;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface FcmTokenRepository extends JpaRepository<FcmToken, Integer> {

    Optional<FcmToken> findByFcmToken(String fcmToken);

    List<FcmToken> findByUsername(String username);

    List<FcmToken> findByUsernameAndActiveTrue(String username);

    @Query("SELECT ft FROM FcmToken ft WHERE ft.active = true")
    List<FcmToken> findAllActiveTokens();

    @Query("SELECT ft FROM FcmToken ft WHERE ft.active = true")
    Page<FcmToken> findAllActiveTokensPaged(Pageable pageable);

    @Query("SELECT ft FROM FcmToken ft WHERE ft.username = :username AND ft.active = true")
    List<FcmToken> findActiveTokensByUsername(@Param("username") String username);

    @Query("SELECT ft FROM FcmToken ft WHERE ft.active = true AND ft.topics LIKE %:topic%")
    List<FcmToken> findActiveTokensByTopic(@Param("topic") String topic);

    @Modifying
    @Transactional
    @Query("UPDATE FcmToken ft SET ft.active = false, ft.updateDate = CURRENT_TIMESTAMP WHERE ft.id = :id")
    int deactivateTokenById(@Param("id") Integer id);

    @Modifying
    @Transactional
    @Query("UPDATE FcmToken ft SET ft.active = true, ft.updateDate = CURRENT_TIMESTAMP WHERE ft.id = :id")
    int activateTokenById(@Param("id") Integer id);

    @Modifying
    @Transactional
    @Query("UPDATE FcmToken ft SET ft.lastUsedDate = :lastUsedDate WHERE ft.id = :id")
    int updateLastUsedDate(@Param("id") Integer id, @Param("lastUsedDate") Instant lastUsedDate);

    @Modifying
    @Transactional
    @Query("UPDATE FcmToken ft SET ft.topics = :topics, ft.updateDate = CURRENT_TIMESTAMP WHERE ft.id = :id")
    int updateTopicsById(@Param("id") Integer id, @Param("topics") String topics);

    @Query("SELECT COUNT(ft) FROM FcmToken ft WHERE ft.active = true")
    long countActiveTokens();

    @Query("SELECT COUNT(ft) FROM FcmToken ft WHERE ft.username = :username AND ft.active = true")
    long countActiveTokensByUsername(@Param("username") String username);

    @Modifying
    @Transactional
    @Query("UPDATE FcmToken ft SET ft.active = false, ft.updateDate = CURRENT_TIMESTAMP WHERE ft.username = :username")
    int deactivateAllTokensByUsername(@Param("username") String username);

    List<FcmToken> findByUsernameAndDeviceInfo(String username, String deviceInfo);
}

package com.opus.opus.modules.invitation.domain.dao;

import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;

import com.opus.opus.modules.invitation.domain.InvitationStatus;
import com.opus.opus.modules.invitation.domain.InvitationToken;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvitationTokenRepository extends JpaRepository<InvitationToken, Long> {

    // keyword는 서비스에서 LIKE 와일드카드를 \로 이스케이프해 전달한다.
    String LATEST_TOKEN_FILTER = """
            where t.id = (select max(t2.id) from InvitationToken t2 where t2.invitation = i)
              and (:contestId is null or i.contestId = :contestId)
              and (:status is null or i.status = :status)
              and (:aliveAt is null or t.expiresAt > :aliveAt)
              and (:expiredAt is null or t.expiresAt <= :expiredAt)
              and (:keyword is null
                    or lower(i.name) like lower(concat('%', :keyword, '%')) escape '\\'
                    or lower(i.email) like lower(concat('%', :keyword, '%')) escape '\\')
            """;

    @Query(value = "select t from InvitationToken t join fetch t.invitation i "
            + "join Contest c on c.id = i.contestId " + LATEST_TOKEN_FILTER + " order by t.id desc",
            countQuery = "select count(t) from InvitationToken t join t.invitation i "
                    + "join Contest c on c.id = i.contestId " + LATEST_TOKEN_FILTER)
    Page<InvitationToken> findLatestTokens(@Param("contestId") final Long contestId,
                                           @Param("status") final InvitationStatus status,
                                           @Param("aliveAt") final LocalDateTime aliveAt,
                                           @Param("expiredAt") final LocalDateTime expiredAt,
                                           @Param("keyword") final String keyword,
                                           final Pageable pageable);

    @Query("""
            select count(t) from InvitationToken t join t.invitation i join Contest c on c.id = i.contestId
            where t.id = (select max(t2.id) from InvitationToken t2 where t2.invitation = i)
              and (:contestId is null or i.contestId = :contestId)
              and i.status = com.opus.opus.modules.invitation.domain.InvitationStatus.PENDING
              and t.expiresAt <= :now
            """)
    long countExpiredPending(@Param("contestId") final Long contestId, @Param("now") final LocalDateTime now);

    List<InvitationToken> findAllByInvitationIdOrderByIdAsc(final Long invitationId);

    Optional<InvitationToken> findByTokenHash(final String tokenHash);

    Optional<InvitationToken> findTopByInvitationIdOrderByIdDesc(final Long invitationId);

    @Lock(PESSIMISTIC_WRITE)
    @Query("select t from InvitationToken t where t.invitation.id = :invitationId order by t.id desc limit 1")
    Optional<InvitationToken> findLatestByInvitationIdForUpdate(@Param("invitationId") final Long invitationId);
}

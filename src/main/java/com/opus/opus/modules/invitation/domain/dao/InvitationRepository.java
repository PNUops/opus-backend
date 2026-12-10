package com.opus.opus.modules.invitation.domain.dao;

import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;

import com.opus.opus.modules.invitation.domain.Invitation;
import com.opus.opus.modules.invitation.domain.InvitationStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    boolean existsByContestIdAndEmailAndStatusNot(final Long contestId, final String email,
                                                  final InvitationStatus status);

    @Lock(PESSIMISTIC_WRITE)
    @Query("select i from Invitation i where i.id = :invitationId")
    Optional<Invitation> findByIdForUpdate(@Param("invitationId") final Long invitationId);

    @Query("""
            select new com.opus.opus.modules.invitation.domain.dao.InvitationStatusCountResult(i.status, count(i))
            from Invitation i join Contest c on c.id = i.contestId
            where (:contestId is null or i.contestId = :contestId)
            group by i.status
            """)
    List<InvitationStatusCountResult> countByStatus(@Param("contestId") final Long contestId);

    @Lock(PESSIMISTIC_WRITE)
    @Query("select i from Invitation i where i.contestId = :contestId and i.status = :status")
    List<Invitation> findAllByContestIdAndStatusForUpdate(@Param("contestId") final Long contestId,
                                                          @Param("status") final InvitationStatus status);
}

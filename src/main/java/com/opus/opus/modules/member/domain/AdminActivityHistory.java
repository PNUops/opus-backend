package com.opus.opus.modules.member.domain;

import static com.opus.opus.modules.member.domain.AdminActivityTargetType.MEMBER;

import com.opus.opus.global.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(indexes = @Index(name = "idx_admin_activity_history_created_at_id", columnList = "createdAt, id"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminActivityHistory extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdminActivityType type;

    @Column(nullable = false)
    private Long actorId;

    @Column(nullable = false)
    private String actorName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdminActivityTargetType targetType;

    @Column(nullable = false)
    private Long targetId;

    @Column(nullable = false)
    private String targetName;

    // null이면 서비스 전역 작업이다.
    private Long contestId;

    @Column(nullable = false)
    private String summary;

    @Builder
    private AdminActivityHistory(final AdminActivityType type, final Member actor, final Member target,
                                 final String summary) {
        this.type = type;
        this.actorId = actor.getId();
        this.actorName = actor.getName();
        this.targetType = MEMBER;
        this.targetId = target.getId();
        this.targetName = target.getName();
        this.summary = summary;
    }

}

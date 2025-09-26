package com.yeager.yummymap.entity;

import com.yeager.yummymap.model.enums.ActionStatus;
import com.yeager.yummymap.model.enums.ActionType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "user_action_tokens",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_uat_jti", columnNames = "jti"),
        },
        indexes = {
                @Index(name = "idx_uat_user_id_status", columnList = "user_id, status"),
                @Index(name = "idx_uat_status_expires_at", columnList = "status, expires_at")
        })
@Getter
@Setter
@ToString(exclude = {"user", "tokenHash"})
@EqualsAndHashCode(of = {"actionId"})
public class UserActionToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "action_id", nullable = false)
    private Long actionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32)
    private ActionType type;

    @Column(name = "jti", nullable = false, length = 36)
    private String jti;

    @Column(name = "token_hash", nullable = false, length = 100)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private ActionStatus status;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "user_agent")
    private String userAgent;
}

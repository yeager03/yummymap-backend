package com.yeager.yummymap.entity;

import com.yeager.yummymap.model.enums.TokenStatus;
import com.yeager.yummymap.model.enums.TokenType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "sessions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_sessions_jti", columnNames = "jti"),
        },
        indexes = {
                @Index(name = "idx_sessions_user_id_status", columnList = "user_id, status"),
                @Index(name = "idx_sessions_status_expires_at", columnList = "status, expires_at")
        })
@Getter
@Setter
@ToString(exclude = {"user", "tokenHash"})
@EqualsAndHashCode(of = {"sessionId"})
public class Session {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    private TokenType type;

    @Column(name = "jti", nullable = false, length = 36)
    private String jti;

    @Column(name = "token_hash", nullable = false, length = 100)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private TokenStatus status;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "replaced_by")
    private Long replacedBy;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;
}

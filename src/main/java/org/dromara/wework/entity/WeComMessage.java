package org.dromara.wework.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "wecom_messages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WeComMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "msgid", nullable = false, unique = true, length = 128)
    private String msgId;

    @Column(name = "msgtype", nullable = false, length = 32)
    private String msgType;

    @Column(name = "action", nullable = false, length = 16)
    private String action = "send";

    @Column(name = "from_user", nullable = false, length = 256)
    private String fromUser;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "to_list", columnDefinition = "jsonb")
    private List<String> toList;

    @Column(name = "roomid", length = 128)
    private String roomId;

    @Column(name = "msgtime", nullable = false)
    private Long msgTime;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> content;

    @Column(name = "encrypt_random_key")
    private String encryptRandomKey;

    @Column(name = "encrypt_chat_msg")
    private String encryptChatMsg;

    @Column(name = "publickey_ver")
    private Integer publicKeyVer;

    @Column(name = "seq", nullable = false)
    private Long seq;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
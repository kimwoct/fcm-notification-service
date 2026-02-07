package com.octopus.fcm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "fcm_token", schema = "fcm")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FcmToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "username", nullable = false, length = 255)
    private String username;

    @Column(name = "fcm_token", nullable = false, length = 500)
    private String fcmToken;

    @Column(name = "topics", columnDefinition = "TEXT")
    private String topics;

    @Column(name = "device_info", length = 255)
    private String deviceInfo;

    @Column(name = "is_active")
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "create_date", updatable = false)
    private Instant createDate;

    @UpdateTimestamp
    @Column(name = "update_date")
    private Instant updateDate;

    @Column(name = "last_used_date")
    private Instant lastUsedDate;

    // Helper methods
    public boolean isActive() {
        return active;
    }

    public void markAsUsed() {
        this.lastUsedDate = Instant.now();
    }

    public void deactivate() {
        this.active = false;
        this.updateDate = Instant.now();
    }

    public void activate() {
        this.active = true;
        this.updateDate = Instant.now();
    }
}

package br.com.jpcchaves.transactionaloutboxpattern_emailservice.model;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.model.enums.WelcomeEmailOutboxStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@Entity
@Table(name = "tb_welcome_email_outbox", indexes = @Index(name = "idx_welcome_email_outbox_event_id", columnList = "eventId", unique = true))
public class WelcomeEmailOutboxModel {

    @Id
    @Column(nullable = false, unique = true)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private WelcomeEmailOutboxStatus status;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public WelcomeEmailOutboxModel(String eventId, WelcomeEmailOutboxStatus status) {
        this.eventId = eventId;
        this.status = status;
    }
}

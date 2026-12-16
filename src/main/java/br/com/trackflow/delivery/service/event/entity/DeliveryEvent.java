
package br.com.trackflow.delivery.service.event.entity;

import java.time.Instant;
import java.util.UUID;

import br.com.trackflow.delivery.service.delivery.entity.Delivery;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.event.enums.DeliveryEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "delivery_events")
public class DeliveryEvent {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_id", nullable = false)
    private Delivery delivery;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 30)
    private DeliveryEventType eventType;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private DeliveryStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 30)
    private DeliveryStatus newStatus;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected DeliveryEvent() {
    }

    public DeliveryEvent(
            Delivery delivery,
            Long actorUserId,
            DeliveryEventType eventType,
            String description,
            DeliveryStatus previousStatus,
            DeliveryStatus newStatus) {

        this.delivery = delivery;
        this.actorUserId = actorUserId;
        this.eventType = eventType;
        this.description = description;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
    }

    @PrePersist
    protected void onCreate() {

        if (this.id == null) {
            this.id = UUID.randomUUID();
        }

        if (this.occurredAt == null) {
            this.occurredAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Delivery getDelivery() {
        return delivery;
    }

    public Long getActorUserId() {
        return actorUserId;
    }

    public DeliveryEventType getEventType() {
        return eventType;
    }

    public String getDescription() {
        return description;
    }

    public DeliveryStatus getPreviousStatus() {
        return previousStatus;
    }

    public DeliveryStatus getNewStatus() {
        return newStatus;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}

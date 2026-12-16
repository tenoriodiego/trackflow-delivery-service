
package br.com.trackflow.delivery.service.delivery.entity;

import java.time.Instant;
import java.util.UUID;

import br.com.trackflow.delivery.service.courier.entity.Courier;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.shared.exception.InactiveCourierException;
import br.com.trackflow.delivery.service.shared.exception.InvalidDeliveryStatusTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "deliveries")
public class Delivery {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "courier_id")
    private Courier courier;

    @Column(name = "tracking_code", nullable = false, unique = true, length = 16)
    private String trackingCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DeliveryStatus status = DeliveryStatus.PENDING;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Delivery() {
    }

    public Delivery(
            Long createdBy,
            UUID orderId,
            String trackingCode) {

        this.createdBy = createdBy;
        this.orderId = orderId;
        this.trackingCode = trackingCode;
        this.status = DeliveryStatus.PENDING;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (this.id == null) {
            this.id = UUID.randomUUID();
        }

        if (this.createdAt == null) {
            this.createdAt = now;
        }

        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void assignCourier(Courier courier) {

        if (courier == null) {
            throw new IllegalArgumentException(
                    "Courier cannot be null.");
        }

        if (!courier.isActive()) {
            throw new InactiveCourierException();
        }

        if (!this.createdBy.equals(courier.getCreatedBy())) {
            throw new IllegalArgumentException(
                    "Courier does not belong to the delivery owner.");
        }

        this.courier = courier;
    }

    public void changeStatus(DeliveryStatus newStatus) {

        if (!this.status.canTransitionTo(newStatus)) {
            throw new InvalidDeliveryStatusTransitionException(
                    this.status.name(),
                    String.valueOf(newStatus));
        }

        this.status = newStatus;

        if (newStatus == DeliveryStatus.DELIVERED) {
            this.deliveredAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public Courier getCourier() {
        return courier;
    }

    public String getTrackingCode() {
        return trackingCode;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

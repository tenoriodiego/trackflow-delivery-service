
package br.com.trackflow.delivery.service.courier.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.trackflow.delivery.service.courier.entity.Courier;

public interface CourierRepository extends JpaRepository<Courier, UUID> {

    Page<Courier> findAllByCreatedBy(
            Long createdBy,
            Pageable pageable);

    Page<Courier> findAllByCreatedByAndActive(
            Long createdBy,
            boolean active,
            Pageable pageable);

    Optional<Courier> findByIdAndCreatedBy(
            UUID id,
            Long createdBy);

    Optional<Courier> findByCreatedByAndDocument(
            Long createdBy,
            String document);

    boolean existsByCreatedByAndDocument(
            Long createdBy,
            String document);

    boolean existsByIdAndCreatedBy(
            UUID id,
            Long createdBy);

}

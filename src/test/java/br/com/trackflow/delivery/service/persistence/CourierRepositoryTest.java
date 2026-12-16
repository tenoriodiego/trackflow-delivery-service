
package br.com.trackflow.delivery.service.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import br.com.trackflow.delivery.service.courier.entity.Courier;
import br.com.trackflow.delivery.service.courier.repository.CourierRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CourierRepositoryTest {

    @Autowired
    private CourierRepository courierRepository;

    @Test
    void shouldSaveAndFindCourierByOwner() {

        Long ownerId = 100L;

        Courier courier = new Courier(
                ownerId,
                "João da Silva",
                "12345678901",
                "11999999999",
                "joao@email.com");

        Courier savedCourier = courierRepository.saveAndFlush(courier);

        assertThat(savedCourier.getId()).isNotNull();
        assertThat(savedCourier.getCreatedBy()).isEqualTo(ownerId);
        assertThat(savedCourier.isActive()).isTrue();

        assertThat(
                courierRepository.findByIdAndCreatedBy(
                        savedCourier.getId(),
                        ownerId))
                .isPresent();
    }

    @Test
    void shouldNotFindCourierFromAnotherOwner() {

        Courier courier = new Courier(
                100L,
                "Maria Oliveira",
                "98765432100",
                "11988888888",
                null);

        Courier savedCourier = courierRepository.saveAndFlush(courier);

        assertThat(
                courierRepository.findByIdAndCreatedBy(
                        savedCourier.getId(),
                        200L))
                .isEmpty();
    }

    @Test
    void shouldFindCourierByOwnerAndDocument() {

        Long ownerId = 100L;
        String document = "12345678901";

        Courier courier = new Courier(
                ownerId,
                "Carlos Souza",
                document,
                "11977777777",
                null);

        courierRepository.saveAndFlush(courier);

        assertThat(
                courierRepository.existsByCreatedByAndDocument(
                        ownerId,
                        document))
                .isTrue();

        assertThat(
                courierRepository.existsByCreatedByAndDocument(
                        200L,
                        document))
                .isFalse();
    }

    @Test
    void shouldAllowSameDocumentForDifferentOwners() {

        String document = "12345678901";

        Courier firstCourier = new Courier(
                100L,
                "João Silva",
                document,
                "11999999999",
                null);

        Courier secondCourier = new Courier(
                200L,
                "Maria Silva",
                document,
                "11988888888",
                null);

        courierRepository.save(firstCourier);
        courierRepository.saveAndFlush(secondCourier);

        assertThat(
                courierRepository.findByCreatedByAndDocument(
                        100L,
                        document))
                .isPresent();

        assertThat(
                courierRepository.findByCreatedByAndDocument(
                        200L,
                        document))
                .isPresent();
    }

    @Test
    void shouldListOnlyActiveCouriersFromOwner() {

        Long ownerId = 100L;

        Courier activeCourier = new Courier(
                ownerId,
                "João Silva",
                "12345678901",
                "11999999999",
                null);

        Courier inactiveCourier = new Courier(
                ownerId,
                "Maria Silva",
                "98765432100",
                "11988888888",
                null);

        inactiveCourier.deactivate();

        courierRepository.save(activeCourier);
        courierRepository.saveAndFlush(inactiveCourier);

        assertThat(
                courierRepository.findAllByCreatedByAndActive(
                        ownerId,
                        true,
                        org.springframework.data.domain.Pageable.unpaged()).getContent())
                .hasSize(1);
    }

    @Test
    void shouldNotAllowDuplicateDocumentForSameOwner() {

        Long ownerId = 100L;
        String document = "12345678901";

        Courier firstCourier = new Courier(
                ownerId,
                "João Silva",
                document,
                "11999999999",
                null);

        Courier secondCourier = new Courier(
                ownerId,
                "Maria Silva",
                document,
                "11988888888",
                null);

        courierRepository.saveAndFlush(firstCourier);

        assertThatThrownBy(
                () -> courierRepository.saveAndFlush(secondCourier))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

}

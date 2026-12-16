
package br.com.trackflow.delivery.service.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.trackflow.delivery.service.delivery.repository.DeliveryRepository;
import br.com.trackflow.delivery.service.shared.exception.TrackingCodeGenerationException;

@ExtendWith(MockitoExtension.class)
class TrackingCodeGeneratorTest {

    @Mock
    private DeliveryRepository deliveryRepository;

    @InjectMocks
    private TrackingCodeGenerator trackingCodeGenerator;

    @Test
    void shouldGenerateValidTrackingCode() {

        when(deliveryRepository.existsByTrackingCode(anyString()))
                .thenReturn(false);

        String trackingCode = trackingCodeGenerator.generate();

        assertThat(trackingCode)
                .matches("^TFD-[A-Z0-9]{12}$");

        verify(deliveryRepository, times(1))
                .existsByTrackingCode(trackingCode);
    }

    @Test
    void shouldGenerateAnotherCodeWhenFirstCodeAlreadyExists() {

        when(deliveryRepository.existsByTrackingCode(anyString()))
                .thenReturn(true, false);

        String trackingCode = trackingCodeGenerator.generate();

        assertThat(trackingCode)
                .matches("^TFD-[A-Z0-9]{12}$");

        verify(deliveryRepository, times(2))
                .existsByTrackingCode(anyString());
    }

    @Test
    void shouldThrowExceptionAfterMaximumAttempts() {

        when(deliveryRepository.existsByTrackingCode(anyString()))
                .thenReturn(true);

        assertThatThrownBy(
                () -> trackingCodeGenerator.generate()).isInstanceOf(TrackingCodeGenerationException.class);

        verify(deliveryRepository, times(10))
                .existsByTrackingCode(anyString());
    }
}

package com.example.ApiRest_Spa.service;

import com.example.ApiRest_Spa.ENUM.EstadoCita;
import com.example.ApiRest_Spa.dto.PagoResponse;
import com.example.ApiRest_Spa.exception.BusinessRulesException;
import com.example.ApiRest_Spa.exception.ConflictException;
import com.example.ApiRest_Spa.exception.ResourceNotFoundException;
import com.example.ApiRest_Spa.model.Cita;
import com.example.ApiRest_Spa.model.Pago;
import com.example.ApiRest_Spa.repository.CitaRepository;
import com.example.ApiRest_Spa.repository.PagoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PayPalService {

    private final CitaRepository citaRepository;
    private final PagoRepository pagoRepository;
    private final PagoService pagoService;
    private final RestClient restClient;

    @Value("${paypal.base-url:https://api-m.sandbox.paypal.com}")
    private String baseUrl;

    @Value("${paypal.client-id:}")
    private String clientId;

    @Value("${paypal.client-secret:}")
    private String clientSecret;

    @Value("${paypal.metodo-pago-id:4}")
    private Long metodoPagoId;

    public PayPalService(CitaRepository citaRepository,
                         PagoRepository pagoRepository,
                         PagoService pagoService) {
        this.citaRepository = citaRepository;
        this.pagoRepository = pagoRepository;
        this.pagoService = pagoService;
        this.restClient = RestClient.create();
    }

    public String crearOrden(Long idCita, Long idCliente) {
        Cita cita = validarCitaParaPago(idCita, idCliente);
        String accessToken = obtenerAccessToken();
        String montoFormateado = String.format(Locale.US, "%.2f", cita.getPrecio_total());

        Map<String, Object> payload = Map.of(
                "intent", "CAPTURE",
                "purchase_units", List.of(
                        Map.of(
                                "reference_id", String.valueOf(idCita),
                                "amount", Map.of(
                                        "currency_code", "MXN",
                                        "value", montoFormateado
                                )
                        )
                )
        );

        Map<?, ?> response = restClient.post()
                .uri(baseUrl + "/v2/checkout/orders")
                .headers(h -> {
                    h.setBearerAuth(accessToken);
                    h.setContentType(MediaType.APPLICATION_JSON);
                })
                .body(payload)
                .retrieve()
                .body(Map.class);

        Object orderId = response != null ? response.get("id") : null;
        if (orderId == null) {
            throw new BusinessRulesException("PayPal no devolvió un identificador de orden válido");
        }
        return orderId.toString();
    }

    @Transactional
    public PagoResponse capturarOrden(String orderId, Long idCita, Long idCliente) {
        validarCitaParaPago(idCita, idCliente);
        String accessToken = obtenerAccessToken();

        Map<?, ?> captureResponse = restClient.post()
                .uri(baseUrl + "/v2/checkout/orders/" + orderId + "/capture")
                .headers(h -> {
                    h.setBearerAuth(accessToken);
                    h.setContentType(MediaType.APPLICATION_JSON);
                })
                .retrieve()
                .body(Map.class);

        Object status = captureResponse != null ? captureResponse.get("status") : null;
        if (!"COMPLETED".equals(status)) {
            throw new BusinessRulesException("El pago en PayPal no se completó (estado: " + status + ")");
        }

        Pago pagoGuardado = pagoService.realizarPago(idCita, metodoPagoId, idCliente);
        return pagoService.toResponse(pagoGuardado);
    }

    private Cita validarCitaParaPago(Long idCita, Long idCliente) {
        Cita cita = citaRepository.findCitaByIdAndClienteId(idCita, idCliente)
                .orElseThrow(() -> new ResourceNotFoundException("Cita no encontrada"));

        if (cita.getEstado() == EstadoCita.CANCELADA) {
            throw new ConflictException("No se puede pagar una cita cancelada");
        }
        if (pagoRepository.existsByCitaId(idCita)) {
            throw new ConflictException("La cita ya tiene un pago registrado");
        }
        if (cita.getPrecio_total() == null || cita.getPrecio_total() <= 0) {
            throw new BusinessRulesException("La cita no tiene un precio válido para realizar el pago");
        }
        return cita;
    }

    private String obtenerAccessToken() {
        if (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank()) {
            throw new BusinessRulesException("Faltan configurar PAYPAL_CLIENT_ID y PAYPAL_CLIENT_SECRET");
        }

        String cred = Base64.getEncoder()
                .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "client_credentials");

        Map<?, ?> tokenResponse = restClient.post()
                .uri(baseUrl + "/v1/oauth2/token")
                .headers(h -> {
                    h.setBasicAuth(cred);
                    h.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
                })
                .body(formData)
                .retrieve()
                .body(Map.class);

        Object token = tokenResponse != null ? tokenResponse.get("access_token") : null;
        if (token == null) {
            throw new BusinessRulesException("No se pudo obtener el token de acceso de PayPal");
        }
        return token.toString();
    }
}

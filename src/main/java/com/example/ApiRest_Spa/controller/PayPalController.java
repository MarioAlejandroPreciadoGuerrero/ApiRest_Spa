package com.example.ApiRest_Spa.controller;

import com.example.ApiRest_Spa.dto.PagoResponse;
import com.example.ApiRest_Spa.exception.ResourceNotFoundException;
import com.example.ApiRest_Spa.model.Usuario;
import com.example.ApiRest_Spa.service.PayPalService;
import com.example.ApiRest_Spa.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/paypal")
public class PayPalController {

    private final PayPalService payPalService;
    private final UsuarioService usuarioService;

    public PayPalController(PayPalService payPalService, UsuarioService usuarioService) {
        this.payPalService = payPalService;
        this.usuarioService = usuarioService;
    }

    @PostMapping("/orders/{idCita}")
    public ResponseEntity<Map<String, String>> crearOrden(HttpServletRequest request,
                                                          @PathVariable Long idCita) {
        Usuario usuario = usuarioAutenticado(request);
        String orderId = payPalService.crearOrden(idCita, usuario.getIdUsuario());
        return ResponseEntity.ok(Map.of("orderId", orderId));
    }

    @PostMapping("/orders/{orderId}/capture")
    public ResponseEntity<PagoResponse> capturarOrden(HttpServletRequest request,
                                                        @PathVariable String orderId,
                                                        @RequestParam Long idCita) {
        Usuario usuario = usuarioAutenticado(request);
        PagoResponse pago = payPalService.capturarOrden(orderId, idCita, usuario.getIdUsuario());
        return ResponseEntity.status(HttpStatus.CREATED).body(pago);
    }

    private Usuario usuarioAutenticado(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Usuario usuario = usuarioService.obtenerUsuarioPorNombre(username);
        if (usuario == null) {
            throw new ResourceNotFoundException("Usuario no encontrado");
        }
        return usuario;
    }
}

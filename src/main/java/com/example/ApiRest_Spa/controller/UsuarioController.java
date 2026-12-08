package com.example.ApiRest_Spa.controller;

import com.example.ApiRest_Spa.dto.UserRequest;
import com.example.ApiRest_Spa.dto.UsuarioResponse;
import com.example.ApiRest_Spa.exception.ForbiddenException;
import com.example.ApiRest_Spa.exception.ResourceNotFoundException;
import com.example.ApiRest_Spa.model.Usuario;
import com.example.ApiRest_Spa.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    @Autowired
    private UsuarioService usuarioService;

    @PostMapping("")
    public ResponseEntity<UsuarioResponse> registrarUsuario(@Valid @RequestBody UserRequest request) {
        Usuario nuevoUsuario = usuarioService.registrarUsuario(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.toResponse(nuevoUsuario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtenerUsuario(HttpServletRequest request,
            @PathVariable Long id) {
        String username = (String) request.getAttribute("username");
        Usuario autenticado = usuarioService.obtenerUsuarioPorNombre(username);
        if (autenticado == null) {
            throw new ResourceNotFoundException("Usuario autenticado no encontrado");
        }
        if (!Objects.equals(autenticado.getIdUsuario(), id)) {
            throw new ForbiddenException("No tienes permiso para consultar este perfil");
        }

        Usuario usuario = usuarioService.obtenerUsuarioPorId(id);
        if (usuario == null) {
            throw new ResourceNotFoundException("Usuario no encontrado");
        }
        return ResponseEntity.ok(usuarioService.toResponse(usuario));
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> obtenerMiPerfil(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Usuario autenticado = usuarioService.obtenerUsuarioPorNombre(username);
        if (autenticado == null) {
            throw new ResourceNotFoundException("Usuario autenticado no encontrado");
        }
        return ResponseEntity.ok(usuarioService.toResponse(autenticado));
    }
}
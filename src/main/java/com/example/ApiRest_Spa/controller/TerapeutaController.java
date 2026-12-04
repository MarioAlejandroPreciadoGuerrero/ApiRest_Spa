package com.example.ApiRest_Spa.controller;

import com.example.ApiRest_Spa.dto.TerapeutaResponse;
import com.example.ApiRest_Spa.service.TerapeutaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/terapeutas")
public class TerapeutaController {

    @Autowired
    private TerapeutaService terapeutaService;

    @GetMapping
    public ResponseEntity<List<TerapeutaResponse>> obtenerTodos() {
        List<TerapeutaResponse> terapeutas = terapeutaService.obtenerTodos().stream()
                .map(terapeutaService::toResponse)
                .toList();
        return ResponseEntity.ok(terapeutas);
    }

    @GetMapping("/{id}/disponibilidad")
    public ResponseEntity<List<LocalTime>> obtenerDisponibilidad(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(defaultValue = "60") int duracionMinutos) {
        return ResponseEntity.ok(
                terapeutaService.obtenerHorariosDisponibles(id, fecha, duracionMinutos));
    }
}
package com.example.ApiRest_Spa.controller;

import com.example.ApiRest_Spa.dto.SalaResponse;
import com.example.ApiRest_Spa.dto.SucursalResponse;
import com.example.ApiRest_Spa.service.SalaService;
import com.example.ApiRest_Spa.service.SucursalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sucursales")
public class SucursalController {

    @Autowired
    private SucursalService sucursalService;

    @Autowired
    private SalaService salaService;

    @GetMapping
    public ResponseEntity<List<SucursalResponse>> obtenerSucursales() {
        List<SucursalResponse> sucursales = sucursalService.obtenerTodas().stream()
                .map(sucursalService::toResponse)
                .toList();
        return ResponseEntity.ok(sucursales);
    }

    @GetMapping("/{idSucursal}/salas")
    public ResponseEntity<List<SalaResponse>> obtenerSalasPorSucursal(@PathVariable Long idSucursal) {
        List<SalaResponse> salas = salaService.obtenerPorIdSucursal(idSucursal).stream()
                .map(salaService::toResponse)
                .toList();
        return ResponseEntity.ok(salas);
    }

    @GetMapping("/{idSucursal}/salas/activas")
    public ResponseEntity<List<SalaResponse>> obtenerSalasActivasPorSucursal(@PathVariable Long idSucursal) {
        List<SalaResponse> salas = salaService.obtenerActivasPorIdSucursal(idSucursal).stream()
                .map(salaService::toResponse)
                .toList();
        return ResponseEntity.ok(salas);
    }
}
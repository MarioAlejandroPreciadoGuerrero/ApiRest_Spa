package com.example.ApiRest_Spa.service;

import com.example.ApiRest_Spa.ENUM.EstadoCita;
import com.example.ApiRest_Spa.dto.TerapeutaResponse;
import com.example.ApiRest_Spa.exception.BusinessRulesException;
import com.example.ApiRest_Spa.exception.ResourceNotFoundException;
import com.example.ApiRest_Spa.model.Sucursal;
import com.example.ApiRest_Spa.model.Terapeuta;
import com.example.ApiRest_Spa.repository.CitaRepository;
import com.example.ApiRest_Spa.repository.TerapeutaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class TerapeutaService {

    @Autowired
    private TerapeutaRepository terapeutaRepository;

    @Autowired
    private CitaRepository citaRepository;

    public TerapeutaService(TerapeutaRepository terapeutaRepository) {
        this.terapeutaRepository = terapeutaRepository;
    }

    public List<Terapeuta> obtenerTodos() {
        return terapeutaRepository.findAll();
    }

    public List<Terapeuta> obtenerPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        return this.terapeutaRepository.buscarPorNombre(nombre.trim());
    }

    public Terapeuta obtenerPorId(Long id) {
        return terapeutaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Terapeuta no encontrado"));
    }

    public List<Terapeuta> obtenerPorServicio(Long idServicio) {
        return terapeutaRepository.findByServicioId(idServicio);
    }

    public List<Terapeuta> obtenerPorSucursal(Long idSucursal) {
        return terapeutaRepository.findBySucursalId(idSucursal);
    }

    public List<Terapeuta> obtenerPorServicioYSucursal(Long idServicio, Long idSucursal) {
        return terapeutaRepository.findByServicioIdAndSucursalId(idServicio, idSucursal);
    }

    public TerapeutaResponse toResponse(Terapeuta t) {
        return TerapeutaResponse.builder()
                .idTerapeuta(t.getId_terapeuta())
                .nombre(t.getUsuario() != null ? t.getUsuario().getNombre() : null)
                .idSucursal(t.getSucursal() != null ? t.getSucursal().getId_sucursal() : null)
                .nombreSucursal(t.getSucursal() != null ? t.getSucursal().getNombre() : null)
                .fechaContratacion(t.getFecha_contratacion())
                .especialidades(t.getServicios() != null
                        ? t.getServicios().stream().map(servicio -> servicio.getNombre()).toList()
                        : Collections.emptyList())
                .build();
    }

    public boolean tieneCitaEnHora(LocalDateTime horaInicio, LocalDateTime horaFin, Long idTerapeuta) {
        return citaRepository.existeCitaQueSolapaTerapeuta(
                idTerapeuta, horaInicio, horaFin, EstadoCita.CANCELADA);
    }

    public List<LocalTime> obtenerHorariosDisponibles(Long idTerapeuta, LocalDate fecha, int duracionMinutos) {
        if (duracionMinutos <= 0) {
            throw new BusinessRulesException("La duración debe ser mayor a 0 minutos");
        }
        Terapeuta terapeuta = obtenerPorId(idTerapeuta);
        Sucursal sucursal = terapeuta.getSucursal();

        LocalTime apertura = parseHoraOrDefault(
                sucursal != null ? sucursal.getHora_apertura() : null, LocalTime.of(9, 0));
        LocalTime cierre = parseHoraOrDefault(
                sucursal != null ? sucursal.getHora_cierre() : null, LocalTime.of(20, 0));

        List<LocalTime> disponibles = new ArrayList<>();
        LocalTime cursor = apertura;
        int pasoMinutos = 30;

        while (!cursor.plusMinutes(duracionMinutos).isAfter(cierre)) {
            LocalDateTime inicioSlot = LocalDateTime.of(fecha, cursor);
            LocalDateTime finSlot = inicioSlot.plusMinutes(duracionMinutos);

            if (!tieneCitaEnHora(inicioSlot, finSlot, idTerapeuta)) {
                disponibles.add(cursor);
            }
            cursor = cursor.plusMinutes(pasoMinutos);
        }

        return disponibles;
    }

    private LocalTime parseHoraOrDefault(String valor, LocalTime porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            String limpio = valor.trim();
            if (limpio.length() == 4 && limpio.charAt(1) == ':') {
                limpio = "0" + limpio;
            }
            return LocalTime.parse(limpio.length() > 5 ? limpio.substring(0, 5) : limpio);
        } catch (Exception ex) {
            return porDefecto;
        }
    }
}
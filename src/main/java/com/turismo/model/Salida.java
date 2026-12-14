package com.turismo.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class Salida {
    private Integer idSalida;
    private Integer idRuta;
    private Integer idGuia;
    private LocalDate fechaSalida;
    private LocalTime horaSalida;
    private String estado;

    // datos extras para mostrar
    private String nombreRuta;
    private String nombreGuia;
    private Integer disponibles;

    public Salida() {}

    public Integer getIdSalida() { return idSalida; }
    public void setIdSalida(Integer idSalida) { this.idSalida = idSalida; }

    public Integer getIdRuta() { return idRuta; }
    public void setIdRuta(Integer idRuta) { this.idRuta = idRuta; }

    public Integer getIdGuia() { return idGuia; }
    public void setIdGuia(Integer idGuia) { this.idGuia = idGuia; }

    public LocalDate getFechaSalida() { return fechaSalida; }
    public void setFechaSalida(LocalDate fechaSalida) { this.fechaSalida = fechaSalida; }

    public LocalTime getHoraSalida() { return horaSalida; }
    public void setHoraSalida(LocalTime horaSalida) { this.horaSalida = horaSalida; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getNombreRuta() { return nombreRuta; }
    public void setNombreRuta(String nombreRuta) { this.nombreRuta = nombreRuta; }

    public String getNombreGuia() { return nombreGuia; }
    public void setNombreGuia(String nombreGuia) { this.nombreGuia = nombreGuia; }

    public Integer getDisponibles() { return disponibles; }
    public void setDisponibles(Integer disponibles) { this.disponibles = disponibles; }
}

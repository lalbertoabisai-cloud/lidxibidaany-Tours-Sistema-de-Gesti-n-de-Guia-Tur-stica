package com.turismo.model;

import java.time.LocalDateTime;

public class Reservacion {
    private Integer idReservacion;
    private Integer idCliente;
    private Integer idSalida;
    private Integer numPersonas;
    private Double precioUnitario;
    private String estado;
    private LocalDateTime fechaCreacion;
    private String notas;

    // extras
    private String nombreCliente;
    private String nombreRuta;
    private LocalDateTime fechaSalida;

    public Reservacion() {}

    public Integer getIdReservacion() { return idReservacion; }
    public void setIdReservacion(Integer idReservacion) { this.idReservacion = idReservacion; }

    public Integer getIdCliente() { return idCliente; }
    public void setIdCliente(Integer idCliente) { this.idCliente = idCliente; }

    public Integer getIdSalida() { return idSalida; }
    public void setIdSalida(Integer idSalida) { this.idSalida = idSalida; }

    public Integer getNumPersonas() { return numPersonas; }
    public void setNumPersonas(Integer numPersonas) { this.numPersonas = numPersonas; }

    public Double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(Double precioUnitario) { this.precioUnitario = precioUnitario; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }

    public String getNombreCliente() { return nombreCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }

    public String getNombreRuta() { return nombreRuta; }
    public void setNombreRuta(String nombreRuta) { this.nombreRuta = nombreRuta; }

    public LocalDateTime getFechaSalida() { return fechaSalida; }
    public void setFechaSalida(LocalDateTime fechaSalida) { this.fechaSalida = fechaSalida; }

    public Double getTotal() {
        return precioUnitario != null && numPersonas != null ? precioUnitario * numPersonas : 0.0;
    }
}
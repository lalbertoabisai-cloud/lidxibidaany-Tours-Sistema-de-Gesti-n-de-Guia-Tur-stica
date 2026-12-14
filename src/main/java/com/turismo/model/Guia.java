package com.turismo.model;

public class Guia extends Persona {
    private String descripcion;
    private boolean activo;

    public Guia() {}

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public boolean isActivoGuia() { return activo; }
    public void setActivoGuia(boolean activoGuia) { this.activo = activoGuia; }
}
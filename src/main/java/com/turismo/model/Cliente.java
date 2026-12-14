package com.turismo.model;

import java.time.LocalDate;

public class Cliente extends Persona {
    private LocalDate fechaNacimiento;
    private Double pesoKg;
    private Double alturaM;
    private String contactoEmergenciaNombre;
    private String contactoEmergenciaTelefono;

    public Cliente() {}

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public Double getPesoKg() { return pesoKg; }
    public void setPesoKg(Double pesoKg) { this.pesoKg = pesoKg; }

    public Double getAlturaM() { return alturaM; }
    public void setAlturaM(Double alturaM) { this.alturaM = alturaM; }

    public String getContactoEmergenciaNombre() { return contactoEmergenciaNombre; }
    public void setContactoEmergenciaNombre(String contactoEmergenciaNombre) { this.contactoEmergenciaNombre = contactoEmergenciaNombre; }

    public String getContactoEmergenciaTelefono() { return contactoEmergenciaTelefono; }
    public void setContactoEmergenciaTelefono(String contactoEmergenciaTelefono) { this.contactoEmergenciaTelefono = contactoEmergenciaTelefono; }
}
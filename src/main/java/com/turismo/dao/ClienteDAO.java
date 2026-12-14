package com.turismo.dao;

import com.turismo.model.Cliente;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public class ClienteDAO {

    private final JdbcTemplate jdbc;

    public ClienteDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insertar(int idCliente, LocalDate fechaNacimiento, Double peso, Double altura,
                         String contactoNombre, String contactoTelefono) {
        String sql = """
            INSERT INTO turismo.cliente
            (id_cliente, fecha_nacimiento, peso_kg, altura_m, contacto_emergencia_nombre, contacto_emergencia_telefono)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        jdbc.update(sql, idCliente, fechaNacimiento, peso, altura, contactoNombre, contactoTelefono);
    }
}
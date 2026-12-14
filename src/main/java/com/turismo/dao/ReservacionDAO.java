package com.turismo.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Map;

@Repository
public class ReservacionDAO {

    private final JdbcTemplate jdbc;

    public ReservacionDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Usar la función fn_puede_reservar
    public Map<String, Object> puedeReservar(int idCliente, int idSalida, int numPersonas) {
        String sql = "SELECT * FROM turismo.fn_puede_reservar(?, ?, ?)";
        return jdbc.queryForMap(sql, idCliente, idSalida, numPersonas);
    }

    // Usar el procedimiento sp_registrar_reservacion
    public void registrarReservacion(int idCliente, int idSalida, int numPersonas) {
        jdbc.update("CALL turismo.sp_registrar_reservacion(?, ?, ?)", 
                    idCliente, idSalida, numPersonas);
    }

    // Usar el procedimiento sp_cancelar_reservacion
    public void cancelarReservacion(int idReservacion, String motivo) {
        jdbc.update("CALL turismo.sp_cancelar_reservacion(?, ?)", 
                    idReservacion, motivo);
    }
}
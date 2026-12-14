package com.turismo.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PagoDAO {

    private final JdbcTemplate jdbc;

    public PagoDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Usar el procedimiento sp_registrar_pago y devolver el id del pago
    public int registrarPago(int idReservacion, int idMetodoPago, double monto) {
    // Llamar al procedimiento con cast explícito
    jdbc.update("CALL turismo.sp_registrar_pago(?::integer, ?::integer, ?::numeric)", 
                idReservacion, idMetodoPago, monto);

    // Obtener el id del pago creado
    return jdbc.queryForObject(
        "SELECT id_pago FROM turismo.pago WHERE id_reservacion = ? ORDER BY id_pago DESC LIMIT 1",
        Integer.class, idReservacion);
}

    // Obtener la referencia del pago
    public String obtenerReferencia(int idPago) {
        return jdbc.queryForObject(
            "SELECT referencia FROM turismo.pago WHERE id_pago = ?",
            String.class, idPago);
    }

    // Usar la función fn_saldo_reservacion
    public Double obtenerSaldo(int idReservacion) {
        String sql = "SELECT turismo.fn_saldo_reservacion(?)";
        return jdbc.queryForObject(sql, Double.class, idReservacion);
    }
}
package com.turismo.dao;

import com.turismo.model.Salida;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public class SalidaDAO {

    private final JdbcTemplate jdbc;

    public SalidaDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Salida> mapper = (rs, rowNum) -> {
        Salida s = new Salida();
        s.setIdSalida(rs.getInt("id_salida"));
        s.setIdRuta(rs.getInt("id_ruta"));
        s.setIdGuia(rs.getObject("id_guia") != null ? rs.getInt("id_guia") : null);
        s.setFechaSalida(rs.getDate("fecha_salida").toLocalDate());
        s.setHoraSalida(rs.getTime("hora_salida").toLocalTime());
        s.setEstado(rs.getString("estado"));
        try {
            s.setNombreRuta(rs.getString("nombre_ruta"));
            s.setNombreGuia(rs.getString("nombre_guia"));
            s.setDisponibles(rs.getInt("disponibles"));
        } catch (Exception ignored) {}
        return s;
    };

    // ========== NUEVO: Crear salida programada ==========
    public int crearSalida(int idRuta, int idGuia, LocalDate fecha, LocalTime hora) {
        String sql = """
            INSERT INTO turismo.salida (id_ruta, id_guia, fecha_salida, hora_salida, estado)
            VALUES (?, ?, ?, ?, 'programada')
            RETURNING id_salida
            """;
        return jdbc.queryForObject(sql, Integer.class, idRuta, idGuia, fecha, hora);
    }
    // Salidas programadas de una ruta (por si las quieres mostrar)
    public List<Salida> listarPorRuta(int idRuta) {
        String sql = """
            SELECT s.*, r.nombre AS nombre_ruta,
                   (p.nombre || ' ' || p.apellido_pat) AS nombre_guia,
                   turismo.fn_disponibilidad_salida(s.id_salida) AS disponibles
            FROM turismo.salida s
            JOIN turismo.ruta r ON r.id_ruta = s.id_ruta
            LEFT JOIN turismo.guia g ON g.id_guia = s.id_guia
            LEFT JOIN turismo.persona p ON p.id_persona = g.id_guia
            WHERE s.id_ruta = ? AND s.estado = 'programada' AND s.fecha_salida >= CURRENT_DATE
            ORDER BY s.fecha_salida, s.hora_salida
            """;
        return jdbc.query(sql, mapper, idRuta);
    }
    // Para el panel del Guía
    public List<Salida> listarPorGuia(int idGuia) {
        String sql = """
            SELECT s.*, r.nombre AS nombre_ruta,
                   turismo.fn_disponibilidad_salida(s.id_salida) AS disponibles
            FROM turismo.salida s
            JOIN turismo.ruta r ON r.id_ruta = s.id_ruta
            WHERE s.id_guia = ?
            ORDER BY s.fecha_salida DESC
            """;
        return jdbc.query(sql, mapper, idGuia);
    }

    public void cancelarSalida(int idSalida) {
        String sql = "UPDATE turismo.salida SET estado = 'cancelada' WHERE id_salida = ?";
        jdbc.update(sql, idSalida);
    }

    // fn_disponibilidad_salida
    public int obtenerDisponibilidad(int idSalida) {
    String sql = "SELECT turismo.fn_disponibilidad_salida(?)";
    Integer disponibles = jdbc.queryForObject(sql, Integer.class, idSalida);
    return disponibles != null ? disponibles : 0;
    }
}
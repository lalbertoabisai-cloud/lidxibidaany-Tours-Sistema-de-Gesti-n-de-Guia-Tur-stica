package com.turismo.dao;

import com.turismo.model.Guia;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class GuiaDAO {

    private final JdbcTemplate jdbc;

    public GuiaDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Guia> mapper = (rs, rowNum) -> {
        Guia g = new Guia();
        g.setIdPersona(rs.getInt("id_guia"));
        g.setNombre(rs.getString("nombre"));
        g.setApellidoPat(rs.getString("apellido_pat"));
        g.setApellidoMat(rs.getString("apellido_mat"));
        g.setDescripcion(rs.getString("descripcion"));
        g.setActivoGuia(rs.getBoolean("activo"));
        return g;
    };

    public List<Guia> listarPorActividad(int idActividad) {
        String sql = """
            SELECT g.id_guia, p.nombre, p.apellido_pat, p.apellido_mat, g.descripcion, g.activo
            FROM turismo.guia g
            JOIN turismo.persona p ON p.id_persona = g.id_guia
            JOIN turismo.guia_actividad ga ON ga.id_guia = g.id_guia
            WHERE ga.id_actividad = ? AND g.activo = true AND p.activo = true
            ORDER BY p.nombre
            """;
        return jdbc.query(sql, mapper, idActividad);
    }

    // Verificar si el guía ya tiene una salida ese día (no cancelada)
    public boolean tieneSalidaEseDia(int idGuia, LocalDate fecha) {
        String sql = """
            SELECT COUNT(*) 
            FROM turismo.salida 
            WHERE id_guia = ? 
              AND fecha_salida = ? 
              AND estado <> 'cancelada'
            """;
        Integer count = jdbc.queryForObject(sql, Integer.class, idGuia, fecha);
        return count != null && count > 0;
    }
}
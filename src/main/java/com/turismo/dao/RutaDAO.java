package com.turismo.dao;

import com.turismo.model.Ruta;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RutaDAO {

    private final JdbcTemplate jdbc;

    public RutaDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Ruta> mapper = (rs, rowNum) -> {
        Ruta r = new Ruta();
        r.setIdRuta(rs.getInt("id_ruta"));
        r.setIdActividad(rs.getInt("id_actividad"));
        r.setNombre(rs.getString("nombre"));
        r.setDescripcion(rs.getString("descripcion"));
        r.setDificultad(rs.getString("dificultad"));
        r.setDistanciaKm(rs.getDouble("distancia_km"));
        r.setDuracionHoras(rs.getDouble("duracion_horas"));
        r.setPuntoEncuentro(rs.getString("punto_encuentro"));
        r.setPrecioPorPersona(rs.getDouble("precio_por_persona"));
        r.setCupoMaximo(rs.getInt("cupo_maximo"));
        r.setActiva(rs.getBoolean("activa"));
        try {
            r.setNombreActividad(rs.getString("nombre_actividad"));
        } catch (Exception ignored) {}
        return r;
    };

    // Rutas por tipo de actividad (1=Ciclismo, 2=Senderismo, 3=Tour Guiado)
    public List<Ruta> listarPorActividad(int idActividad) {
        String sql = """
            SELECT r.*, a.nombre AS nombre_actividad
            FROM turismo.ruta r
            JOIN turismo.actividad a ON a.id_actividad = r.id_actividad
            WHERE r.id_actividad = ? AND r.activa = true
            ORDER BY r.nombre
            """;
        return jdbc.query(sql, mapper, idActividad);
    }

    public Ruta buscarPorId(int idRuta) {
        String sql = """
            SELECT r.*, a.nombre AS nombre_actividad
            FROM turismo.ruta r
            JOIN turismo.actividad a ON a.id_actividad = r.id_actividad
            WHERE r.id_ruta = ?
            """;
        return jdbc.queryForObject(sql, mapper, idRuta);
    }

    // Para Admin / Dev
    public List<Ruta> listarTodas() {
        String sql = """
            SELECT r.*, a.nombre AS nombre_actividad
            FROM turismo.ruta r
            JOIN turismo.actividad a ON a.id_actividad = r.id_actividad
            ORDER BY a.nombre, r.nombre
            """;
        return jdbc.query(sql, mapper);
    }
}
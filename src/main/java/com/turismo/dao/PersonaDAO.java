package com.turismo.dao;

import com.turismo.model.Persona;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PersonaDAO {

    private final JdbcTemplate jdbc;

    public PersonaDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Persona> mapper = (rs, rowNum) -> {
        Persona p = new Persona();
        p.setIdPersona(rs.getInt("id_persona"));
        p.setNombre(rs.getString("nombre"));
        p.setApellidoPat(rs.getString("apellido_pat"));
        p.setApellidoMat(rs.getString("apellido_mat"));
        p.setCorreo(rs.getString("correo"));
        p.setTelefono(rs.getString("telefono"));
        p.setNombreUsuario(rs.getString("nombre_usuario"));
        p.setContrasenaHash(rs.getString("contrasena_hash"));
        p.setFechaRegistro(rs.getTimestamp("fecha_registro").toLocalDateTime());
        p.setActivo(rs.getBoolean("activo"));
        return p;
    };

    // ========== LOGIN ==========
    public Optional<Persona> buscarPorUsuario(String nombreUsuario) {
        String sql = "SELECT * FROM turismo.persona WHERE nombre_usuario = ? AND activo = true";
        List<Persona> lista = jdbc.query(sql, mapper, nombreUsuario);
        return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
    }

    // ========== ROLES DE UNA PERSONA ==========
    public List<String> obtenerRoles(int idPersona) {
        String sql = """
            SELECT r.nombre
            FROM turismo.persona_rol pr
            JOIN turismo.rol r ON r.id_rol = pr.id_rol
            WHERE pr.id_persona = ?
            """;
        return jdbc.queryForList(sql, String.class, idPersona);
    }

    // ========== REGISTRO DE PERSONA ==========
    public int insertar(Persona persona) {
        String sql = """
            INSERT INTO turismo.persona
            (nombre, apellido_pat, apellido_mat, correo, telefono, nombre_usuario, contrasena_hash)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id_persona
            """;
        return jdbc.queryForObject(sql, Integer.class,
                persona.getNombre(),
                persona.getApellidoPat(),
                persona.getApellidoMat(),
                persona.getCorreo().toLowerCase(),
                persona.getTelefono(),
                persona.getNombreUsuario(),
                persona.getContrasenaHash());
    }

    // ========== ASIGNAR ROL ==========
    public void asignarRol(int idPersona, int idRol) {
        String sql = "INSERT INTO turismo.persona_rol (id_persona, id_rol) VALUES (?, ?)";
        jdbc.update(sql, idPersona, idRol);
    }

    // ========== VERIFICAR SI EXISTE USUARIO O CORREO ==========
    public boolean existeUsuario(String nombreUsuario) {
        String sql = "SELECT COUNT(*) FROM turismo.persona WHERE nombre_usuario = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, nombreUsuario);
        return count != null && count > 0;
    }

    public boolean existeCorreo(String correo) {
        String sql = "SELECT COUNT(*) FROM turismo.persona WHERE correo = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, correo.toLowerCase());
        return count != null && count > 0;
    }
}
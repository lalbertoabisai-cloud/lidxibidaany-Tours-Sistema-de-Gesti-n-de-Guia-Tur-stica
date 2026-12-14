package com.turismo.controller;

import com.turismo.dao.RutaDAO;
import com.turismo.dao.GuiaDAO;
import com.turismo.model.Ruta;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
public class AdminController {

    private final JdbcTemplate jdbc;
    private final RutaDAO rutaDAO;
    private final GuiaDAO guiaDAO;

    public AdminController(JdbcTemplate jdbc, RutaDAO rutaDAO, GuiaDAO guiaDAO) {
        this.jdbc = jdbc;
        this.rutaDAO = rutaDAO;
        this.guiaDAO = guiaDAO;
    }

    @GetMapping("/admin")
    public String panelAdmin(HttpSession session, Model model) {
        if (session.getAttribute("usuario") == null) return "redirect:/login";

        // Listar rutas
        List<Ruta> rutas = rutaDAO.listarTodas();
        model.addAttribute("rutas", rutas);

        // Listar actividades para asignar al guía o a la nueva ruta
        var actividades = jdbc.queryForList("""
            SELECT id_actividad, nombre
            FROM turismo.actividad
            ORDER BY nombre
            """);
        model.addAttribute("actividades", actividades);

        // Listar guías
        String sqlGuias = """
            SELECT g.id_guia, p.nombre, p.apellido_pat, p.apellido_mat, g.descripcion, g.activo,
                   STRING_AGG(a.nombre, ', ') AS actividades
            FROM turismo.guia g
            JOIN turismo.persona p ON p.id_persona = g.id_guia
            LEFT JOIN turismo.guia_actividad ga ON ga.id_guia = g.id_guia
            LEFT JOIN turismo.actividad a ON a.id_actividad = ga.id_actividad
            GROUP BY g.id_guia, p.nombre, p.apellido_pat, p.apellido_mat, g.descripcion, g.activo
            ORDER BY p.nombre, p.apellido_pat
            """;
        var guias = jdbc.queryForList(sqlGuias);
        model.addAttribute("guias", guias);

        // Listar todos los clientes (sin opción de insertar desde el panel)
        String sqlClientes = """
            SELECT c.id_cliente,
                   p.nombre,
                   p.apellido_pat,
                   p.apellido_mat,
                   p.correo,
                   p.telefono,
                   p.nombre_usuario,
                   p.activo,
                   c.fecha_nacimiento
            FROM turismo.cliente c
            JOIN turismo.persona p ON p.id_persona = c.id_cliente
            ORDER BY p.nombre, p.apellido_pat, c.id_cliente
            """;
        var clientes = jdbc.queryForList(sqlClientes);
        model.addAttribute("clientes", clientes);

        // Listar todos los pagos con el nombre del cliente
        String sqlPagos = """
            SELECT pa.id_pago,
                   pa.id_reservacion,
                   mp.nombre AS metodo_pago,
                   pa.monto,
                   pa.referencia,
                   pa.estado,
                   pa.fecha_creacion,
                   pa.fecha_pago,
                   (p.nombre || ' ' || p.apellido_pat || COALESCE(' ' || p.apellido_mat, '')) AS cliente
            FROM turismo.pago pa
            JOIN turismo.reservacion r ON r.id_reservacion = pa.id_reservacion
            JOIN turismo.cliente c ON c.id_cliente = r.id_cliente
            JOIN turismo.persona p ON p.id_persona = c.id_cliente
            JOIN turismo.metodo_pago mp ON mp.id_metodo_pago = pa.id_metodo_pago
            ORDER BY pa.fecha_creacion DESC, pa.id_pago DESC
            """;
        var pagos = jdbc.queryForList(sqlPagos);
        model.addAttribute("pagos", pagos);

        // Listar reservaciones recientes
        String sqlReservas = """
            SELECT r.id_reservacion,
                   (p.nombre || ' ' || p.apellido_pat) AS cliente,
                   ru.nombre AS ruta,
                   s.fecha_salida,
                   r.num_personas,
                   r.estado,
                   r.precio_unitario * r.num_personas AS total
            FROM turismo.reservacion r
            JOIN turismo.cliente c ON c.id_cliente = r.id_cliente
            JOIN turismo.persona p ON p.id_persona = c.id_cliente
            JOIN turismo.salida s ON s.id_salida = r.id_salida
            JOIN turismo.ruta ru ON ru.id_ruta = s.id_ruta
            ORDER BY r.fecha_creacion DESC
            LIMIT 30
            """;
        var reservaciones = jdbc.queryForList(sqlReservas);
        model.addAttribute("reservaciones", reservaciones);

        model.addAttribute("usuario", session.getAttribute("usuario"));
        return "admin-panel";
    }

    // Activar o desactivar cliente (en turismo.persona)
    @PostMapping("/admin/cambiar-estado-cliente/{id}")
    public String cambiarEstadoCliente(@PathVariable int id,
                                       @RequestParam boolean activo,
                                       RedirectAttributes redirectAttributes) {
        jdbc.update("UPDATE turismo.persona SET activo = ? WHERE id_persona = ?", activo, id);
        redirectAttributes.addFlashAttribute("mensajeOk",
                activo ? "Cliente activado correctamente." : "Cliente desactivado correctamente.");
        redirectAttributes.addFlashAttribute("pestanaActiva", "clientes");
        return "redirect:/admin";
    }

    // Cancelar pago pidiendo contraseña del administrador
    @PostMapping("/admin/cancelar-pago/{id}")
    public String cancelarPago(@PathVariable int id,
                               @RequestParam String passwordAdmin,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("pestanaActiva", "pagos");

        Object usuarioObj = session.getAttribute("usuario");
        if (usuarioObj == null) {
            return "redirect:/login";
        }

        if (passwordAdmin == null || passwordAdmin.isBlank()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Debes ingresar tu contraseña de administrador para cancelar el pago.");
            return "redirect:/admin";
        }

        String hashGuardado = obtenerHashAdmin(usuarioObj);
        if (hashGuardado == null || !coincidePassword(passwordAdmin, hashGuardado)) {
            redirectAttributes.addFlashAttribute("mensajeError", "Contraseña de administrador incorrecta. No se canceló el pago.");
            return "redirect:/admin";
        }

        try {
            int filas = jdbc.update("""
                UPDATE turismo.pago
                   SET estado = 'rechazado',
                       fecha_pago = NULL
                 WHERE id_pago = ?
                   AND estado <> 'rechazado'
                """, id);

            if (filas > 0) {
                redirectAttributes.addFlashAttribute("mensajeOk", "Pago #" + id + " cancelado correctamente.");
            } else {
                redirectAttributes.addFlashAttribute("mensajeError", "El pago no existe o ya estaba cancelado.");
            }
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("mensajeError", "No se pudo cancelar el pago: " + ex.getMessage());
        }

        return "redirect:/admin";
    }

    private String obtenerHashAdmin(Object usuarioObj) {
        Integer idPersona = extraerIdPersona(usuarioObj);
        if (idPersona != null) {
            List<String> hashes = jdbc.queryForList(
                "SELECT contrasena_hash FROM turismo.persona WHERE id_persona = ?",
                String.class, idPersona
            );
            if (!hashes.isEmpty()) return hashes.get(0);
        }

        String username = extraerUsername(usuarioObj);
        if (username != null && !username.isBlank()) {
            List<String> hashes = jdbc.queryForList(
                "SELECT contrasena_hash FROM turismo.persona WHERE nombre_usuario = ?",
                String.class, username
            );
            if (!hashes.isEmpty()) return hashes.get(0);
        }

        return null;
    }

    private Integer extraerIdPersona(Object usuarioObj) {
        if (usuarioObj instanceof Map<?, ?> map) {
            Object val = map.get("id_persona");
            if (val == null) val = map.get("idPersona");
            if (val instanceof Number n) return n.intValue();
        }
        try {
            var m = usuarioObj.getClass().getMethod("getIdPersona");
            Object val = m.invoke(usuarioObj);
            if (val instanceof Number n) return n.intValue();
        } catch (Exception ignored) {}
        try {
            var m = usuarioObj.getClass().getMethod("getId_persona");
            Object val = m.invoke(usuarioObj);
            if (val instanceof Number n) return n.intValue();
        } catch (Exception ignored) {}
        return null;
    }

    private String extraerUsername(Object usuarioObj) {
        if (usuarioObj instanceof Map<?, ?> map) {
            Object val = map.get("nombre_usuario");
            if (val == null) val = map.get("nombreUsuario");
            if (val != null) return val.toString();
        }
        try {
            var m = usuarioObj.getClass().getMethod("getNombreUsuario");
            Object val = m.invoke(usuarioObj);
            if (val != null) return val.toString();
        } catch (Exception ignored) {}
        try {
            var m = usuarioObj.getClass().getMethod("getNombre_usuario");
            Object val = m.invoke(usuarioObj);
            if (val != null) return val.toString();
        } catch (Exception ignored) {}
        return null;
    }

    private boolean coincidePassword(String rawPassword, String storedHash) {
        if (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$")) {
            try {
                Class<?> bcryptCls = Class.forName("org.springframework.security.crypto.bcrypt.BCrypt");
                var checkpw = bcryptCls.getMethod("checkpw", CharSequence.class, String.class);
                return Boolean.TRUE.equals(checkpw.invoke(null, rawPassword, storedHash));
            } catch (Exception ignored) {
                return false;
            }
        }
        return rawPassword.equals(storedHash);
    }

    // Agregar nuevo tour / ruta
    @PostMapping("/admin/agregar-ruta")
    public String agregarRuta(@RequestParam String nombre,
                              @RequestParam int idActividad,
                              @RequestParam String dificultad,
                              @RequestParam(required = false) BigDecimal distanciaKm,
                              @RequestParam(required = false) BigDecimal duracionHoras,
                              @RequestParam(required = false, defaultValue = "") String puntoEncuentro,
                              @RequestParam BigDecimal precioPorPersona,
                              @RequestParam int cupoMaximo,
                              @RequestParam(required = false, defaultValue = "") String descripcion) {

        BigDecimal distanciaFinal = (distanciaKm == null || distanciaKm.compareTo(BigDecimal.ZERO) <= 0)
                ? new BigDecimal("5.00") : distanciaKm;
        BigDecimal duracionFinal = (duracionHoras == null || duracionHoras.compareTo(BigDecimal.ZERO) <= 0)
                ? new BigDecimal("2.0") : duracionHoras;
        String puntoFinal = puntoEncuentro.trim().isEmpty()
                ? "Centro Histórico de Oaxaca" : puntoEncuentro.trim();
        String descFinal = descripcion.trim().isEmpty()
                ? "Tour/ruta registrado desde el panel de administración." : descripcion.trim();

        jdbc.update(
            """
            INSERT INTO turismo.ruta (
                id_actividad, nombre, descripcion, dificultad,
                distancia_km, duracion_horas, punto_encuentro,
                precio_por_persona, cupo_maximo, activa
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, true)
            """,
            idActividad,
            nombre.trim(),
            descFinal,
            dificultad.trim(),
            distanciaFinal,
            duracionFinal,
            puntoFinal,
            precioPorPersona,
            cupoMaximo
        );

        return "redirect:/admin";
    }

    // Cancelar reservación
    @PostMapping("/admin/cancelar-reserva/{id}")
    public String cancelarReserva(@PathVariable int id) {
        jdbc.update("UPDATE turismo.reservacion SET estado = 'cancelada' WHERE id_reservacion = ?", id);
        return "redirect:/admin";
    }

    // Desactivar ruta
    @PostMapping("/admin/desactivar-ruta/{id}")
    public String desactivarRuta(@PathVariable int id) {
        jdbc.update("UPDATE turismo.ruta SET activa = false WHERE id_ruta = ?", id);
        return "redirect:/admin";
    }

    // Activar ruta
    @PostMapping("/admin/activar-ruta/{id}")
    public String activarRuta(@PathVariable int id) {
        jdbc.update("UPDATE turismo.ruta SET activa = true WHERE id_ruta = ?", id);
        return "redirect:/admin";
    }

    // Agregar o reactivar guía por nombre
    @PostMapping("/admin/agregar-guia")
    public String agregarGuia(@RequestParam String nombre,
                              @RequestParam(required = false, defaultValue = "") String apellidoPat,
                              @RequestParam(required = false, defaultValue = "") String apellidoMat,
                              @RequestParam(required = false, defaultValue = "") String descripcion,
                              @RequestParam(required = false) Integer idActividad) {

        String nombreLimpio = nombre.trim();
        String patLimpio = apellidoPat.trim();
        String matLimpio = apellidoMat.trim();

        List<Integer> encontrados;
        if (!patLimpio.isEmpty()) {
            encontrados = jdbc.queryForList(
                """
                SELECT id_persona
                FROM turismo.persona
                WHERE LOWER(nombre) = LOWER(?)
                  AND LOWER(apellido_pat) = LOWER(?)
                ORDER BY id_persona
                LIMIT 1
                """,
                Integer.class, nombreLimpio, patLimpio
            );
        } else {
            encontrados = jdbc.queryForList(
                """
                SELECT id_persona
                FROM turismo.persona
                WHERE LOWER(nombre) = LOWER(?)
                ORDER BY id_persona
                LIMIT 1
                """,
                Integer.class, nombreLimpio
            );
        }

        int idGuia;
        if (!encontrados.isEmpty()) {
            idGuia = encontrados.get(0);
        } else {
            String sufijo = UUID.randomUUID().toString().substring(0, 8);
            String baseUser = nombreLimpio.toLowerCase().replaceAll("[^a-z0-9]", "");
            if (baseUser.isEmpty()) baseUser = "guia";
            String usuarioGenerado = baseUser + "_" + sufijo;
            String correoGenerado = usuarioGenerado + "@turismo.local";
            String apellidoFinal = patLimpio.isEmpty() ? "SinApellido" : patLimpio;
            String matFinal = matLimpio.isEmpty() ? null : matLimpio;

            Integer nuevoId = jdbc.queryForObject(
                """
                INSERT INTO turismo.persona
                    (nombre, apellido_pat, apellido_mat, correo, telefono, nombre_usuario, contrasena_hash, activo)
                VALUES (?, ?, ?, ?, NULL, ?, 'guia1234', true)
                RETURNING id_persona
                """,
                Integer.class, nombreLimpio, apellidoFinal, matFinal, correoGenerado, usuarioGenerado
            );
            idGuia = nuevoId;
        }

        // Asegurar rol Guía (id_rol = 3)
        jdbc.update(
            """
            INSERT INTO turismo.persona_rol (id_persona, id_rol)
            SELECT ?, id_rol FROM turismo.rol WHERE nombre = 'Guía'
            ON CONFLICT DO NOTHING
            """,
            idGuia
        );

        // Insertar o reactivar en turismo.guia
        int actualizados = jdbc.update(
            """
            UPDATE turismo.guia
            SET activo = true,
                descripcion = COALESCE(NULLIF(?, ''), descripcion)
            WHERE id_guia = ?
            """,
            descripcion.trim(), idGuia
        );
        if (actualizados == 0) {
            String descFinal = descripcion.trim().isEmpty()
                ? "Guía registrado desde el panel de administración."
                : descripcion.trim();
            jdbc.update(
                "INSERT INTO turismo.guia (id_guia, descripcion, activo) VALUES (?, ?, true)",
                idGuia, descFinal
            );
        }

        // Asignar actividad si se seleccionó una
        if (idActividad != null) {
            jdbc.update(
                """
                INSERT INTO turismo.guia_actividad (id_guia, id_actividad)
                VALUES (?, ?)
                ON CONFLICT DO NOTHING
                """,
                idGuia, idActividad
            );
        }

        return "redirect:/admin";
    }

    // Activar o desactivar guía
    @PostMapping("/admin/cambiar-estado-guia/{id}")
    public String cambiarEstadoGuia(@PathVariable int id, @RequestParam boolean activo) {
        jdbc.update("UPDATE turismo.guia SET activo = ? WHERE id_guia = ?", activo, id);
        return "redirect:/admin";
    }

    // Quitar guía definitivamente
    @PostMapping("/admin/eliminar-guia/{id}")
    public String eliminarGuia(@PathVariable int id) {
        jdbc.update("DELETE FROM turismo.guia_actividad WHERE id_guia = ?", id);
        jdbc.update("DELETE FROM turismo.guia WHERE id_guia = ?", id);
        return "redirect:/admin";
    }
        // ==================== PROCEDIMIENTO ALMACENADO ====================
    @PostMapping("/admin/cancelar-salida-proc/{id}")
    public String cancelarConProcedimiento(@PathVariable int id) {
        jdbc.update("CALL turismo.sp_cancelar_salida_y_reservas(?)", id);
        return "redirect:/admin";
    }

    // ==================== REPORTES CON OPERADORES DE CONJUNTOS ====================
    @GetMapping("/admin/reportes")
    public String reportes(Model model) {
    // UNION
    List<Map<String, Object>> union = jdbc.queryForList(
        "SELECT * FROM turismo.vw_clientes_o_guias ORDER BY nombre LIMIT 50");
    model.addAttribute("union", union);

    // INTERSECT
    List<Map<String, Object>> intersect = jdbc.queryForList(
        "SELECT * FROM turismo.vw_clientes_y_guias");
    model.addAttribute("intersect", intersect);

    // EXCEPT
    List<Map<String, Object>> except = jdbc.queryForList(
        "SELECT * FROM turismo.vw_solo_clientes ORDER BY nombre LIMIT 50");
    model.addAttribute("except", except);

    return "admin-reportes";
    }

    // ==================== AUDITORÍA ====================
    @GetMapping("/admin/auditoria")
    public String verAuditoria(Model model) {
        List<Map<String, Object>> logs = jdbc.queryForList(
            "SELECT * FROM turismo.auditoria ORDER BY fecha DESC LIMIT 100");
        model.addAttribute("logs", logs);
        return "admin-auditoria";
    }
}
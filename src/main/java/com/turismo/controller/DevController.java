package com.turismo.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class DevController {

    private final JdbcTemplate jdbc;

    public DevController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/dev")
    public String panelDev(HttpSession session, Model model) {
        if (session.getAttribute("usuario") == null) return "redirect:/login";

        // Listar guías (solo activar/desactivar)
        var guias = jdbc.queryForList("""
            SELECT g.id_guia,
                   p.nombre,
                   p.apellido_pat,
                   p.apellido_mat,
                   g.descripcion,
                   g.activo,
                   STRING_AGG(a.nombre, ', ') AS actividades
            FROM turismo.guia g
            JOIN turismo.persona p ON p.id_persona = g.id_guia
            LEFT JOIN turismo.guia_actividad ga ON ga.id_guia = g.id_guia
            LEFT JOIN turismo.actividad a ON a.id_actividad = ga.id_actividad
            GROUP BY g.id_guia, p.nombre, p.apellido_pat, p.apellido_mat, g.descripcion, g.activo
            ORDER BY p.nombre, p.apellido_pat, g.id_guia
            """);
        model.addAttribute("guias", guias);

        // Listar tours / rutas (solo activar/desactivar)
        var rutas = jdbc.queryForList("""
            SELECT r.id_ruta,
                   r.nombre,
                   a.nombre AS actividad,
                   r.dificultad,
                   r.precio_por_persona,
                   r.cupo_maximo,
                   r.activa
            FROM turismo.ruta r
            JOIN turismo.actividad a ON a.id_actividad = r.id_actividad
            ORDER BY r.nombre, r.id_ruta
            """);
        model.addAttribute("rutas", rutas);

        // Listar clientes (solo activar/desactivar)
        var clientes = jdbc.queryForList("""
            SELECT c.id_cliente,
                   p.nombre,
                   p.apellido_pat,
                   p.apellido_mat,
                   p.correo,
                   p.telefono,
                   p.nombre_usuario,
                   p.activo
            FROM turismo.cliente c
            JOIN turismo.persona p ON p.id_persona = c.id_cliente
            ORDER BY p.nombre, p.apellido_pat, c.id_cliente
            """);
        model.addAttribute("clientes", clientes);

        model.addAttribute("usuario", session.getAttribute("usuario"));
        return "dev-panel";
    }

    // Activar o desactivar guía
    @PostMapping("/dev/cambiar-estado-guia/{id}")
    public String cambiarEstadoGuia(@PathVariable int id,
                                      @RequestParam boolean activo,
                                      RedirectAttributes redirectAttributes) {
        jdbc.update("UPDATE turismo.guia SET activo = ? WHERE id_guia = ?", activo, id);
        redirectAttributes.addFlashAttribute("mensajeOk",
                activo ? "Guía activado correctamente." : "Guía desactivado correctamente.");
        redirectAttributes.addFlashAttribute("pestanaActiva", "guias");
        return "redirect:/dev";
    }

    // Activar o desactivar tour / ruta
    @PostMapping("/dev/cambiar-estado-ruta/{id}")
    public String cambiarEstadoRuta(@PathVariable int id,
                                      @RequestParam boolean activa,
                                      RedirectAttributes redirectAttributes) {
        jdbc.update("UPDATE turismo.ruta SET activa = ? WHERE id_ruta = ?", activa, id);
        redirectAttributes.addFlashAttribute("mensajeOk",
                activa ? "Tour activado correctamente." : "Tour desactivado correctamente.");
        redirectAttributes.addFlashAttribute("pestanaActiva", "tours");
        return "redirect:/dev";
    }

    // Activar o desactivar cliente
    @PostMapping("/dev/cambiar-estado-cliente/{id}")
    public String cambiarEstadoCliente(@PathVariable int id,
                                         @RequestParam boolean activo,
                                         RedirectAttributes redirectAttributes) {
        jdbc.update("UPDATE turismo.persona SET activo = ? WHERE id_persona = ?", activo, id);
        redirectAttributes.addFlashAttribute("mensajeOk",
                activo ? "Cliente activado correctamente." : "Cliente desactivado correctamente.");
        redirectAttributes.addFlashAttribute("pestanaActiva", "clientes");
        return "redirect:/dev";
    }
}
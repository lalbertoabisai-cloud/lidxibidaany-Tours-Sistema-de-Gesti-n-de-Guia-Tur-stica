package com.turismo.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@Controller
public class ClienteController {

    private final JdbcTemplate jdbc;

    public ClienteController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/mis-tours")
    public String misTours(HttpSession session, Model model) {
        if (session.getAttribute("usuario") == null) {
            return "redirect:/login";
        }

        Integer idCliente = (Integer) session.getAttribute("idPersona");

        String sql = """
            SELECT 
                r.id_reservacion,
                ru.nombre AS ruta,
                COALESCE(p.nombre || ' ' || p.apellido_pat, 'Por asignar') AS guia,
                TO_CHAR(s.fecha_salida, 'YYYY-MM-DD') AS fecha_salida,
                TO_CHAR(s.hora_salida, 'HH24:MI') AS hora_salida,
                r.num_personas,
                r.estado,
                (r.precio_unitario * r.num_personas) AS total
            FROM turismo.reservacion r
            JOIN turismo.salida s ON s.id_salida = r.id_salida
            JOIN turismo.ruta ru ON ru.id_ruta = s.id_ruta
            LEFT JOIN turismo.guia g ON g.id_guia = s.id_guia
            LEFT JOIN turismo.persona p ON p.id_persona = g.id_guia
            WHERE r.id_cliente = ?
            ORDER BY s.fecha_salida DESC
            """;

        List<Map<String, Object>> tours = jdbc.queryForList(sql, idCliente);
        model.addAttribute("tours", tours);
        model.addAttribute("usuario", session.getAttribute("usuario"));

        return "mis-tours";
    }
}
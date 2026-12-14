package com.turismo.controller;

import com.turismo.dao.PersonaDAO;
import com.turismo.model.Persona;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
public class LoginController {

    private final PersonaDAO personaDAO;
    private final JdbcTemplate jdbc;

    public LoginController(PersonaDAO personaDAO, JdbcTemplate jdbc) {
        this.personaDAO = personaDAO;
        this.jdbc = jdbc;
    }

    @GetMapping({"/", "/login"})
    public String mostrarLogin() {
        return "login";
    }

    @PostMapping("/login")
    public String procesarLogin(@RequestParam String usuario,
                                @RequestParam String password,
                                HttpSession session,
                                Model model) {

        // Usar la función fn_usuario_por_username
        String sql = "SELECT * FROM turismo.fn_usuario_por_username(?)";
        List<Map<String, Object>> resultado = jdbc.queryForList(sql, usuario);

        if (resultado.isEmpty()) {
            model.addAttribute("error", "Usuario no encontrado");
            return "login";
        }

        Map<String, Object> datos = resultado.get(0);

        // Obtener la persona completa con el DAO (para tener el objeto Persona)
        Optional<Persona> opt = personaDAO.buscarPorUsuario(usuario);
        if (opt.isEmpty()) {
            model.addAttribute("error", "Usuario no encontrado");
            return "login";
        }

        Persona persona = opt.get();

        // Validar contraseña
        if (!persona.getContrasenaHash().equals(password)) {
            model.addAttribute("error", "Contraseña incorrecta");
            return "login";
        }

        List<String> roles = personaDAO.obtenerRoles(persona.getIdPersona());

        session.setAttribute("usuario", persona);
        session.setAttribute("roles", roles);
        session.setAttribute("idPersona", persona.getIdPersona());

        // Redirección según rol
        if (roles.contains("Administrador")) {
            return "redirect:/admin";
        } else if (roles.contains("Desarrollador")) {
            return "redirect:/dev";
        } else if (roles.contains("Guía")) {
            return "redirect:/guia";
        } else {
            return "redirect:/principal"; // Cliente
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
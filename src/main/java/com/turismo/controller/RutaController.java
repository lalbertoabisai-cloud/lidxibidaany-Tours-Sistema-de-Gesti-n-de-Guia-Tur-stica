package com.turismo.controller;

import com.turismo.dao.RutaDAO;
import com.turismo.model.Ruta;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class RutaController {

    private final RutaDAO rutaDAO;

    public RutaController(RutaDAO rutaDAO) {
        this.rutaDAO = rutaDAO;
    }

    // idActividad: 1=Ciclismo, 2=Senderismo, 3=Tour Guiado
    @GetMapping("/rutas/{idActividad}")
    public String listarRutas(@PathVariable int idActividad, HttpSession session, Model model) {
        if (session.getAttribute("usuario") == null) {
            return "redirect:/login";
        }

        List<Ruta> rutas = rutaDAO.listarPorActividad(idActividad);
        model.addAttribute("rutas", rutas);

        String nombreActividad = switch (idActividad) {
            case 1 -> "Ciclismo";
            case 2 -> "Senderismo";
            case 3 -> "Tour Guiado";
            default -> "Actividad";
        };
        model.addAttribute("nombreActividad", nombreActividad);
        model.addAttribute("idActividad", idActividad);

        return "rutas";
    }
}
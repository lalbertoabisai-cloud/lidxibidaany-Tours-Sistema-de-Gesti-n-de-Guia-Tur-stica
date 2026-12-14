package com.turismo.controller;

import com.turismo.dao.SalidaDAO;
import com.turismo.model.Salida;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class GuiaController {

    private final SalidaDAO salidaDAO;

    public GuiaController(SalidaDAO salidaDAO) {
        this.salidaDAO = salidaDAO;
    }

    @GetMapping("/guia")
    public String panelGuia(HttpSession session, Model model) {
        if (session.getAttribute("usuario") == null) {
            return "redirect:/login";
        }

        Integer idGuia = (Integer) session.getAttribute("idPersona");
        List<Salida> salidas = salidaDAO.listarPorGuia(idGuia);

        model.addAttribute("salidas", salidas);
        model.addAttribute("usuario", session.getAttribute("usuario"));
        return "guia-panel";
    }

    @PostMapping("/guia/cancelar/{idSalida}")
    public String cancelarSalida(@PathVariable int idSalida) {
        salidaDAO.cancelarSalida(idSalida);
        return "redirect:/guia";
    }
}
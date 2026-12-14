package com.turismo.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class TicketController {

    @GetMapping("/ticket")
    public String mostrarTicket(HttpSession session, Model model) {
        if (session.getAttribute("usuario") == null) {
            return "redirect:/login";
        }

        model.addAttribute("referencia", session.getAttribute("ticket_referencia"));
        model.addAttribute("total", session.getAttribute("ticket_total"));
        model.addAttribute("personas", session.getAttribute("ticket_personas"));
        model.addAttribute("idReservacion", session.getAttribute("ticket_idReservacion"));
        model.addAttribute("usuario", session.getAttribute("usuario"));
        model.addAttribute("metodoPago", session.getAttribute("ticket_metodoPago"));

        return "ticket";
    }
}
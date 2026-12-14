package com.turismo.controller;

import com.turismo.dao.GuiaDAO;
import com.turismo.dao.PagoDAO;
import com.turismo.dao.ReservacionDAO;
import com.turismo.dao.RutaDAO;
import com.turismo.dao.SalidaDAO;
import com.turismo.model.Guia;
import com.turismo.model.Ruta;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Controller
public class ReservacionController {

    private final RutaDAO rutaDAO;
    private final GuiaDAO guiaDAO;
    private final SalidaDAO salidaDAO;
    private final ReservacionDAO reservacionDAO;
    private final PagoDAO pagoDAO;
    private final JdbcTemplate jdbc;

    public ReservacionController(RutaDAO rutaDAO, GuiaDAO guiaDAO, SalidaDAO salidaDAO,
                                 ReservacionDAO reservacionDAO, PagoDAO pagoDAO, JdbcTemplate jdbc) {
        this.rutaDAO = rutaDAO;
        this.guiaDAO = guiaDAO;
        this.salidaDAO = salidaDAO;
        this.reservacionDAO = reservacionDAO;
        this.pagoDAO = pagoDAO;
        this.jdbc = jdbc;
    }

    @GetMapping("/ruta/{idRuta}/reservar")
    public String mostrarFormulario(@PathVariable int idRuta, HttpSession session, Model model) {
        if (session.getAttribute("usuario") == null) {
            return "redirect:/login";
        }

        Ruta ruta = rutaDAO.buscarPorId(idRuta);
        List<Guia> guias = guiaDAO.listarPorActividad(ruta.getIdActividad());

        model.addAttribute("ruta", ruta);
        model.addAttribute("guias", guias);
        model.addAttribute("cupoMaximo", ruta.getCupoMaximo());
        return "seleccionar-salida";
    }

    @PostMapping("/ruta/{idRuta}/reservar")
    public String procesarReservacion(
            @PathVariable int idRuta,
            @RequestParam int idGuia,
            @RequestParam String fecha,
            @RequestParam String hora,
            @RequestParam int numPersonas,
            @RequestParam int metodoPago,
            @RequestParam(required = false) String notas,
            HttpSession session,
            Model model) {

        Integer idCliente = (Integer) session.getAttribute("idPersona");
        if (idCliente == null) {
            return "redirect:/login";
        }

        try {
            LocalDate fechaSalida = LocalDate.parse(fecha);
            LocalTime horaSalida = LocalTime.parse(hora);

            // Validación: Guía ocupado ese día
            if (guiaDAO.tieneSalidaEseDia(idGuia, fechaSalida)) {
                model.addAttribute("error", "El guía seleccionado ya tiene un tour asignado ese día. Por favor elige otro guía.");
                Ruta ruta = rutaDAO.buscarPorId(idRuta);
                model.addAttribute("ruta", ruta);
                model.addAttribute("guias", guiaDAO.listarPorActividad(ruta.getIdActividad()));
                return "seleccionar-salida";
            }

            // 1. Crear la salida programada
            int idSalida = salidaDAO.crearSalida(idRuta, idGuia, fechaSalida, horaSalida);
            int disponibles = salidaDAO.obtenerDisponibilidad(idSalida);
            model.addAttribute("disponibles", disponibles);
            // 2. Obtener precio
            Ruta ruta = rutaDAO.buscarPorId(idRuta);
            double precioUnitario = ruta.getPrecioPorPersona();

            // 3. Verificar reglas de la base de datos
            Map<String, Object> resultado = reservacionDAO.puedeReservar(idCliente, idSalida, numPersonas);
            if (!(Boolean) resultado.get("permitido")) {
                model.addAttribute("error", resultado.get("motivo"));
                model.addAttribute("ruta", ruta);
                model.addAttribute("guias", guiaDAO.listarPorActividad(ruta.getIdActividad()));
                return "seleccionar-salida";
            }

            // 4. Crear reservación usando el PROCEDIMIENTO ALMACENADO
            jdbc.update("CALL turismo.sp_registrar_reservacion(?, ?, ?)", 
                        idCliente, idSalida, numPersonas);

            // Obtener el id de la reservación recién creada
            Integer idReservacion = jdbc.queryForObject(
                "SELECT id_reservacion FROM turismo.reservacion WHERE id_cliente = ? AND id_salida = ? ORDER BY id_reservacion DESC LIMIT 1",
                Integer.class, idCliente, idSalida);

            // 5. Registrar pago (usando el procedimiento)
            double total = precioUnitario * numPersonas;
            int idPago = pagoDAO.registrarPago(idReservacion, metodoPago, total);

            // 6. Confirmar reservación
            jdbc.update("UPDATE turismo.reservacion SET estado = 'confirmada' WHERE id_reservacion = ?", idReservacion);

            // 7. Datos del ticket
            session.setAttribute("ticket_referencia", pagoDAO.obtenerReferencia(idPago));
            session.setAttribute("ticket_total", total);
            session.setAttribute("ticket_personas", numPersonas);
            session.setAttribute("ticket_idReservacion", idReservacion);
            session.setAttribute("ticket_metodoPago", metodoPago);

            return "redirect:/ticket";

        } catch (Exception e) {
            model.addAttribute("error", "Error al crear la reservación: " + e.getMessage());
            Ruta ruta = rutaDAO.buscarPorId(idRuta);
            model.addAttribute("ruta", ruta);
            model.addAttribute("guias", guiaDAO.listarPorActividad(ruta.getIdActividad()));
            return "seleccionar-salida";
        }
    }
}
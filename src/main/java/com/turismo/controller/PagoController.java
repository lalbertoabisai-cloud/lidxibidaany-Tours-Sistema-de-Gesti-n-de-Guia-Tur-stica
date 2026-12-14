package com.turismo.controller;

import com.turismo.dao.PagoDAO;
import com.turismo.dao.ReservacionDAO;
import com.turismo.dao.RutaDAO;
import com.turismo.dao.SalidaDAO;
import com.turismo.model.Ruta;
import com.turismo.model.Salida;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
public class PagoController {

    private final ReservacionDAO reservacionDAO;
    private final PagoDAO pagoDAO;
    private final JdbcTemplate jdbc;

    public PagoController(ReservacionDAO reservacionDAO, PagoDAO pagoDAO, JdbcTemplate jdbc) {
        this.reservacionDAO = reservacionDAO;
        this.pagoDAO = pagoDAO;
        this.jdbc = jdbc;
    }

    @GetMapping("/reservar/{idSalida}")
    public String mostrarFormularioPago(@PathVariable int idSalida,
                                        HttpSession session,
                                        Model model) {
        if (session.getAttribute("usuario") == null) {
            return "redirect:/login";
        }

        // Obtenemos información de la salida + ruta para mostrar en el formulario
        String sql = """
            SELECT s.id_salida, r.nombre AS nombre_ruta, r.precio_por_persona,
                   s.fecha_salida, s.hora_salida
            FROM turismo.salida s
            JOIN turismo.ruta r ON r.id_ruta = s.id_ruta
            WHERE s.id_salida = ?
            """;

        Map<String, Object> info = jdbc.queryForMap(sql, idSalida);

        model.addAttribute("idSalida", idSalida);
        model.addAttribute("nombreRuta", info.get("nombre_ruta"));
        model.addAttribute("precio", info.get("precio_por_persona"));
        model.addAttribute("fecha", info.get("fecha_salida"));
        model.addAttribute("hora", info.get("hora_salida"));

        return "pago";
    }

    @PostMapping("/reservar")
public String procesarReservacion(
        @RequestParam int idSalida,
        @RequestParam int numPersonas,
        @RequestParam int metodoPago,
        @RequestParam(required = false) String notas,
        HttpSession session,
        Model model) {

    Integer idCliente = (Integer) session.getAttribute("idPersona");
    if (idCliente == null) {
        return "redirect:/login";
    }

    // 1. Verificar si puede reservar (usa la función de la base de datos)
    Map<String, Object> resultado = reservacionDAO.puedeReservar(idCliente, idSalida, numPersonas);
    boolean permitido = (Boolean) resultado.get("permitido");

    if (!permitido) {
        model.addAttribute("error", resultado.get("motivo"));
        return mostrarFormularioPago(idSalida, session, model);
    }

    // 2. Obtener el precio real de la ruta
    String sqlPrecio = """
        SELECT r.precio_por_persona
        FROM turismo.salida s
        JOIN turismo.ruta r ON r.id_ruta = s.id_ruta
        WHERE s.id_salida = ?
        """;
    Double precioUnitario = jdbc.queryForObject(sqlPrecio, Double.class, idSalida);

    // 3. Crear la reservación usando el procedimiento
    jdbc.update("CALL turismo.sp_registrar_reservacion(?, ?, ?)", 
                idCliente, idSalida, numPersonas);

    // Obtener el id de la reservación creada
    Integer idReservacion = jdbc.queryForObject(
        "SELECT id_reservacion FROM turismo.reservacion WHERE id_cliente = ? AND id_salida = ? ORDER BY id_reservacion DESC LIMIT 1",
        Integer.class, idCliente, idSalida);

    // 4. Registrar el pago (usa el procedimiento)
    double total = precioUnitario * numPersonas;
    int idPago = pagoDAO.registrarPago(idReservacion, metodoPago, total);

    // 5. Confirmar la reservación
    jdbc.update("UPDATE turismo.reservacion SET estado = 'confirmada' WHERE id_reservacion = ?", idReservacion);

    // 6. Obtener la referencia generada
    String referencia = pagoDAO.obtenerReferencia(idPago);

    // Guardamos los datos del ticket en sesión
    session.setAttribute("ticket_referencia", referencia);
    session.setAttribute("ticket_total", total);
    session.setAttribute("ticket_personas", numPersonas);
    session.setAttribute("ticket_idReservacion", idReservacion);
    session.setAttribute("ticket_metodoPago", metodoPago);

    return "redirect:/ticket";
}
}
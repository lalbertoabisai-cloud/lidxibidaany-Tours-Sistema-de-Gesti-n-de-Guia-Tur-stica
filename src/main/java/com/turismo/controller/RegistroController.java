package com.turismo.controller;

import com.turismo.dao.ClienteDAO;
import com.turismo.dao.PersonaDAO;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
public class RegistroController {

    private final PersonaDAO personaDAO;
    private final ClienteDAO clienteDAO;
    private final JdbcTemplate jdbc;

    public RegistroController(PersonaDAO personaDAO, ClienteDAO clienteDAO, JdbcTemplate jdbc) {
        this.personaDAO = personaDAO;
        this.clienteDAO = clienteDAO;
        this.jdbc = jdbc;
    }

    @GetMapping("/registro")
    public String mostrarRegistro() {
        return "registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(
            @RequestParam String nombre,
            @RequestParam String apellidoPat,
            @RequestParam(required = false) String apellidoMat,
            @RequestParam String correo,
            @RequestParam String telefono,
            @RequestParam String nombreUsuario,
            @RequestParam String password,
            @RequestParam String fechaNacimiento,
            @RequestParam(required = false) Double peso,
            @RequestParam(required = false) Double altura,
            @RequestParam(required = false) String contactoNombre,
            @RequestParam(required = false) String contactoTelefono,
            Model model) {

        if (personaDAO.existeUsuario(nombreUsuario)) {
            model.addAttribute("error", "El nombre de usuario ya existe");
            return "registro";
        }
        if (personaDAO.existeCorreo(correo)) {
            model.addAttribute("error", "El correo ya está registrado");
            return "registro";
        }

        try {
            // Llamar al procedimiento sp_crear_usuario_cliente

            jdbc.update("CALL turismo.sp_crear_usuario_cliente(?::varchar, ?::varchar, ?::varchar, ?::varchar, ?::varchar, ?::varchar, ?::varchar, ?::date)",
                    nombre,
                    apellidoPat,
                    (apellidoMat != null && !apellidoMat.isBlank()) ? apellidoMat.trim() : null,
                    correo,
                    telefono,
                    nombreUsuario,
                    password,
                    LocalDate.parse(fechaNacimiento));

            // Obtener el id de la persona recién creada
            Integer idPersona = jdbc.queryForObject(
                "SELECT id_persona FROM turismo.persona WHERE nombre_usuario = ?",
                Integer.class, nombreUsuario);

            // Guardar datos extra del cliente (peso, altura, contactos)
            jdbc.update("""
                UPDATE turismo.cliente 
                SET peso_kg = ?, 
                    altura_m = ?, 
                    contacto_emergencia_nombre = ?, 
                    contacto_emergencia_telefono = ?
                WHERE id_cliente = ?
                """,
                peso,
                altura,
                contactoNombre,
                contactoTelefono,
                idPersona);

            model.addAttribute("exito", "Cuenta creada correctamente. Ya puedes iniciar sesión.");
            return "login";

        } catch (Exception e) {
            model.addAttribute("error", "Error al crear la cuenta: " + e.getMessage());
            return "registro";
        }
    }
}
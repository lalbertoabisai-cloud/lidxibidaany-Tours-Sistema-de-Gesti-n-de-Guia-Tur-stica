package com.turismo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TurismoApp {
    public static void main(String[] args) {
        SpringApplication.run(TurismoApp.class, args);
        System.out.println("========================================");
        System.out.println("  Turismo Recorridos corriendo en:");
        System.out.println("  http://localhost:8080");
        System.out.println("========================================");
    }
}
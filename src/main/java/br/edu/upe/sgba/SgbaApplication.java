package br.edu.upe.sgba;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SgbaApplication {
    /** Ponto de entrada: inicia o contexto do Spring Boot e sobe a API do SGBA. */
    public static void main(String[] args) {
        SpringApplication.run(SgbaApplication.class, args);
    }
}

package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Enquanto não há frontend, o endereço raiz leva à documentação interativa da API. */
@Hidden
@Controller
public class RaizController {

    @GetMapping("/")
    public String raiz() {
        return "redirect:/swagger-ui.html";
    }
}

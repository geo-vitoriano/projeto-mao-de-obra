package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.regiao.RegiaoService;
import br.com.maodeobra.dto.regiao.RegiaoResponse;
import br.com.maodeobra.mapper.RegiaoMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Regiões ativas, para o formulário de cotação (spec 002). Exige login. */
@Tag(name = "03. Regiões")
@RestController
@RequestMapping("/api/regioes")
public class RegiaoController {

    private final RegiaoService regiaoService;
    private final RegiaoMapper regiaoMapper;

    public RegiaoController(RegiaoService regiaoService, RegiaoMapper regiaoMapper) {
        this.regiaoService = regiaoService;
        this.regiaoMapper = regiaoMapper;
    }

    @GetMapping
    public List<RegiaoResponse> listarAtivas() {
        return regiaoService.listarAtivas().stream().map(regiaoMapper::toResponse).toList();
    }
}

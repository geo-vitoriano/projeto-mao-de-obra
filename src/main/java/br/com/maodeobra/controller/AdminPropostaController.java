package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.proposta.PropostaService;
import br.com.maodeobra.dto.proposta.PropostaAdminResponse;
import br.com.maodeobra.dto.proposta.PropostaRequest;
import br.com.maodeobra.mapper.PropostaMapper;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Correção e retirada de propostas pelo ADMIN (RF-004-03). */
@Tag(name = "09. Admin - Correção de propostas")
@RestController
@RequestMapping("/api/admin/propostas")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPropostaController {

    private final PropostaService propostaService;
    private final PropostaMapper propostaMapper;

    public AdminPropostaController(PropostaService propostaService, PropostaMapper propostaMapper) {
        this.propostaService = propostaService;
        this.propostaMapper = propostaMapper;
    }

    @PutMapping("/{id}")
    public PropostaAdminResponse editar(@PathVariable Long id, @Valid @RequestBody PropostaRequest request) {
        return propostaMapper.toAdminResponse(propostaService.editar(id, propostaMapper.toDados(request)));
    }

    /** Retira a proposta: ela sai do ranking e fica no histórico (situação RETIRADA). */
    @DeleteMapping("/{id}")
    public PropostaAdminResponse retirar(@PathVariable Long id) {
        return propostaMapper.toAdminResponse(propostaService.retirar(id));
    }
}

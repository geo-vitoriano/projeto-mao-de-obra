package br.com.maodeobra.mapper;

import br.com.maodeobra.business.empresa.DadosEmpresa;
import br.com.maodeobra.business.empresa.FiltroEmpresas;
import br.com.maodeobra.dto.empresa.ContatoEmpresaResponse;
import br.com.maodeobra.dto.empresa.EmpresaRequest;
import br.com.maodeobra.dto.empresa.EmpresaResponse;
import br.com.maodeobra.dto.empresa.EmpresaResumoResponse;
import br.com.maodeobra.dto.empresa.FiltroEmpresasRequest;
import br.com.maodeobra.entity.Empresa;
import org.springframework.stereotype.Component;

/** Empresas (spec 002) e a forma como o cliente as vê (RN-006-06). */
@Component
public class EmpresaMapper {

    private final RegiaoMapper regiaoMapper;

    public EmpresaMapper(RegiaoMapper regiaoMapper) {
        this.regiaoMapper = regiaoMapper;
    }

    public DadosEmpresa toDados(EmpresaRequest request) {
        return new DadosEmpresa(
                request.razaoSocial(),
                request.nomeFantasia(),
                request.cnpj(),
                request.email(),
                request.telefone(),
                request.regiaoIds());
    }

    public FiltroEmpresas toFiltro(FiltroEmpresasRequest request) {
        return request == null
                ? FiltroEmpresas.semFiltro()
                : new FiltroEmpresas(request.regiaoId(), request.ativa(), request.termo());
    }

    /** Visão completa, só para o ADMIN. A empresa deve vir com as regiões carregadas. */
    public EmpresaResponse toResponse(Empresa empresa) {
        return new EmpresaResponse(
                empresa.getId(),
                empresa.getRazaoSocial(),
                empresa.getNomeFantasia(),
                empresa.getCnpj(),
                empresa.getEmail(),
                empresa.getTelefone(),
                empresa.isAtiva(),
                regiaoMapper.toResponse(empresa.getRegioes()));
    }

    /** O que o cliente vê antes de escolher: sem contatos. */
    public EmpresaResumoResponse toResumo(Empresa empresa) {
        return new EmpresaResumoResponse(empresa.getId(), empresa.getNomeFantasia());
    }

    /** Contatos, liberados ao cliente só depois da escolha. */
    public ContatoEmpresaResponse toContato(Empresa empresa) {
        return new ContatoEmpresaResponse(empresa.getEmail(), empresa.getTelefone());
    }
}

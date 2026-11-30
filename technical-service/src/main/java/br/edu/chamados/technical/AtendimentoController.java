package br.edu.chamados.technical;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/chamados/tecnico")
class AtendimentoController {
    record Atualizacao(
            ChamadoTecnico.TipoConexao tipoConexao,
            Integer velocidadeContratada,
            Integer velocidadeInformada,
            Boolean possuiSinal,
            String enderecoInstalacao,
            Boolean necessitaVisita) {}

    private final Chamados chamados;

    AtendimentoController(Chamados chamados) {
        this.chamados = chamados;
    }

    @GetMapping
    List<ChamadoTecnico> listar() {
        return chamados.findAll();
    }

    @GetMapping("/{id}")
    ChamadoTecnico consultar(@PathVariable long id) {
        return chamados.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PutMapping("/{id}")
    @Transactional
    public ChamadoTecnico atualizar(@PathVariable long id, @RequestBody Atualizacao dados) {
        var chamado = consultar(id);
        chamado.tipoConexao = dados.tipoConexao();
        chamado.velocidadeContratada = dados.velocidadeContratada();
        chamado.velocidadeInformada = dados.velocidadeInformada();
        chamado.possuiSinal = dados.possuiSinal();
        chamado.enderecoInstalacao = dados.enderecoInstalacao();
        chamado.necessitaVisita = dados.necessitaVisita();
        return chamado;
    }
}

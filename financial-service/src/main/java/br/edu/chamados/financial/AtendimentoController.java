package br.edu.chamados.financial;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/chamados/financeiro")
class AtendimentoController {
    record Atualizacao(
            String numeroFatura,
            BigDecimal valorFatura,
            LocalDate dataVencimento,
            LocalDate dataPagamento,
            ChamadoFinanceiro.FormaPagamento formaPagamento) {}

    private final Chamados chamados;

    AtendimentoController(Chamados chamados) {
        this.chamados = chamados;
    }

    @GetMapping
    List<ChamadoFinanceiro> listar() {
        return chamados.findAll();
    }

    @GetMapping("/{id}")
    ChamadoFinanceiro consultar(@PathVariable long id) {
        return chamados.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PutMapping("/{id}")
    @Transactional
    public ChamadoFinanceiro atualizar(@PathVariable long id, @RequestBody Atualizacao dados) {
        var chamado = consultar(id);
        chamado.numeroFatura = dados.numeroFatura();
        chamado.valorFatura = dados.valorFatura();
        chamado.dataVencimento = dados.dataVencimento();
        chamado.dataPagamento = dados.dataPagamento();
        chamado.formaPagamento = dados.formaPagamento();
        return chamado;
    }
}

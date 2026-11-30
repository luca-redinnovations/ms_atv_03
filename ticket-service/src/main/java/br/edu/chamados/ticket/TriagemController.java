package br.edu.chamados.ticket;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/chamados")
class TriagemController {
    record Abertura(String nomeCliente, String email, String telefone,
                    Chamado.Categoria categoria, String descricao) {}
    record Evento(LocalDateTime dataHora, String descricao) {}

    private final Chamados chamados;

    TriagemController(Chamados chamados) {
        this.chamados = chamados;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Chamado abrir(@RequestBody Abertura pedido) {
        if (pedido.categoria() == null || pedido.nomeCliente() == null || pedido.nomeCliente().isBlank()
                || pedido.descricao() == null || pedido.descricao().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe categoria, nomeCliente e descricao");
        }
        Chamado chamado = new Chamado();
        chamado.nomeCliente = pedido.nomeCliente();
        chamado.email = pedido.email();
        chamado.telefone = pedido.telefone();
        chamado.categoria = pedido.categoria();
        chamado.descricao = pedido.descricao();
        chamado.status = Chamado.Status.ABERTO;
        chamado.dataAbertura = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        return chamados.save(chamado);
    }

    @GetMapping
    List<Chamado> listar() {
        return chamados.findAll();
    }

    @GetMapping("/{id}")
    Chamado consultar(@PathVariable long id) {
        return chamados.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/{id}/historico")
    List<Evento> historico(@PathVariable long id) {
        Chamado chamado = consultar(id);
        List<Evento> eventos = new ArrayList<>();
        eventos.add(new Evento(chamado.dataAbertura, "Chamado aberto"));
        if (chamado.dataEncaminhamento != null) {
            eventos.add(new Evento(chamado.dataEncaminhamento, "Encaminhado para " + chamado.categoria.topico));
        }
        return eventos;
    }
}

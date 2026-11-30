package br.edu.chamados.technical;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class Recebimento {
    record Mensagem(long id, String nomeCliente, String descricao) {}

    private final Chamados chamados;
    private final ObjectMapper json;

    Recebimento(Chamados chamados, ObjectMapper json) {
        this.chamados = chamados;
        this.json = json;
    }

    @Transactional
    @KafkaListener(topics = "chamado-tecnico")
    public void receber(String conteudo) throws JsonProcessingException {
        Mensagem mensagem = json.readValue(conteudo, Mensagem.class);
        if (chamados.existsById(mensagem.id())) {
            return;
        }
        var chamado = new ChamadoTecnico();
        chamado.id = mensagem.id();
        chamado.nomeCliente = mensagem.nomeCliente();
        chamado.descricao = mensagem.descricao();
        chamados.save(chamado);
    }
}

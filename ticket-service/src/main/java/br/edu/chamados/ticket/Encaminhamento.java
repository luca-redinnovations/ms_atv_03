package br.edu.chamados.ticket;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class Encaminhamento {
    record Mensagem(long id, String nomeCliente, String descricao) {}

    private final Chamados chamados;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    Encaminhamento(Chamados chamados, KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.chamados = chamados;
        this.kafka = kafka;
        this.json = json;
    }

    @Bean
    NewTopic topicoTecnico() {
        return TopicBuilder.name(Chamado.Categoria.TECNICO.topico).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic topicoFinanceiro() {
        return TopicBuilder.name(Chamado.Categoria.FINANCEIRO.topico).partitions(1).replicas(1).build();
    }

    @Scheduled(fixedDelay = 1000)
    void publicarPendentes() throws Exception {
        for (Chamado chamado : chamados.findTop50ByDataEncaminhamentoIsNullOrderByIdAsc()) {
            var mensagem = new Mensagem(chamado.id, chamado.nomeCliente, chamado.descricao);
            kafka.send(chamado.categoria.topico, chamado.id.toString(), json.writeValueAsString(mensagem)).get();
            chamado.dataEncaminhamento = LocalDateTime.now();
            chamados.save(chamado);
        }
    }
}

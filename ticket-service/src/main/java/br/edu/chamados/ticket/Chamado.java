package br.edu.chamados.ticket;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Chamado {
    public enum Categoria {
        TECNICO("chamado-tecnico"), FINANCEIRO("chamado-financeiro");

        final String topico;
        Categoria(String topico) {
            this.topico = topico;
        }
    }

    public enum Status { ABERTO, FECHADO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String nomeCliente;
    public String email;
    public String telefone;
    @Enumerated(EnumType.STRING)
    public Categoria categoria;
    @Lob
    public String descricao;
    @Enumerated(EnumType.STRING)
    public Status status;
    public LocalDateTime dataAbertura;
    @JsonIgnore
    public LocalDateTime dataEncaminhamento;
}

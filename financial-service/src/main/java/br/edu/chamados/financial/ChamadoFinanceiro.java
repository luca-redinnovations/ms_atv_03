package br.edu.chamados.financial;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class ChamadoFinanceiro {
    public enum FormaPagamento { PIX, BOLETO, CARTAO }

    @Id
    public Long id;
    public String nomeCliente;
    @Lob
    public String descricao;
    public String numeroFatura;
    public BigDecimal valorFatura;
    public LocalDate dataVencimento;
    public LocalDate dataPagamento;
    @Enumerated(EnumType.STRING)
    public FormaPagamento formaPagamento;
}

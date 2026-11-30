package br.edu.chamados.technical;

import jakarta.persistence.*;

@Entity
public class ChamadoTecnico {
    public enum TipoConexao { FIBRA, RADIO, CABO }

    @Id
    public Long id;
    public String nomeCliente;
    @Lob
    public String descricao;
    @Enumerated(EnumType.STRING)
    public TipoConexao tipoConexao;
    public Integer velocidadeContratada;
    public Integer velocidadeInformada;
    public Boolean possuiSinal;
    public String enderecoInstalacao;
    public Boolean necessitaVisita;
}

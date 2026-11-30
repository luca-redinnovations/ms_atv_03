package br.edu.chamados.ticket;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface Chamados extends JpaRepository<Chamado, Long> {
    List<Chamado> findTop50ByDataEncaminhamentoIsNullOrderByIdAsc();
}

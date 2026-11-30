package br.edu.chamados.financial;

import org.springframework.data.jpa.repository.JpaRepository;

interface Chamados extends JpaRepository<ChamadoFinanceiro, Long> {}

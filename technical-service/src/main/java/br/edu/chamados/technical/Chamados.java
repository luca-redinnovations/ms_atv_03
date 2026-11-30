package br.edu.chamados.technical;

import org.springframework.data.jpa.repository.JpaRepository;

interface Chamados extends JpaRepository<ChamadoTecnico, Long> {}

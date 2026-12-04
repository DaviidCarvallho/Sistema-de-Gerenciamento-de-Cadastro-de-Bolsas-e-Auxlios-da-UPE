package br.edu.upe.sgba.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.Aluno;

public interface AlunoRepository extends JpaRepository<Aluno, Long> {
    /** Verifica se já existe aluno com este CPF. */
    boolean existsByCpf(String cpf);
    /** Verifica se já existe aluno com esta matrícula. */
    boolean existsByMatricula(String matricula);
    /** Verifica se outro aluno (de id diferente) já usa este CPF — usado na atualização. */
    boolean existsByCpfAndIdNot(String cpf, Long id);
    /** Verifica se outro aluno (de id diferente) já usa esta matrícula — usado na atualização. */
    boolean existsByMatriculaAndIdNot(String matricula, Long id);
}
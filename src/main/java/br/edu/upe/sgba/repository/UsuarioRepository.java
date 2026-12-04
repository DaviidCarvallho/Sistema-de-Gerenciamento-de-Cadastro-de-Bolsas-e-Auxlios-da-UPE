package br.edu.upe.sgba.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    /** Busca o usuário pelo e-mail (usado no login). */
    Optional<Usuario> findByEmail(String email);
    /** Verifica se já existe usuário com este e-mail. */
    boolean existsByEmail(String email);
    /** Verifica se outro usuário já usa este e-mail — usado na atualização. */
    boolean existsByEmailAndIdNot(String email, Long id);
    /** Lista os usuários de uma função (ALUNO, PROFESSOR ou GERENCIADOR). */
    List<Usuario> findByFuncao(FuncaoUsuario funcao);
    /** Verifica se o usuário existe e tem a função informada. */
    boolean existsByIdAndFuncao(Long id, FuncaoUsuario funcao); // RN10 (orientador professor)
}
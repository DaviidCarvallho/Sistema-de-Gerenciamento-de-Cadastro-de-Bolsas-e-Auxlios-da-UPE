package br.edu.upe.sgba.config.security;

import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import lombok.Getter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import java.util.List;

@Getter

public class SgbaUserPrincipal extends User{

    private final Long id;
    private final String nome;
    private final String email;
    private final FuncaoUsuario funcao;

    /**
     * Constrói o usuário autenticado a partir da entidade: e-mail, hash da senha e papel (ROLE_ALUNO/PROFESSOR/GERENCIADOR), guardando também id, nome e função.
     */
    public SgbaUserPrincipal(Usuario usuario) {
        super(usuario.getEmail(),
                usuario.getSenhaHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getFuncao().name())));
        this.id = usuario.getId();
        this.nome = usuario.getNome();
        this.email = usuario.getEmail();
        this.funcao = usuario.getFuncao();
    }
}

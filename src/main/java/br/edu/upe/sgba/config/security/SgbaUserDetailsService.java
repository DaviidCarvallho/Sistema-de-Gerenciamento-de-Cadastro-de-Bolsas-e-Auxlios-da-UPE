package br.edu.upe.sgba.config.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;

/**
 * Carrega o usuário pelo e-mail e traduz a função em authority:
 * {@code FuncaoUsuario.ALUNO} → {@code ROLE_ALUNO} (idem PROFESSOR e GERENCIADOR).
 */
@Service
@RequiredArgsConstructor
public class SgbaUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByEmail(email == null ? "" : email.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
        return User.withUsername(u.getEmail())
                .password(u.getSenhaHash())
                .authorities(new SimpleGrantedAuthority("ROLE_" + u.getFuncao().name()))
                .build();
    }
}

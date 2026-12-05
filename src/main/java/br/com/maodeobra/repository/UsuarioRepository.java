package br.com.maodeobra.repository;

import br.com.maodeobra.entity.Usuario;
import br.com.maodeobra.entity.enums.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** O e-mail deve chegar já normalizado (minúsculas, sem espaços). */
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPerfil(Perfil perfil);
}

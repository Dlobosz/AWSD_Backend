package cl.awsdcraft.backend.repositorio;

import cl.awsdcraft.backend.dominio.RefreshToken;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepositorio extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByToken(String token);

    List<RefreshToken> findByUsuarioId(Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);
}

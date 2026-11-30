package br.edu.ifce.eventif.config;

import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.model.enums.TipoAtividade;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final PerfilRepository perfilRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(PerfilRepository perfilRepository,
                           UsuarioRepository usuarioRepository,
                           CategoriaRepository categoriaRepository,
                           EventoRepository eventoRepository,
                           PasswordEncoder passwordEncoder) {
        this.perfilRepository = perfilRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Perfil perfilAdmin = criarPerfilSeNaoExistir("ROLE_ADMIN");
        Perfil perfilOrganizador = criarPerfilSeNaoExistir("ROLE_ORGANIZADOR");
        Perfil perfilParticipante = criarPerfilSeNaoExistir("ROLE_PARTICIPANTE");

        criarUsuarioSeNaoExistir("Administrador EventIF", "admin@eventif.edu.br", perfilAdmin);
        criarUsuarioSeNaoExistir("Prof. Organizador", "organizador@eventif.edu.br", perfilOrganizador);
        criarUsuarioSeNaoExistir("Aluno Participante", "participante@eventif.edu.br", perfilParticipante);

        if (categoriaRepository.count() == 0 && eventoRepository.count() == 0) {
            Categoria catTecnologia = categoriaRepository.save(new Categoria("Tecnologia e Computação"));
            Categoria catGestao = categoriaRepository.save(new Categoria("Gestão e Inovação"));

            Usuario organizador = usuarioRepository.findByEmail("organizador@eventif.edu.br")
                    .orElseThrow();

            LocalDateTime agora = LocalDateTime.now().withSecond(0).withNano(0);

            Evento evento1 = new Evento(
                    "Semana de Tecnologia IFCE",
                    "Evento acadêmico voltado para desenvolvimento de software, inteligência artificial e infraestrutura em nuvem.",
                    "Auditório Central - Campus Fortaleza",
                    agora.plusDays(10).withHour(8).withMinute(0),
                    agora.plusDays(12).withHour(18).withMinute(0),
                    catTecnologia,
                    organizador
            );
            evento1.setStatus(StatusEvento.PUBLICADO);

            evento1.getAtividades().add(new Atividade(
                    "Abertura: Tendências em IA Generativa",
                    TipoAtividade.PALESTRA,
                    "Profa. Dra. Mariana Costa",
                    agora.plusDays(10).withHour(9).withMinute(0),
                    agora.plusDays(10).withHour(11).withMinute(0),
                    2,
                    50,
                    evento1
            ));
            evento1.getAtividades().add(new Atividade(
                    "Minicurso de Spring Boot na Prática",
                    TipoAtividade.MINICURSO,
                    "Prof. Lucas Almeida",
                    agora.plusDays(11).withHour(14).withMinute(0),
                    agora.plusDays(11).withHour(18).withMinute(0),
                    4,
                    20,
                    evento1
            ));

            Evento evento2 = new Evento(
                    "Jornada de Inovação e Empreendedorismo",
                    "Encontros, oficinas e palestras sobre criação de startups, modelos de negócios e gestão ágil.",
                    "Bloco Didático - Sala 104",
                    agora.plusDays(20).withHour(8).withMinute(0),
                    agora.plusDays(21).withHour(18).withMinute(0),
                    catGestao,
                    organizador
            );
            evento2.setStatus(StatusEvento.PUBLICADO);

            evento2.getAtividades().add(new Atividade(
                    "Do Campus ao Mercado: Startups Acadêmicas",
                    TipoAtividade.PALESTRA,
                    "Esp. Rafael Mendes",
                    agora.plusDays(20).withHour(10).withMinute(0),
                    agora.plusDays(20).withHour(12).withMinute(0),
                    2,
                    40,
                    evento2
            ));
            evento2.getAtividades().add(new Atividade(
                    "Oficina de Modelagem com Lean Canvas",
                    TipoAtividade.OFICINA,
                    "Profa. Camila Ferreira",
                    agora.plusDays(21).withHour(14).withMinute(0),
                    agora.plusDays(21).withHour(17).withMinute(0),
                    3,
                    15,
                    evento2
            ));

            eventoRepository.save(evento1);
            eventoRepository.save(evento2);
        }
    }

    private Perfil criarPerfilSeNaoExistir(String nome) {
        return perfilRepository.findByNome(nome)
                .orElseGet(() -> perfilRepository.save(new Perfil(nome)));
    }

    private void criarUsuarioSeNaoExistir(String nome, String email, Perfil perfil) {
        if (!usuarioRepository.existsByEmail(email)) {
            Usuario usuario = new Usuario(nome, email, passwordEncoder.encode("123456"));
            usuario.setAtivo(true);
            usuario.getPerfis().add(perfil);
            usuarioRepository.save(usuario);
        }
    }
}

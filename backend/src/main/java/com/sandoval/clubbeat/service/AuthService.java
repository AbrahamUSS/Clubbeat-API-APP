package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.LoginRequest;
import com.sandoval.clubbeat.dto.MembresiaDto;
import com.sandoval.clubbeat.dto.PerfilResponse;
import com.sandoval.clubbeat.dto.RegistroRequest;
import com.sandoval.clubbeat.dto.SesionResponse;
import com.sandoval.clubbeat.dto.UsuarioDto;
import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.UsuarioRepository;
import com.sandoval.clubbeat.security.JwtService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final int CONTRASENA_MINIMA = 8;
    private static final int CONTRASENA_MAXIMA = 128;
    private static final Pattern CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UsuarioRepository usuarios;
    private final MembresiaRepository membresias;
    private final PasswordEncoder hasher;
    private final JwtService jwtService;
    private final String hashSenuelo;

    public AuthService(UsuarioRepository usuarios, MembresiaRepository membresias,
            PasswordEncoder hasher, JwtService jwtService) {
        this.usuarios = usuarios;
        this.membresias = membresias;
        this.hasher = hasher;
        this.jwtService = jwtService;
        this.hashSenuelo = hasher.encode("clubbeat_senuelo_inexistente");
    }

    @Transactional
    public SesionResponse registrar(RegistroRequest peticion) {
        String nombre = normalizarNombre(peticion == null ? null : peticion.nombre());
        String correo = normalizarCorreo(peticion == null ? null : peticion.correo());
        String contrasena = peticion == null || peticion.contrasena() == null
                ? ""
                : peticion.contrasena();

        validarNombre(nombre);
        validarCorreo(correo);
        validarContrasena(contrasena);

        if (usuarios.existsByCorreo(correo)) {
            throw ApiException.conflicto("correo_duplicado", "Ese correo ya tiene una cuenta.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
        usuario.setHashContrasena(hasher.encode(contrasena));
        usuario.setEsAdministradorGeneral(false);
        usuario.setActivo(true);
        usuario.setFechaRegistro(Instant.now());

        try {
            usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflicto("correo_duplicado", "Ese correo ya tiene una cuenta.");
        }

        return crearSesion(usuario);
    }

    @Transactional(readOnly = true)
    public SesionResponse login(LoginRequest peticion) {
        String correo = normalizarCorreo(peticion == null ? null : peticion.correo());
        String contrasena = peticion == null || peticion.contrasena() == null
                ? ""
                : peticion.contrasena();

        if (correo.isEmpty() || contrasena.isEmpty()) {
            throw ApiException.noAutorizado("Correo o contraseña incorrectos.");
        }

        Usuario usuario = usuarios.findByCorreo(correo).orElse(null);
        if (usuario == null) {
            // Verificación descartable: iguala el tiempo aunque el correo no exista.
            hasher.matches(contrasena, hashSenuelo);
            throw ApiException.noAutorizado("Correo o contraseña incorrectos.");
        }

        if (!usuario.isActivo()) {
            throw ApiException.prohibido("La cuenta está desactivada.");
        }

        if (!hasher.matches(contrasena, usuario.getHashContrasena())) {
            throw ApiException.noAutorizado("Correo o contraseña incorrectos.");
        }

        return crearSesion(usuario);
    }

    @Transactional(readOnly = true)
    public PerfilResponse perfil(int idUsuario) {
        Usuario usuario = usuarios.findById(idUsuario)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> ApiException.noAutorizado("La cuenta ya no está disponible."));

        List<MembresiaDto> membresiasDto = cargarMembresias(idUsuario);
        return new PerfilResponse(mapear(usuario, membresiasDto), usuario.isActivo(),
                usuario.getFechaRegistro());
    }

    private SesionResponse crearSesion(Usuario usuario) {
        List<MembresiaDto> membresiasDto = cargarMembresias(usuario.getIdUsuario());
        JwtService.TokenJwt token = jwtService.crear(usuario, membresiasDto);
        return new SesionResponse(token.token(), token.expira(), mapear(usuario, membresiasDto));
    }

    private List<MembresiaDto> cargarMembresias(int idUsuario) {
        return membresias
                .findByUsuario_IdUsuarioAndActivaTrueAndDiscoteca_ActivaTrueOrderByDiscoteca_NombreAsc(
                        idUsuario)
                .stream()
                .map(AuthService::mapearMembresia)
                .toList();
    }

    private static MembresiaDto mapearMembresia(Membresia membresia) {
        return new MembresiaDto(
                membresia.getIdMembresia(),
                membresia.getDiscoteca().getIdDiscoteca(),
                membresia.getDiscoteca().getNombre(),
                membresia.getRol().name());
    }

    private static UsuarioDto mapear(Usuario usuario, List<MembresiaDto> membresiasDto) {
        return new UsuarioDto(
                usuario.getIdUsuario(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.isEsAdministradorGeneral(),
                membresiasDto);
    }

    private static String normalizarNombre(String nombre) {
        return nombre == null ? "" : nombre.trim();
    }

    private static String normalizarCorreo(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
    }

    private static void validarNombre(String nombre) {
        if (nombre.isEmpty() || nombre.length() > 120) {
            throw ApiException.solicitudInvalida("nombre_invalido",
                    "El nombre es obligatorio y no puede superar 120 caracteres.");
        }
    }

    private static void validarCorreo(String correo) {
        if (correo.isEmpty() || !CORREO.matcher(correo).matches() || correo.length() > 254) {
            throw ApiException.solicitudInvalida("correo_invalido", "El correo no es válido.");
        }
    }

    private static void validarContrasena(String contrasena) {
        if (contrasena.length() < CONTRASENA_MINIMA) {
            throw ApiException.solicitudInvalida("contrasena_corta",
                    "La contraseña debe tener al menos " + CONTRASENA_MINIMA + " caracteres.");
        }
        if (contrasena.length() > CONTRASENA_MAXIMA) {
            throw ApiException.solicitudInvalida("contrasena_larga",
                    "La contraseña no puede superar " + CONTRASENA_MAXIMA + " caracteres.");
        }
        boolean tieneLetra = contrasena.chars().anyMatch(Character::isLetter);
        boolean tieneDigito = contrasena.chars().anyMatch(Character::isDigit);
        if (!tieneLetra || !tieneDigito) {
            throw ApiException.solicitudInvalida("contrasena_debil",
                    "La contraseña debe incluir al menos una letra y un número.");
        }
    }
}

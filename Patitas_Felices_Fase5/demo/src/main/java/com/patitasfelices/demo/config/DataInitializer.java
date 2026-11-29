package com.patitasfelices.demo.config;

import com.patitasfelices.demo.model.Categoria;
import com.patitasfelices.demo.model.Raza;
import com.patitasfelices.demo.model.Rol;
import com.patitasfelices.demo.model.Usuario;
import com.patitasfelices.demo.repository.CategoriaRepository;
import com.patitasfelices.demo.repository.RazaRepository;
import com.patitasfelices.demo.repository.RolRepository;
import com.patitasfelices.demo.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(2)
public class DataInitializer implements CommandLineRunner {

    private static final List<String> RAZAS_BASE = List.of(
            "Mestizo", "Labrador", "Golden Retriever", "Pastor Alemán", "Beagle", "Poodle",
            "Bulldog", "Chihuahua", "Schnauzer", "Siamés", "Persa", "Angora");

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final RazaRepository razaRepository;
    private final PasswordEncoder passwordEncoder;
    private final String passwordAdminInicial;

    public DataInitializer(RolRepository rolRepository, UsuarioRepository usuarioRepository,
            CategoriaRepository categoriaRepository, RazaRepository razaRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.password:}") String passwordAdminInicial) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.razaRepository = razaRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordAdminInicial = passwordAdminInicial;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Rol admin = rolRepository.findByNombreIgnoreCase("Administrador")
                .orElseGet(() -> rolRepository.save(new Rol("Administrador")));
        rolRepository.findByNombreIgnoreCase("Adoptante")
                .orElseGet(() -> rolRepository.save(new Rol("Adoptante")));

        if (usuarioRepository.findByEmailIgnoreCase("admin@patitas.com").isEmpty()) {
            if (com.patitasfelices.demo.validation.PoliticaPassword
                    .validar(passwordAdminInicial) != null) {
                throw new IllegalStateException(
                    "Configura ADMIN_PASSWORD con una contraseña válida.");
            }
            Usuario u = new Usuario();
            u.setNombre("Administrador General");
            u.setEmail("admin@patitas.com");
            u.setPassword(passwordEncoder.encode(passwordAdminInicial));
            u.setRol(admin);
            usuarioRepository.save(u);
        }

        if (categoriaRepository.count() == 0) {
            categoriaRepository.save(new Categoria(null, "Cachorros", "Mascotas menores a 6 meses"));
            categoriaRepository.save(new Categoria(null, "Adolescente", "Mascotas entre los 6 meses a 2 años"));
            categoriaRepository.save(new Categoria(null, "Adulto", "Mascotas entre los 2 a 7 años"));
        }

        for (String nombre : RAZAS_BASE) {
            if (razaRepository.findByNombreIgnoreCase(nombre).isEmpty()) {
                razaRepository.save(new Raza(nombre));
            }
        }
    }
}

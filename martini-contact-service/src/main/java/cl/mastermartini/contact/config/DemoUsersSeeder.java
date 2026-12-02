package cl.mastermartini.contact.config;

import cl.mastermartini.contact.model.UserAccount;
import cl.mastermartini.contact.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "martini.seed-demo-users", havingValue = "true")
public class DemoUsersSeeder implements CommandLineRunner {
    private final UserAccountRepository repository;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    public DemoUsersSeeder(UserAccountRepository repository) { this.repository = repository; }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;
        save("Chef Demo", "chef@demo.cl", "Chef1234", "CHEF", "+56 9 1111 1111", "", "", "", "");
        save("Marketing Demo", "mkt@demo.cl", "Mkt12345", "MARKETING", "+56 9 2222 2222", "", "", "", "");
        save("Cliente Demo", "cliente@demo.cl", "Cliente123", "CLIENT", "+56 9 3333 3333", "12.345.678-5", "Panadería", "Pequeño", "");
        save("Ana Pastelera", "ana@demo.cl", "Cliente123", "CLIENT", "+56 9 4444 4444", "12.345.678-5", "Pastelería", "Mediano",
                "0:Videos técnicos|1:Chocolatería;Pastelería de vitrina|2:Intermedio|3:Cada semana|4:WhatsApp");
        save("Luis Heladero", "luis@demo.cl", "Cliente123", "CLIENT", "+56 9 5555 5555", "12.345.678-5", "Heladería", "Micro",
                "0:Recetas simples|1:Heladería|2:Estoy comenzando|3:Una vez al mes|4:Correo electrónico");
        save("Rosa Panadera", "rosa@demo.cl", "Cliente123", "CLIENT", "+56 9 6666 6666", "12.345.678-5", "Panadería", "Micro",
                "0:Cursos de especialidad|1:Bollería;Masas de hoja;Empanadas|2:Profesional|3:Cada 15 días|4:Llamada telefónica");
    }

    private void save(String name, String email, String pass, String role, String phone,
                      String rut, String bt, String bs, String quiz) {
        UserAccount u = new UserAccount(name, email, encoder.encode(pass), role, phone, rut, bt, bs);
        u.setQuizAnswers(quiz);
        repository.save(u);
    }
}
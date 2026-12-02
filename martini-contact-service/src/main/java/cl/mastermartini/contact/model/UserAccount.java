package cl.mastermartini.contact.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
public class UserAccount {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 80)  private String name;
    @Column(nullable = false, length = 120) private String email;          // stored lowercase
    @Column(nullable = false, length = 100) private String passwordHash;   // BCrypt, never leaves the server
    @Column(nullable = false, length = 20)  private String role;           // CLIENT | CHEF | MARKETING
    @Column(nullable = false, length = 30)  private String phone;
    @Column(nullable = false, length = 15)  private String rut = "";
    @Column(nullable = false, length = 60)  private String businessType = "";
    @Column(nullable = false, length = 30)  private String businessSize = "";
    @Column(nullable = false, length = 2000) private String quizAnswers = "";
    @Column(nullable = false) private Instant createdAt = Instant.now();

    protected UserAccount() { }
    public UserAccount(String name, String email, String passwordHash, String role, String phone,
                       String rut, String businessType, String businessSize) {
        this.name = name; this.email = email; this.passwordHash = passwordHash; this.role = role;
        this.phone = phone; this.rut = rut; this.businessType = businessType; this.businessSize = businessSize;
    }
    public Long getId() { return id; }          public String getName() { return name; }
    public String getEmail() { return email; }  public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }    public String getPhone() { return phone; }
    public String getRut() { return rut; }      public String getBusinessType() { return businessType; }
    public String getBusinessSize() { return businessSize; }
    public String getQuizAnswers() { return quizAnswers; }
    public void setQuizAnswers(String q) { this.quizAnswers = q; }
    public Instant getCreatedAt() { return createdAt; }
}
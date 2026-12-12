package pl.warstwa.api.domain.employee;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.SoftDeletableEntity;

@Entity
@Table(name = "employees")
public class Employee extends SoftDeletableEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String username;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean active = true;

    protected Employee() {
    }

    public Employee(String username, String passwordHash, String fullName, Role role) {
        if (username == null || !username.matches("[a-z0-9._-]{3,40}")) {
            throw new InvalidOperationException("Login: 3–40 znaków, małe litery, cyfry, kropka, myślnik lub podkreślenie");
        }
        this.username = username;
        this.passwordHash = passwordHash;
        updateProfile(fullName, role, true);
    }

    public final void updateProfile(String newFullName, Role newRole, boolean isActive) {
        if (newFullName == null || newFullName.isBlank()) {
            throw new InvalidOperationException("Imię i nazwisko jest wymagane");
        }
        if (newRole == null) {
            throw new InvalidOperationException("Rola jest wymagana");
        }
        fullName = newFullName.trim();
        role = newRole;
        active = isActive;
    }

    public void changePasswordHash(String newPasswordHash) {
        passwordHash = newPasswordHash;
    }

    public boolean canLogIn() {
        return active && !isDeleted();
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }
}

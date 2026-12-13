package pl.warstwa.api.domain.purchase;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.SoftDeletableEntity;

/** Dostawca materiałów (filamentów, akcesoriów, opakowań). */
@Entity
@Table(name = "suppliers", schema = "produkcja")
public class Supplier extends SoftDeletableEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 160)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(length = 500)
    private String note;

    protected Supplier() {
    }

    public Supplier(String name, String email, String phone, String note) {
        update(name, email, phone, note);
    }

    public final void update(String newName, String newEmail, String newPhone, String newNote) {
        if (newName == null || newName.isBlank()) {
            throw new InvalidOperationException("Nazwa dostawcy jest wymagana");
        }
        name = newName.trim();
        email = blankToNull(newEmail);
        phone = blankToNull(newPhone);
        note = blankToNull(newNote);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getNote() {
        return note;
    }
}

package pl.warstwa.desktop.session;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.server.VaadinSession;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class CurrentStaffTest extends BrowserlessTest {

    private static final Instant NOW = Instant.parse("2026-11-08T12:00:00Z");

    private final CurrentStaff staff = new CurrentStaff(Clock.fixed(NOW, ZoneOffset.UTC));



    @Test
    void tokenIsReadAlsoWithoutSessionLockLikeInFileDownloads() {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(StaffSession.class, new StaffSession("t", NOW.plusSeconds(60), "anna", "Anna", Role.OWNER));

        session.unlock();
        try {
            assertThat(staff.token()).contains("t");
            assertThat(session.hasLock()).isFalse();
        } finally {
            session.lock();
        }
    }

    @Test
    void signInKeepsTheTokenAndSignOutForgetsIt() {
        StaffSession anna = new StaffSession("token-anny", NOW.plusSeconds(600), "anna", "Anna", Role.MANAGER);

        staff.signIn(anna);

        assertThat(staff.get()).contains(anna);
        assertThat(staff.token()).contains("token-anny");
        assertThat(anna.can(Section.REPORTS)).isTrue();
        assertThat(anna.can(Section.EMPLOYEES)).isTrue();
        assertThat(anna.may(Permission.REFUND)).isTrue();
        assertThat(anna.may(Permission.DELETE_FOREVER)).isFalse();

        staff.signOut();

        assertThat(VaadinSession.getCurrent().getAttribute(StaffSession.class)).isNull();
    }

    @Test
    void noSessionMeansNobodyIsSignedIn() {
        VaadinSession session = VaadinSession.getCurrent();
        VaadinSession.setCurrent(null);
        try {
            assertThat(staff.get()).isEmpty();
            assertThat(staff.token()).isEmpty();
            staff.signOut();
        } finally {
            VaadinSession.setCurrent(session);
        }
    }

    @Test
    void expiredTokenIsForgotten() {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(StaffSession.class, new StaffSession("t", NOW, "anna", "Anna", Role.OWNER));

        assertThat(staff.get()).isEmpty();
        assertThat(session.getAttribute(StaffSession.class)).isNull();
    }
}

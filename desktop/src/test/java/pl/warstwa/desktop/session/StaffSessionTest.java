package pl.warstwa.desktop.session;

import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.dto.StaffDtos.LoginResult;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pl.warstwa.desktop.session.Role.MANAGER;
import static pl.warstwa.desktop.session.Role.OPERATOR;
import static pl.warstwa.desktop.session.Role.OWNER;
import static pl.warstwa.desktop.session.Role.SALES;
import static pl.warstwa.desktop.session.Role.WAREHOUSE;

class StaffSessionTest {

    private static final Instant EXPIRES = Instant.parse("2026-11-07T12:00:00Z");

    @Test
    void menuFollowsTheSameRulesAsTheServer() {
        assertThat(Section.values()).allSatisfy(section -> assertThat(OWNER.can(section)).isTrue());
        assertThat(MANAGER.can(Section.PRINT_REQUESTS)).isTrue();
        assertThat(OPERATOR.can(Section.PRINT_REQUESTS)).isTrue();
        assertThat(OPERATOR.can(Section.ORDERS)).isFalse();
        assertThat(OPERATOR.can(Section.INVENTORY)).isTrue();
        assertThat(WAREHOUSE.can(Section.PRINT_REQUESTS)).isFalse();
        assertThat(WAREHOUSE.can(Section.ORDERS)).isTrue();
        assertThat(SALES.can(Section.ORDERS)).isTrue();
        assertThat(SALES.can(Section.INVENTORY)).isTrue();
        assertThat(SALES.may(Permission.SEE_MATERIALS)).isFalse();
        assertThat(WAREHOUSE.may(Permission.EDIT_INVENTORY)).isTrue();
        assertThat(OPERATOR.may(Permission.EDIT_INVENTORY)).isFalse();
        assertThat(OPERATOR.may(Permission.PRODUCE)).isTrue();
        assertThat(WAREHOUSE.may(Permission.PRODUCE)).isFalse();
        assertThat(MANAGER.may(Permission.REFUND)).isTrue();
        assertThat(SALES.may(Permission.REFUND)).isFalse();
        assertThat(MANAGER.may(Permission.EDIT_EMPLOYEES)).isFalse();
        assertThat(MANAGER.may(Permission.DELETE_FOREVER)).isFalse();
        assertThat(OWNER.may(Permission.DELETE_FOREVER)).isTrue();
        assertThat(WAREHOUSE.may(Permission.SEE_PURCHASE_PRICES)).isFalse();
        assertThat(WAREHOUSE.can(Section.PURCHASING)).isTrue();
        assertThat(SALES.can(Section.PURCHASING)).isFalse();
        assertThat(MANAGER.can(Section.TRASH)).isTrue();
        assertThat(OPERATOR.can(Section.REPORTS)).isFalse();
        assertThat(OPERATOR.can(Section.PRINTERS)).isTrue();
        assertThat(SALES.can(Section.PRODUCTION)).isFalse();
        assertThat(Permission.REFUND.grantedTo(null)).isFalse();
        assertThat(SALES.can(Section.DASHBOARD)).isTrue();
    }

    @Test
    void sessionFromLoginExpiresAtTokenExpiry() {
        StaffSession staff = StaffSession.from(new LoginResult("t", EXPIRES, "anna", "Anna Nowak", "SALES"));

        assertThat(staff.role()).isEqualTo(SALES);
        assertThat(staff.fullName()).isEqualTo("Anna Nowak");
        assertThat(staff.expired(Clock.fixed(EXPIRES.minusSeconds(1), ZoneOffset.UTC))).isFalse();
        assertThat(staff.expired(Clock.fixed(EXPIRES, ZoneOffset.UTC))).isTrue();
        assertThat(staff.toString()).doesNotContain("t,").contains("anna");
        assertThat(StaffSession.from(new LoginResult("t", EXPIRES, "jan", " ", "OWNER")).fullName()).isEqualTo("jan");
    }

    @Test
    void unknownRoleOrMissingTokenIsRejected() {
        assertThatThrownBy(() -> StaffSession.from(new LoginResult("t", EXPIRES, "x", "X", "ADMIN")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StaffSession(" ", EXPIRES, "x", "X", OWNER)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StaffSession("t", null, "x", "X", OWNER)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StaffSession("t", EXPIRES, "x", "X", null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(Role.fromName(null)).isEmpty();
        assertThat(OWNER.label()).isEqualTo("Właściciel");
    }
}

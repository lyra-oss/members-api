package edu.lyra.members.api.adult.application;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.jpa.ListOrder;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.RequiredArgsConstructor;

/**
 * Who sees a teacher's e-mail address, and so may sort a list by it: an admin, and whoever the application has as a
 * teacher, also one who is a parent too. Anybody else, parents and applications included, sees the names alone. It
 * refuses no read: it limits what one shows.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
class TeacherMailVisibility {

    private final AdultViewRepository views;

    /**
     * @return {@code true} if the caller sees teachers' e-mail addresses
     */
    boolean showsMail() {
        return AuthenticatedPrincipal.isAdmin() ||
               AuthenticatedPrincipal.currentId().map(this.views::existsByIdAndTeacherTrue).orElse(false);
    }

    /**
     * @param showsMail what {@link #showsMail} answered
     *
     * @return the order of a list of teachers, which is sorted by the e-mail address only for who sees it
     */
    static ListOrder order(final boolean showsMail) {
        return showsMail ? Adult.ORDER : Adult.ORDER_WITHOUT_MAIL;
    }

    /**
     * @param teacher the teacher, as it is read
     *
     * @return the teacher, without what the caller may not see
     */
    AdultView shown(final AdultView teacher) {
        return this.showsMail() ? teacher : teacher.withoutMail();
    }

}

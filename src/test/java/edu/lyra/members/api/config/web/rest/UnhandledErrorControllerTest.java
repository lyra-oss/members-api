package edu.lyra.members.api.config.web.rest;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.ErrorResponseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class UnhandledErrorControllerTest {

    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @Test
    void theErrorKeepsItsStatus() {
        this.request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 400);
        assertThat(this.answer()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private Object answer() {
        return catchThrowableOfType(ErrorResponseException.class,
                                    () -> new UnhandledErrorController().error(this.request)).getStatusCode();
    }

    @Test
    void thereIsNothingToSeeWithoutAnError() {
        assertThat(this.answer()).isEqualTo(HttpStatus.NOT_FOUND);
    }

}

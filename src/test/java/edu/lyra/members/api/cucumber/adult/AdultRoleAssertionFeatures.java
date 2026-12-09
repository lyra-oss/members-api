package edu.lyra.members.api.cucumber.adult;

import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AdultRoleAssertionFeatures
        extends AbstractResourceFeatures {

    @Autowired
    private AdultRepository adultRepository;

    @Then("{string} {string} holds the parent role")
    public void holdsParentRole(final String name, final String surname) {
        assertTrue(this.adultRepository.existsByIdAndParentTrue(this.idOf("adult:" + name + " " + surname)),
                   "Expected %s %s to hold the parent role".formatted(name, surname));
    }

    @Then("{string} {string} does not hold the parent role")
    public void doesNotHoldParentRole(final String name, final String surname) {
        assertFalse(this.adultRepository.existsByIdAndParentTrue(this.idOf("adult:" + name + " " + surname)),
                    "Expected %s %s not to hold the parent role".formatted(name, surname));
    }

    @Then("{string} {string} holds the teacher role")
    public void holdsTeacherRole(final String name, final String surname) {
        assertTrue(this.adultRepository.findByIdAndTeacherTrue(this.idOf("adult:" + name + " " + surname)).isPresent(),
                   "Expected %s %s to hold the teacher role".formatted(name, surname));
    }

    @Then("{string} {string} does not hold the teacher role")
    public void doesNotHoldTeacherRole(final String name, final String surname) {
        assertFalse(this.adultRepository.findByIdAndTeacherTrue(this.idOf("adult:" + name + " " + surname)).isPresent(),
                    "Expected %s %s not to hold the teacher role".formatted(name, surname));
    }

}

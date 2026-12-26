package edu.lyra.members.api.config.web;

import java.util.List;

import io.swagger.v3.oas.models.tags.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.method.HandlerMethod;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class OpenApiTagsTest {

    @Test
    void listsOneTagPerResourceInOrder() {
        final List<String> names = OpenApiTags.all().stream().map(Tag::getName).toList();
        assertEquals(List.of("Root", "Schools", "Teachers", "Parents", "Kids", "Classrooms", "Adults"), names);
    }

    @Test
    void everyTagIsDescribed() {
        OpenApiTags.all().forEach(tag -> assertFalse(tag.getDescription().isBlank(), tag.getName()));
    }

    @Test
    void findsTheTagOfTheResourceTheControllerIsNamedAfter() {
        final Tag tag = OpenApiTags.of(OpenApiHandlers.of("get"));
        assertEquals("Schools", tag.getName());
        assertEquals("Schools that group classrooms and teachers", tag.getDescription());
    }

    @Test
    void refusesAControllerWithoutATag() throws NoSuchMethodException {
        final HandlerMethod handler = new HandlerMethod(this, "toString");
        assertThatNullPointerException().isThrownBy(() -> OpenApiTags.of(handler))
                                        .withMessage("OpenApiTagsTest has no tag here");
    }

}

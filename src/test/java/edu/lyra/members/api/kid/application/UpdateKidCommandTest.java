package edu.lyra.members.api.kid.application;

import java.lang.reflect.RecordComponent;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Instancio.create;

class UpdateKidCommandTest {

    // The links to a parent and a classroom are authorized on their own; every other component is the kid's data.
    private static final List<String> LINKS = List.of("parent", "classroom");

    // Driven by the record's components, so that one added later and left out of editsDetails() fails here instead of
    // letting a director, who may move a pupil but not edit them, change it.
    @ParameterizedTest
    @MethodSource("componentPositions")
    void everyComponentButTheLinksEditsTheKid(final int position)
            throws ReflectiveOperationException {
        final RecordComponent[] components = UpdateKidCommand.class.getRecordComponents();
        final Object[]          values     = new Object[components.length];
        values[position] = create(components[position].getType());

        final UpdateKidCommand command = (UpdateKidCommand) UpdateKidCommand.class.getDeclaredConstructors()[0]
                .newInstance(values);

        assertThat(command.editsDetails()).isEqualTo(! LINKS.contains(components[position].getName()));
    }

    private static IntStream componentPositions() {
        return IntStream.range(0, UpdateKidCommand.class.getRecordComponents().length);
    }

}

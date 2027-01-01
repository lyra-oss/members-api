package edu.lyra.members.api.config;

import java.util.List;
import java.util.stream.Stream;

import lombok.experimental.UtilityClass;

@UtilityClass
class CrudResourceNames {

    static final List<String> ALL = List.of("parents", "kids", "schools", "teachers", "classrooms");

    static Stream<String> stream() {
        return ALL.stream();
    }

}

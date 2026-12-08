package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.school.application.SchoolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
class SchoolAssociationsController {

    private final SchoolService service;
    private final SchoolAdapter adapter;

    @Operation(summary = "Get a teacher's school",
               description = "Returns the school the teacher belongs to.")
    @SecurityRequirement(name = "oauth2", scopes = { "teachers.read", "schools.read" })
    @GetMapping("/teachers/{teacherId}/school")
    ResponseEntity<SchoolModel> findByTeacher(final @PathVariable UUID teacherId) {
        log.debug("Fetching the school of teacher {}", teacherId);
        return ResponseEntities.okOrNotFound(this.service.findByTeacher(teacherId).map(this.adapter::toModel));
    }

    @Operation(summary = "Get a classroom's school",
               description = "Returns the school the classroom belongs to.")
    @SecurityRequirement(name = "oauth2", scopes = { "classrooms.read", "schools.read" })
    @GetMapping("/classrooms/{classroomId}/school")
    ResponseEntity<SchoolModel> findByClassroom(final @PathVariable UUID classroomId) {
        log.debug("Fetching the school of classroom {}", classroomId);
        return ResponseEntities.okOrNotFound(this.service.findByClassroom(classroomId).map(this.adapter::toModel));
    }

}

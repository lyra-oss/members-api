package edu.lyra.members.api.cucumber.classroom;

import edu.lyra.members.api.cucumber.AbstractLookupFeatures;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

abstract class ClassroomFeatures
        extends AbstractLookupFeatures {

    String classroomLocation() {
        return this.scenarioContext.getLocation("classroom");
    }

    // Puts the teacher under the classroom, as "teachers" or "tutor".
    ResultActions putTeacher(final String relation, final String teacherName, final RequestPostProcessor jwtProcessor)
            throws Exception {
        final String path = this.classroomLocation() + "/" + relation + "/" + this.idOf("teacher:" + teacherName);
        return this.mvc.perform(put(path).with(jwtProcessor).contextPath(this.contextPath));
    }

}

package edu.lyra.members.api.cucumber.classroom;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;

abstract class ClassroomFeatures
        extends AbstractResourceFeatures {

    String classroomLocation() {
        return this.scenarioContext.getLocation("classroom");
    }

}

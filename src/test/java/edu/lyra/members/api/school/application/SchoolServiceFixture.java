package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
abstract class SchoolServiceFixture {

    final SchoolMapper        mapper = Mappers.getMapper(SchoolMapper.class);
    @Mock
          SchoolRepository    repository;
    @Mock
          StaffMemberRepository staffMemberRepository;
    @Mock
          AdultDirectory     adultDirectory;
    @Mock
          ClassroomRepository classroomRepository;
          SchoolPolicy        policy;

    SchoolService      service;
    SchoolStaffService staff;

    @BeforeEach
    void setUp() {
        this.policy  = mock(SchoolPolicy.class);
        this.service = new SchoolService(this.repository, this.staffMemberRepository, this.classroomRepository,
                                         this.mapper, this.policy);
        this.staff   = new SchoolStaffService(this.repository, this.staffMemberRepository, this.adultDirectory,
                                              this.policy);
    }

    static School aSchool(final String name) {
        final School school = new School();
        school.setName(name);
        ReflectionTestUtils.setField(school, "id", UUID.randomUUID());
        return school;
    }

}

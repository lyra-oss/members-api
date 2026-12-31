package edu.lyra.members.api.config.jpa;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

/**
 * Base class for JPA entities that carries the optimistic-locking version column plus the standard
 * creation/modification audit columns, populated automatically by Spring Data JPA auditing.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Getter
@MappedSuperclass
public abstract class Auditable {

    /**
     * Null until the row is inserted. That is how Spring Data tells a new entity from a stored one, also when its id is
     * known beforehand (an adult's comes from their token): it then inserts it, without reading it again, and never
     * replaces a row that another request has just stored.
     */
    @Version
    @Column(name = "OPTLOCK", nullable = false)
    private @Nullable Integer version;

    @CreatedDate
    @Column(name = "CREATED_DATE", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @CreatedBy
    @Column(name = "CREATED_BY", length = 100, nullable = false, updatable = false)
    private String createdBy;

    @LastModifiedDate
    @Column(name = "LAST_MODIFIED_DATE")
    private LocalDateTime lastModifiedDate;

    @LastModifiedBy
    @Column(name = "UPDATED_BY", length = 100)
    private String updatedBy;

}

package edu.lyra.members.api.config.cache;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.persistence.QueryHint;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.QueryHints;

/**
 * A repository query whose result, and whose count if it is a page's, is kept in the cache until a table it reads is
 * written. Every query is one, unless it locks what it reads (CacheRulesTest).
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.METHOD, ElementType.ANNOTATION_TYPE })
@QueryHints(@QueryHint(name = HibernateHints.HINT_CACHEABLE, value = "true"))
public @interface CachedQuery {
}

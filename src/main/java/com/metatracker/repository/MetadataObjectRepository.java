package com.metatracker.repository;

import com.metatracker.entity.MetadataObject;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MetadataObjectRepository extends JpaRepository<MetadataObject, UUID> {

    /**
     * Finds an active metadata object by its natural identity.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @return optional active object
     */
    Optional<MetadataObject> findByNamespaceAndTypeAndNameAndActiveTrue(String namespace, String type, String name);

    /**
     * Finds any metadata object by its natural identity.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @return optional object
     */
    Optional<MetadataObject> findByNamespaceAndTypeAndName(String namespace, String type, String name);

    /**
     * Searches active metadata objects using optional namespace and type filters.
     *
     * @param namespace optional namespace
     * @param type optional type
     * @param pageable page request
     * @return matching active objects
     */
    @Query("""
            select m from MetadataObject m
            where m.active = true
              and (:namespace is null or m.namespace = :namespace)
              and (:type is null or m.type = :type)
            order by m.updatedAt desc
            """)
    Page<MetadataObject> searchActive(@Param("namespace") String namespace, @Param("type") String type, Pageable pageable);
}

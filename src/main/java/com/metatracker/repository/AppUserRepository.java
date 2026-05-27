package com.metatracker.repository;

import com.metatracker.entity.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    /**
     * Finds a user by username.
     *
     * @param username username
     * @return optional user
     */
    Optional<AppUser> findByUsername(String username);

    /**
     * Checks whether a username already exists.
     *
     * @param username username
     * @return true when the username exists
     */
    boolean existsByUsername(String username);

    /**
     * Checks whether an email address already exists.
     *
     * @param email email address
     * @return true when the email exists
     */
    boolean existsByEmail(String email);
}

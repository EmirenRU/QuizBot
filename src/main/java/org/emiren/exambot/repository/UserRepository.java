package org.emiren.exambot.repository;

import org.emiren.exambot.model.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends CrudRepository<User,Long> {
    Optional<User> findUserByUserId(Long userId);

    @Query("""
           SELECT u FROM User u
           """)
    List<User> findAllNonAdmin();
}

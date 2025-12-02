package org.emiren.exambot.repository;

import org.emiren.exambot.model.Test;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestRepository extends CrudRepository<Test, Long> {
    @Query("SELECT t FROM Test t")
    public List<Test> findAll();

}

package com.zjsdbjt.project.storydashboard.domain.repository;

import com.zjsdbjt.project.storydashboard.domain.model.Story;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StoryRepository extends JpaRepository<Story, Long> {
    long countByStatusNot(String status);

    long countByStatus(String status);

    List<Story> findByStatus(String status);
}

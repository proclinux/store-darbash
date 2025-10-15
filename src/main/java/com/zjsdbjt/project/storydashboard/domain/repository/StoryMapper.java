package com.zjsdbjt.project.storydashboard.domain.repository;

import com.zjsdbjt.project.storydashboard.domain.model.Story;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StoryMapper {
    Long count();

    Long countByStatusNot(@Param("status") String status);

    Long countByStatus(@Param("status") String status);

    List<Story> findByStatus(@Param("status") String status);

    Story findById(@Param("id") Long id);
}

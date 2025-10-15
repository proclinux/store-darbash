package com.zjsdbjt.project.storydashboard.application.service;

import com.zjsdbjt.project.storydashboard.interfaces.dto.StoryDetailsDTO;
import com.zjsdbjt.project.storydashboard.interfaces.dto.StoryInfoDTO;
import com.zjsdbjt.project.storydashboard.interfaces.dto.StorySummaryDTO;

import java.util.List;

public interface StoryService {
    StorySummaryDTO getStorySummary();

    List<StoryInfoDTO> getStoriesByStatus(String status);

    StoryDetailsDTO getStoryDetails(Long id);
}

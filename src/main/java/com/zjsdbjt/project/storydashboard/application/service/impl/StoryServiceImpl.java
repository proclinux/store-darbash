package com.zjsdbjt.project.storydashboard.application.service.impl;

import com.zjsdbjt.project.storydashboard.application.service.StoryService;
import com.zjsdbjt.project.storydashboard.domain.model.Story;
import com.zjsdbjt.project.storydashboard.domain.repository.StoryRepository;
import com.zjsdbjt.project.storydashboard.interfaces.dto.StoryDetailsDTO;
import com.zjsdbjt.project.storydashboard.interfaces.dto.StoryInfoDTO;
import com.zjsdbjt.project.storydashboard.interfaces.dto.StorySummaryDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoryServiceImpl implements StoryService {

    private final StoryRepository storyRepository;

    @Override
    public StorySummaryDTO getStorySummary() {
        StorySummaryDTO summary = new StorySummaryDTO();
        summary.setTotal(storyRepository.count());
        summary.setPending(storyRepository.countByStatusNot("closed"));
        summary.setInProgress(storyRepository.countByStatus("active"));
        summary.setCompleted(storyRepository.countByStatus("closed"));
        return summary;
    }

    @Override
    public List<StoryInfoDTO> getStoriesByStatus(String status) {
        List<Story> stories = storyRepository.findByStatus(status);
        return stories.stream().map(this::mapToStoryInfoDTO).collect(Collectors.toList());
    }

    @Override
    public StoryDetailsDTO getStoryDetails(Long id) {
        return storyRepository.findById(id).map(this::mapToStoryDetailsDTO).orElse(null);
    }

    private StoryInfoDTO mapToStoryInfoDTO(Story story) {
        StoryInfoDTO dto = new StoryInfoDTO();
        dto.setId(story.getId());
        dto.setTitle(story.getTitle());
        dto.setStatus(story.getStatus());
        dto.setPhase(story.getPhase());
        dto.setOpenedBy(story.getOpenedBy());
        dto.setOpenedDate(story.getOpenedDate());
        return dto;
    }

    private StoryDetailsDTO mapToStoryDetailsDTO(Story story) {
        StoryDetailsDTO dto = new StoryDetailsDTO();
        dto.setId(story.getId());
        dto.setTitle(story.getTitle());
        if (story.getSpec() != null) {
            dto.setSpec(story.getSpec().getSpec());
            dto.setVerify(story.getSpec().getVerify());
        }
        return dto;
    }
}

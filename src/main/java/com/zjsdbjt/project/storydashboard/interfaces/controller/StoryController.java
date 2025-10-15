package com.zjsdbjt.project.storydashboard.interfaces.controller;

import com.zjsdbjt.project.storydashboard.application.service.StoryService;
import com.zjsdbjt.project.storydashboard.interfaces.dto.StoryDetailsDTO;
import com.zjsdbjt.project.storydashboard.interfaces.dto.StoryInfoDTO;
import com.zjsdbjt.project.storydashboard.interfaces.dto.StorySummaryDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stories")
@RequiredArgsConstructor
public class StoryController {

    private final StoryService storyService;

    @GetMapping("/summary")
    public StorySummaryDTO getStorySummary() {
        return storyService.getStorySummary();
    }

    @GetMapping
    public List<StoryInfoDTO> getStoriesByStatus(@RequestParam String status) {
        return storyService.getStoriesByStatus(status);
    }

    @GetMapping("/{id}")
    public StoryDetailsDTO getStoryDetails(@PathVariable Long id) {
        return storyService.getStoryDetails(id);
    }
}

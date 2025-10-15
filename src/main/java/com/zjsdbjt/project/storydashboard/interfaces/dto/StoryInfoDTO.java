package com.zjsdbjt.project.storydashboard.interfaces.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StoryInfoDTO {
    private Long id;
    private String title;
    private String status;
    private String phase;
    private String openedBy;
    private LocalDateTime openedDate;
}

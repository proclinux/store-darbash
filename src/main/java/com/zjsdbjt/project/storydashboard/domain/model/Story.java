package com.zjsdbjt.project.storydashboard.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Story {

    private Long id;

    private String title;

    private String status;

    private String phase;

    private Product product;

    private String openedBy;

    private LocalDateTime openedDate;

    private String closedBy;

    private LocalDateTime closedDate;

    private StorySpec spec;
}

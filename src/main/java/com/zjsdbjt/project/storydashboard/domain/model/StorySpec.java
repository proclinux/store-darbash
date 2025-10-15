package com.zjsdbjt.project.storydashboard.domain.model;

import lombok.Data;

@Data
public class StorySpec {

    private Long story;

    private Story storyRef;

    private String title;

    private String spec;

    private String verify;
}

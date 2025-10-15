package com.zjsdbjt.project.storydashboard.interfaces.dto;

import lombok.Data;

@Data
public class StorySummaryDTO {
    private long total;
    private long pending;
    private long inProgress;
    private long completed;
}

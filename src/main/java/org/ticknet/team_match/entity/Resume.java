package org.ticknet.team_match.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Resume {
    private Integer id;
    private Integer userId;
    private String name;
    private String major;
    private String college;
    private String grade;
    private String studentId;
    private BigDecimal gpa;
    private String scoreRank;
    private String comprehensiveRank;
    private String skills;
    private String awards;
    private String aiSummary;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

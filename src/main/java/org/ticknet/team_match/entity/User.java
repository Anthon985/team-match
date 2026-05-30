package org.ticknet.team_match.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class User {
    private Integer id;
    private String openid;
    private String name;
    private String studentId;
    private String college;
    private String major;
    private String grade;
    private String avatar;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

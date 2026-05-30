package org.ticknet.team_match.service;

import org.ticknet.team_match.entity.Resume;

public interface ResumeService {
    Resume getByUserId(Integer userId);
    void saveOrUpdate(Resume resume);
}

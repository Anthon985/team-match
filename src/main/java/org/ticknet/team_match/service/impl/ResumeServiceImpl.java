package org.ticknet.team_match.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.ticknet.team_match.entity.Resume;
import org.ticknet.team_match.entity.User;
import org.ticknet.team_match.mapper.ResumeMapper;
import org.ticknet.team_match.mapper.UserMapper;
import org.ticknet.team_match.service.ResumeService;

@Service
public class ResumeServiceImpl implements ResumeService {

    @Autowired
    private ResumeMapper resumeMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public Resume getByUserId(Integer userId) {
        return resumeMapper.selectByUserId(userId);
    }

    @Override
    public void saveOrUpdate(Resume resume) {
        Resume existing = resumeMapper.selectByUserId(resume.getUserId());
        if (existing != null) {
            resume.setId(existing.getId());
            resumeMapper.updateById(resume);
        } else {
            resumeMapper.insert(resume);
        }

        // 同步 users 表的基础字段，保证个人中心卡片数据一致
        User user = userMapper.selectById(resume.getUserId());
        if (user != null) {
            user.setName(resume.getName());
            user.setStudentId(resume.getStudentId());
            user.setCollege(resume.getCollege());
            user.setMajor(resume.getMajor());
            user.setGrade(resume.getGrade());
            userMapper.updateById(user);
        }
    }
}

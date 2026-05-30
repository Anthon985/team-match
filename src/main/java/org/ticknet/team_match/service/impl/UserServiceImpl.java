package org.ticknet.team_match.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.ticknet.team_match.entity.User;
import org.ticknet.team_match.mapper.UserMapper;
import org.ticknet.team_match.service.UserService;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Override
    public User getById(Integer id) {
        return userMapper.selectById(id);
    }

    @Override
    public User getByOpenid(String openid) {
        return userMapper.selectByOpenid(openid);
    }

    @Override
    public User createOrUpdateByOpenid(String openid, String name, String studentId,
                                       String college, String major, String grade, String avatar) {
        User existing = userMapper.selectByOpenid(openid);
        if (existing != null) {
            existing.setName(name);
            existing.setStudentId(studentId);
            existing.setCollege(college);
            existing.setMajor(major);
            existing.setGrade(grade);
            existing.setAvatar(avatar);
            userMapper.updateById(existing);
            return existing;
        } else {
            User newUser = new User();
            newUser.setOpenid(openid);
            newUser.setName(name);
            newUser.setStudentId(studentId);
            newUser.setCollege(college);
            newUser.setMajor(major);
            newUser.setGrade(grade);
            newUser.setAvatar(avatar);
            userMapper.insert(newUser);
            return newUser;
        }
    }
}

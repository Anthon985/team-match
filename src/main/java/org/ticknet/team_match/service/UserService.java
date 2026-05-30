package org.ticknet.team_match.service;

import org.ticknet.team_match.entity.User;

public interface UserService {
    User getById(Integer id);
    User getByOpenid(String openid);
    User createOrUpdateByOpenid(String openid, String name, String studentId,
                                String college, String major, String grade, String avatar);
}

package org.ticknet.team_match.mapper;

import org.apache.ibatis.annotations.*;
import org.ticknet.team_match.entity.User;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM users WHERE id = #{id}")
    User selectById(Integer id);

    @Select("SELECT * FROM users WHERE openid = #{openid}")
    User selectByOpenid(String openid);

    @Insert("INSERT INTO users (openid, name, student_id, college, major, grade, avatar, created_at, updated_at) " +
            "VALUES (#{openid}, #{name}, #{studentId}, #{college}, #{major}, #{grade}, #{avatar}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);

    @Update("UPDATE users SET name = #{name}, student_id = #{studentId}, college = #{college}, " +
            "major = #{major}, grade = #{grade}, avatar = #{avatar}, updated_at = NOW() WHERE id = #{id}")
    int updateById(User user);
}

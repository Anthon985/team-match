package org.ticknet.team_match.mapper;

import org.apache.ibatis.annotations.*;
import org.ticknet.team_match.entity.Resume;

@Mapper
public interface ResumeMapper {

    @Select("SELECT * FROM resumes WHERE user_id = #{userId}")
    Resume selectByUserId(Integer userId);

    @Insert("INSERT INTO resumes (user_id, name, major, college, grade, student_id, " +
            "gpa, score_rank, comprehensive_rank, skills, awards, ai_summary, created_at, updated_at) " +
            "VALUES (#{userId}, #{name}, #{major}, #{college}, #{grade}, #{studentId}, " +
            "#{gpa}, #{scoreRank}, #{comprehensiveRank}, #{skills}, #{awards}, #{aiSummary}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Resume resume);

    @Update("UPDATE resumes SET name = #{name}, major = #{major}, college = #{college}, " +
            "grade = #{grade}, student_id = #{studentId}, gpa = #{gpa}, score_rank = #{scoreRank}, " +
            "comprehensive_rank = #{comprehensiveRank}, skills = #{skills}, awards = #{awards}, " +
            "ai_summary = #{aiSummary}, updated_at = NOW() WHERE id = #{id}")
    int updateById(Resume resume);
}

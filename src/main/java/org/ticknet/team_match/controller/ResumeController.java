package org.ticknet.team_match.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.ticknet.team_match.common.Result;
import org.ticknet.team_match.entity.Resume;
import org.ticknet.team_match.service.ResumeService;

@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    @Autowired
    private ResumeService resumeService;

    @GetMapping("/get")
    public Result getResume(@RequestAttribute("userId") Integer userId) {
        Resume resume = resumeService.getByUserId(userId);
        if (resume == null) {
            return Result.fail("简历不存在，请先完善个人信息");
        }
        return Result.ok(resume);
    }

    @PutMapping("/update")
    public Result updateResume(@RequestAttribute("userId") Integer userId,
                               @RequestBody Resume resume) {
        resume.setUserId(userId);
        resumeService.saveOrUpdate(resume);
        return Result.ok("更新成功");
    }
}

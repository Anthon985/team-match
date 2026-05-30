package org.ticknet.team_match.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.ticknet.team_match.common.Result;
import org.ticknet.team_match.entity.User;
import org.ticknet.team_match.service.UserService;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/info")
    public Result getUserInfo(@RequestAttribute("userId") Integer userId) {
        User user = userService.getById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        return Result.ok(user);
    }
}

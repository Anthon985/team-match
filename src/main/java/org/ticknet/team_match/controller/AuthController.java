package org.ticknet.team_match.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.ticknet.team_match.common.Result;
import org.ticknet.team_match.entity.User;
import org.ticknet.team_match.service.UserService;
import org.ticknet.team_match.util.JwtUtil;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/wecom")
    public Result loginByWecom(@RequestBody Map<String, String> body) {
        String code = body.get("code");
        if (code == null || code.isEmpty()) {
            return Result.fail("code不能为空");
        }

        // MVP: use code as openid directly (replace with real WeChat Work API later)
        String openid = code;

        String name = body.getOrDefault("name", "用户" + openid.substring(0, Math.min(8, openid.length())));
        String studentId = body.getOrDefault("studentId", "");
        String college = body.getOrDefault("college", "");
        String major = body.getOrDefault("major", "");
        String grade = body.getOrDefault("grade", "");
        String avatar = body.getOrDefault("avatar", "");

        User user = userService.createOrUpdateByOpenid(openid, name, studentId, college, major, grade, avatar);

        String token = jwtUtil.generateToken(user.getId());

        Map<String, Object> data = Map.of(
            "token", token,
            "user", user
        );

        return Result.ok(data);
    }

    @PostMapping("/hnust")
    public Result loginByHnust(@RequestBody Map<String, String> body) {
        String wecomCode = body.get("wecom_code");
        String username = body.get("username");

        // 正式流程：企业微信 OAuth code 换 token
        if (wecomCode != null && !wecomCode.isEmpty()) {
            return handleOAuthLogin(wecomCode);
        }

        // 开发环境：学号密码直接登录（上线后移除）
        if (username != null && !username.isEmpty()) {
            return handleDevLogin(username);
        }

        return Result.fail("请使用湖南科技大学统一认证登录");
    }

    /**
     * 正式流程：通过企业微信 code 换取用户信息并登录
     * 对接步骤：
     * 1. 用 corpid + secret 获取 access_token
     * 2. 用 access_token + code 换取 UserId / OpenId
     * 3. 用 UserId 获取用户详细信息（姓名、学号、学院等）
     * 4. 创建/更新本地用户，返回 JWT
     */
    private Result handleOAuthLogin(String code) {
        // TODO: 对接企业微信后，替换为以下逻辑：
        // JSONObject tokenResp = wecomUtil.getAccessToken();
        // String accessToken = tokenResp.getStr("access_token");
        // JSONObject userResp = wecomUtil.getUserInfo(accessToken, code);
        // String openid = userResp.getStr("OpenId");
        // String userId = userResp.getStr("UserId");
        // JSONObject detail = wecomUtil.getUserDetail(accessToken, userId);
        // String name = detail.getStr("name");
        // String studentId = detail.getStr("student_id");
        // ...

        // MVP: code 直接作为 openid（后续替换为上述真实逻辑）
        String openid = code;
        String defaultName = "用户" + openid.substring(0, Math.min(8, openid.length()));

        User user = userService.createOrUpdateByOpenid(openid, defaultName, "", "", "", "", "");
        String token = jwtUtil.generateToken(user.getId());

        return Result.ok(Map.of("token", token, "user", user));
    }

    /**
     * 开发环境：学号直接登录（仅本地测试，上线后删除）
     */
    private Result handleDevLogin(String username) {
        String openid = "hnust_" + username;
        String name = username;

        User user = userService.createOrUpdateByOpenid(openid, name, "", "", "", "", "");
        String token = jwtUtil.generateToken(user.getId());

        return Result.ok(Map.of("token", token, "user", user));
    }
}

package org.ticknet.team_match.common;

import lombok.Data;

@Data
public class Result {
    private boolean success;
    private Object data;
    private String message;

    public static Result ok() {
        Result r = new Result();
        r.success = true;
        r.message = "操作成功";
        return r;
    }

    public static Result ok(Object data) {
        Result r = ok();
        r.data = data;
        return r;
    }

    public static Result ok(String message) {
        Result r = ok();
        r.message = message;
        return r;
    }

    public static Result fail(String message) {
        Result r = new Result();
        r.success = false;
        r.message = message;
        return r;
    }
}

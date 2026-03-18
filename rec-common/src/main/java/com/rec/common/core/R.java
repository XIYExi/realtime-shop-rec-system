package com.rec.common.core;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果封装
 *
 * @param <T> 数据类型
 */
@Data
@Schema(description = "统一响应结果")
public class R<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 成功状态码 */
    public static final int SUCCESS_CODE = 200;
    /** 失败状态码 */
    public static final int FAIL_CODE = 500;

    @Schema(description = "状态码：200=成功，500=失败")
    private int code;

    @Schema(description = "提示信息")
    private String msg;

    @Schema(description = "响应数据")
    private T data;

    private R() {}

    /**
     * 成功（无数据）
     */
    public static <T> R<T> ok() {
        return result(SUCCESS_CODE, "操作成功", null);
    }

    /**
     * 成功（携带数据）
     */
    public static <T> R<T> ok(T data) {
        return result(SUCCESS_CODE, "操作成功", data);
    }

    /**
     * 成功（自定义消息+数据）
     */
    public static <T> R<T> ok(String msg, T data) {
        return result(SUCCESS_CODE, msg, data);
    }

    /**
     * 失败（默认消息）
     */
    public static <T> R<T> fail() {
        return result(FAIL_CODE, "操作失败", null);
    }

    /**
     * 失败（自定义消息）
     */
    public static <T> R<T> fail(String msg) {
        return result(FAIL_CODE, msg, null);
    }

    /**
     * 失败（自定义状态码+消息）
     */
    public static <T> R<T> fail(int code, String msg) {
        return result(code, msg, null);
    }

    /**
     * 构建结果
     */
    public static <T> R<T> result(int code, String msg, T data) {
        R<T> r = new R<>();
        r.setCode(code);
        r.setMsg(msg);
        r.setData(data);
        return r;
    }

    /**
     * 判断是否成功
     */
    public boolean isSuccess() {
        return this.code == SUCCESS_CODE;
    }
}

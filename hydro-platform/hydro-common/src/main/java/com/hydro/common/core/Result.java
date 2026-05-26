package com.hydro.common.core;


public class Result<T> {
    private int code;
    private String msg;
    private T data;

    public static <T> Result<T> success(T data) {
        return new Result<T>().setCode(200).setMsg("Success").setData(data);
    }
    
    public static <T> Result<T> success() {
        return success(null);
    }

    public static <T> Result<T> error(int code, String msg) {
        return new Result<T>().setCode(code).setMsg(msg).setData(null);
    }

    public int getCode() { return code; }
    public Result<T> setCode(int code) { this.code = code; return this; }
    public String getMsg() { return msg; }
    public Result<T> setMsg(String msg) { this.msg = msg; return this; }
    public T getData() { return data; }
    public Result<T> setData(T data) { this.data = data; return this; }
}

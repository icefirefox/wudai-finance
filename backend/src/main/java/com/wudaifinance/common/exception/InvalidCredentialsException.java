package com.wudaifinance.common.exception;

/** Login failed. Deliberately does not say whether the username or the password was wrong. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("邮箱或密码不正确");
    }
}

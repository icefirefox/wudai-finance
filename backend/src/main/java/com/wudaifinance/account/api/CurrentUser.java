package com.wudaifinance.account.api;

/** 当前登录用户。数据归属一律取自这里，不接受客户端传来的用户 ID。 */
public interface CurrentUser {

    long id();
}

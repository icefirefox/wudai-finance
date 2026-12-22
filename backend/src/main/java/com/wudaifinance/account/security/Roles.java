package com.wudaifinance.account.security;

/** Codes of the built-in roles seeded by V1__init.sql. */
public final class Roles {

    /** Assigned to every newly registered user. */
    public static final String USER = "USER";

    /** Holds every permission; its permission set cannot be edited. */
    public static final String ADMIN = "ADMIN";

    private Roles() {
    }
}

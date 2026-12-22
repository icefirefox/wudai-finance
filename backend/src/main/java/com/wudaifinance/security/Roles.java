package com.wudaifinance.security;

/** Codes of the built-in roles seeded by V3__rbac.sql. */
public final class Roles {

    /** Assigned to every newly registered user. */
    public static final String USER = "USER";

    /** Holds every permission; its permission set cannot be edited. */
    public static final String ADMIN = "ADMIN";

    private Roles() {
    }
}

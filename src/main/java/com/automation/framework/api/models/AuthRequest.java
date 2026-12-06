package com.automation.framework.api.models;

/** POST /auth body. toString() masks the password – a record would otherwise print it. */
public record AuthRequest(String username, String password) {

    @Override
    public String toString() {
        return "AuthRequest[username=" + username + ", password=****]";     // 🔒 never print the real value
    }
}

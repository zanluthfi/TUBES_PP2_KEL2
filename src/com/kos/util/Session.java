package com.kos.util;

import com.kos.model.User;

/**
 * Menyimpan user yang sedang login.
 */
public class Session {

    private static User user;

    public static void login(User u) {
        user = u;
    }

    public static void logout() {
        user = null;
    }

    public static boolean isLogin() {
        return user != null;
    }

    public static User getUser() {
        return user;
    }

    public static int getUserId() {
        return user == null ? 0 : user.getId();
    }

    public static String getUsername() {
        return user == null ? null : user.getUsername();
    }

    public static String getRole() {
        return user == null ? null : user.getRole();
    }
}

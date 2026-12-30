package com.kos.util;

/** Menyimpan user yang sedang login. */
public class Session {
    private static int userId;
    private static String username;
    private static String role; // PENYEWA | ADMIN | PENGELOLA

    public static void login(int id, String uname, String r) { userId = id; username = uname; role = r; }
    public static void logout() { userId = 0; username = null; role = null; }
    public static boolean isLogin()  { return username != null; }
    public static int getUserId()    { return userId; }
    public static String getUsername(){ return username; }
    public static String getRole()   { return role; }
}

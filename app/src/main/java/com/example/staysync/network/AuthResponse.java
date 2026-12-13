package com.example.staysync.network;

public class AuthResponse {

    public boolean success;
    public String message;

    // Digunakan ketika login
    public String token;
    public UserData user;

    // Digunakan ketika register
    public int user_id;

    public static class UserData {
        public int id;
        public String name;
        public String email;
        public String role;
    }
}

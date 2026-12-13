package com.example.staysync.network;

public class LoginRequest {

    public String email;
    public String password;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }
}

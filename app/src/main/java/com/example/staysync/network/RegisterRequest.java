package com.example.staysync.network;

public class RegisterRequest {

    public String name;
    public String email;
    public String phone;
    public String password;
    public String role;

    public RegisterRequest(
            String name,
            String email,
            String phone,
            String password,
            String role
    ) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.password = password;
        this.role = role;
    }
}

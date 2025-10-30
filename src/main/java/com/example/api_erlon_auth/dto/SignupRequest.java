package com.example.api_erlon_auth.dto;

import lombok.Data;

@Data
public class SignupRequest {
    public String email;
    public String docNumber;
    public String password;
    public String username;
    public String fullName;
}
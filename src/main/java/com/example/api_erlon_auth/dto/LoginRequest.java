package com.example.api_erlon_auth.dto;

import lombok.Data;

@Data
public class LoginRequest {
    public String login;
    public String password;
}
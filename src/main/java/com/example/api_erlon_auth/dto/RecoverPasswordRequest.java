package com.example.api_erlon_auth.dto;

import lombok.Data;

@Data
public class RecoverPasswordRequest {
    public String document;
    public String email;
    public String newPassword;
}

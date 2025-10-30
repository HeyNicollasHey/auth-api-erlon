package com.example.api_erlon_auth.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "user_app")
public class User {
    public int id;
    public String email;
    public String docNumber;
    public String password;
    public String username;
    public String fullName;
    public boolean loggedin;
    public Date createdAt;
    public Date updatedAt;
}

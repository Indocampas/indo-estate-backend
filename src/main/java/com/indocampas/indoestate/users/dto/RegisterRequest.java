// package com.indocampas.indoestate.users.dto;

// import com.indocampas.indoestate.users.model.UserRole;

// import jakarta.validation.constraints.Email;
// import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.Pattern;
// import jakarta.validation.constraints.Size;

// public class RegisterRequest {

//     @NotBlank(message = "Full name is required")
//     @Size(min = 2, max = 100, message = "Name must contain 2 to 100 characters")
//     private String fullName;

//     @NotBlank(message = "Email is required")
//     @Email(message = "Enter a valid email address")
//     private String email;

//     @Pattern(regexp = "^$|^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
//     private String mobile;

//     @NotBlank(message = "Password is required")
//     @Size(min = 8, max = 72, message = "Password must contain 8 to 72 characters")
//     private String password;

//     private UserRole role;

//     public String getFullName() {
//         return fullName;
//     }

//     public void setFullName(String fullName) {
//         this.fullName = fullName;
//     }

//     public String getEmail() {
//         return email;
//     }

//     public void setEmail(String email) {
//         this.email = email;
//     }

//     public String getMobile() {
//         return mobile;
//     }

//     public void setMobile(String mobile) {
//         this.mobile = mobile;
//     }

//     public String getPassword() {
//         return password;
//     }

//     public void setPassword(String password) {
//         this.password = password;
//     }

//     public UserRole getRole() {
//         return role;
//     }

//     public void setRole(UserRole role) {
//         this.role = role;
//     }
// }

package com.indocampas.indoestate.users.dto;

import com.indocampas.indoestate.users.model.UserRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Name must contain 2 to 100 characters")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    private String email;

    @Pattern(regexp = "^$|^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
    private String mobile;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password must contain 8 to 72 characters")
    private String password;

    private UserRole role;

    private String emailOtp;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmailOtp() {
        return emailOtp;
    }

    public void setEmailOtp(String emailOtp) {
        this.emailOtp = emailOtp;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }
}

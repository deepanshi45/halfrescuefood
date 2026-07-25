package com.example.login.Controller;

import com.example.login.dto.ForgotPasswordDTO;
import com.example.login.dto.ResetPasswordDTO;
import com.example.login.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    // 1. Show the "forgot password" email form
    @GetMapping("/forgot-password")
    public String showForgotPasswordForm(Model model) {
        if (!model.containsAttribute("forgotPasswordDTO")) {
            model.addAttribute("forgotPasswordDTO", new ForgotPasswordDTO());
        }
        return "forgot-password";
    }

    // 2. Handle the email submission
    @PostMapping("/forgot-password")
    public String handleForgotPassword(@Valid @ModelAttribute("forgotPasswordDTO") ForgotPasswordDTO dto,
                                       BindingResult result,
                                       Model model) {
        if (result.hasErrors()) {
            return "forgot-password";
        }

        // Always show the same generic message, whether or not the email exists,
        // so this endpoint can't be used to discover which emails are registered.
        passwordResetService.initiateReset(dto.getEmail());
        model.addAttribute("success",
                "If an account exists for that email, a password reset link has been sent. Please check your inbox.");
        model.addAttribute("forgotPasswordDTO", new ForgotPasswordDTO());
        return "forgot-password";
    }

    // 3. Show the "reset password" form (only if the token is valid)
    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam("token") String token, Model model) {
        try {
            passwordResetService.validateToken(token);
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "reset-password";
        }

        ResetPasswordDTO dto = new ResetPasswordDTO();
        dto.setToken(token);
        model.addAttribute("resetPasswordDTO", dto);
        model.addAttribute("tokenValid", true);
        return "reset-password";
    }

    // 4. Handle the new password submission
    @PostMapping("/reset-password")
    public String handleResetPassword(@Valid @ModelAttribute("resetPasswordDTO") ResetPasswordDTO dto,
                                      BindingResult result,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("tokenValid", true);
            return "reset-password";
        }

        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            model.addAttribute("tokenValid", true);
            model.addAttribute("error", "Passwords do not match.");
            return "reset-password";
        }

        try {
            passwordResetService.resetPassword(dto.getToken(), dto.getNewPassword());
            redirectAttributes.addFlashAttribute("success", "✅ Your password has been reset. Please log in.");
            return "redirect:/role-select";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "reset-password";
        }
    }
}
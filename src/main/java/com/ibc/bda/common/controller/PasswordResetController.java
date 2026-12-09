package com.ibc.bda.common.controller;

import com.ibc.bda.foundation.InvitationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class PasswordResetController {
    private final InvitationService invitations;
    public PasswordResetController(InvitationService invitations){this.invitations=invitations;}
    private void privatePage(HttpServletResponse response){response.setHeader("Cache-Control","no-store");response.setHeader("Referrer-Policy","no-referrer");}
    @GetMapping("/password-reset") public String requestForm(HttpServletResponse response){privatePage(response);return "password-reset";}
    @PostMapping("/password-reset") public String request(@RequestParam(name="username",defaultValue="")String user,HttpServletRequest request,HttpServletResponse response,Model model){
        privatePage(response);
        if(invitations.requestReset(user,request.getRemoteAddr())==InvitationService.ResetRequest.NOT_FOUND){
            response.setStatus(400);model.addAttribute("error","등록되지 않은 아이디입니다. 아이디를 확인해 주세요.");model.addAttribute("username",user);return "password-reset";
        }
        return "redirect:/password-reset?requested";
    }
    @GetMapping("/reset-password") public String form(@RequestParam(name="token",defaultValue="")String token,Model model,HttpServletResponse response){
        privatePage(response);model.addAttribute("token",token);model.addAttribute("resetting",true);return "activate";
    }
    @PostMapping("/reset-password") public String reset(@RequestParam(name="token")String token,@RequestParam(name="password")String password,
            @RequestParam(name="confirmation")String confirmation,Model model,HttpServletResponse response){
        privatePage(response);
        try{invitations.resetPassword(token,password,confirmation);return "redirect:/login?changed";}
        catch(ResponseStatusException e){response.setStatus(e.getStatusCode().value());model.addAttribute("token",token);model.addAttribute("resetting",true);model.addAttribute("error",e.getReason());return "activate";}
    }
}

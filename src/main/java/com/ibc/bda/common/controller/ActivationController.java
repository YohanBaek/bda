package com.ibc.bda.common.controller;

import com.ibc.bda.foundation.InvitationService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class ActivationController {
    private final InvitationService invitations;
    public ActivationController(InvitationService invitations){this.invitations=invitations;}
    private void privatePage(HttpServletResponse response){
        response.setHeader("Cache-Control","no-store");response.setHeader("Referrer-Policy","no-referrer");
    }
    @GetMapping("/activate") public String form(@RequestParam(name="token",defaultValue="")String token,Model model,HttpServletResponse response){
        privatePage(response);model.addAttribute("token",token);return "activate";
    }
    @PostMapping("/activate") public String activate(@RequestParam(name="token")String token,@RequestParam(name="password")String password,
            @RequestParam(name="confirmation")String confirmation,Model model,HttpServletResponse response){
        privatePage(response);
        try{invitations.activate(token,password,confirmation);return "redirect:/login?changed";}
        catch(ResponseStatusException e){response.setStatus(e.getStatusCode().value());model.addAttribute("token",token);model.addAttribute("error",e.getReason());return "activate";}
    }
}

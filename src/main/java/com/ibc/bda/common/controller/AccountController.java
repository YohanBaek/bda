package com.ibc.bda.common.controller;
import java.util.Base64;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.*;
import jakarta.servlet.http.HttpServletRequest;
import com.ibc.bda.foundation.FoundationService;
import com.ibc.bda.signature.SignatureService;
@Controller
@RequestMapping("/account")
public class AccountController {
    private final FoundationService foundation;
    private final SignatureService signatures;
    public AccountController(FoundationService f,SignatureService s) {
        foundation=f;
        signatures=s;
    }
    @GetMapping("/profile")
    public String profile(Authentication auth,Model model) {
        model.addAttribute("profile",foundation.account(auth.getName()));
        return "profile";
    }
    @PostMapping("/profile")
    public String updateProfile(Authentication auth,Model model,jakarta.servlet.http.HttpServletResponse response,
            @RequestParam(name="userName")String userName,@RequestParam(name="email")String email,
            @RequestParam(name="expectedRevision")long expectedRevision) {
        try {
            foundation.saveProfile(auth.getName(),userName,email,expectedRevision);
            return "redirect:/account/profile?saved";
        } catch(org.springframework.web.server.ResponseStatusException ex) {
            if(ex.getStatusCode().value()!=400 && ex.getStatusCode().value()!=409)throw ex;
            var form=new java.util.HashMap<>(foundation.account(auth.getName()));
            form.put("user_name",userName);form.put("email",email);form.put("row_revision",expectedRevision);
            model.addAttribute("profile",form);model.addAttribute("profileError",ex.getReason());
            response.setStatus(ex.getStatusCode().value());
            return "profile";
        }
    }
    @GetMapping("/password") public String password() {
        return "password";
    }
    @PostMapping("/password") public String password(Authentication auth,@RequestParam(name="currentPassword") String currentPassword,@RequestParam(name="newPassword") String newPassword,@RequestParam(name="confirmation") String confirmation,HttpServletRequest request) {
        if(!newPassword.equals(confirmation))FoundationService.bad("새 비밀번호 확인이 일치하지 않습니다.");
        foundation.changePassword(auth.getName(),currentPassword,newPassword);
        SecurityContextHolder.clearContext();
        request.getSession().invalidate();
        return "redirect:/login?changed";
    }
    @GetMapping("/signature") public String signature(Authentication auth,Model model) {
        model.addAttribute("signatures",signatures.history(auth.getName()));
        return "signature";
    }
    @PostMapping("/signature/save") public String save(Authentication auth,@RequestParam(name="currentPassword") String currentPassword,@RequestParam(name="expectedRevision") long expectedRevision,@RequestParam(name="reason",defaultValue="") String reason,@RequestParam(name="signatureData", defaultValue="") String signatureData,@RequestParam(name="image", required=false) MultipartFile image)throws java.io.IOException {
        byte[] bytes=null;
        if(image!=null&&!image.isEmpty())bytes=image.getBytes();
        else if(signatureData.startsWith("data:image/png;base64,")&&signatureData.length()<420000)try {
            bytes=Base64.getDecoder().decode(signatureData.substring(22));
        }
        catch(IllegalArgumentException e) {
            FoundationService.bad("서명 데이터 형식이 잘못되었습니다.");
        }
        signatures.save(auth.getName(),currentPassword,expectedRevision,bytes,reason);
        return "redirect:/account/signature?saved";
    }
    @PostMapping("/signature/revoke") public String revoke(Authentication auth,@RequestParam(name="currentPassword") String currentPassword,@RequestParam(name="expectedRevision") long expectedRevision,@RequestParam(name="reason") String reason) {
        signatures.revoke(auth.getName(),currentPassword,expectedRevision,reason);
        return "redirect:/account/signature?revoked";
    }
    @GetMapping("/signature/image/{id}") @ResponseBody public ResponseEntity<byte[]> image(Authentication auth,@PathVariable(name="id") String id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff").body(signatures.image(auth.getName(),id));
    }
}

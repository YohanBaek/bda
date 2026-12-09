package com.ibc.bda.common.controller;

import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.ibc.bda.ai.*;

@Controller @RequestMapping("/admin/ai-services")
public class AiServiceController {
    private final AiManagementService ai;
    public AiServiceController(AiManagementService ai){this.ai=ai;}
    @GetMapping public String page(Authentication auth,Model model,@RequestParam(name="serviceId",defaultValue="")String id,
            @RequestParam(name="jobId",defaultValue="")String jobId){
        var services=ai.services(auth.getName());if(id.isBlank()&&!services.isEmpty())id=(String)services.get(0).get("service_id");
        model.addAttribute("services",services);model.addAttribute("selected",id.isBlank()?null:ai.selected(auth.getName(),id));
        model.addAttribute("models",id.isBlank()?List.of():ai.models(auth.getName(),id));model.addAttribute("jobs",id.isBlank()?List.of():ai.jobs(auth.getName(),id));
        model.addAttribute("policy",ai.policy(auth.getName()));model.addAttribute("adapters",List.of("OLLAMA","OPENAI","GEMINI","ANTHROPIC","OPENAI_COMPATIBLE","MOCK"));
        var active=id.isBlank()?null:ai.jobs(auth.getName(),id).stream().filter(j->Set.of("QUEUED","RUNNING").contains(j.get("state"))).findFirst().orElse(null);
        model.addAttribute("job",id.isBlank()||jobId.isBlank()?active:ai.job(auth.getName(),id,jobId));
        var defaults=new HashMap<String,Object>();
        for(String key:List.of("service_id","service_code","service_name","docs_url","pricing_url","memo","policy_verified_at"))defaults.put(key,"");
        defaults.put("row_revision",0);defaults.put("adapter_type","OLLAMA");defaults.put("provider_type","OLLAMA");defaults.put("service_kind","LOCAL");defaults.put("base_url","http://192.168.2.121:11434");defaults.put("auth_type","NONE");defaults.put("connect_timeout_ms",5000);defaults.put("read_timeout_ms",180000);defaults.put("enabled",false);defaults.put("external_transfer_allowed",false);defaults.put("credential_configured",false);model.addAttribute("newService",defaults);
        var modelDefaults=new HashMap<String,Object>();for(String key:List.of("model_id","model_code","display_name","quota_description"))modelDefaults.put(key,"");modelDefaults.put("row_revision",0);modelDefaults.put("enabled",false);modelDefaults.put("default_model",false);modelDefaults.put("max_output_tokens",512);modelDefaults.put("temperature",0.1);modelDefaults.put("billing_type","UNKNOWN");modelDefaults.put("json_mode","NONE");modelDefaults.put("thinking_mode","UNSUPPORTED");model.addAttribute("newModel",modelDefaults);
        return "admin/ai-services";
    }
    @PostMapping("/save") public String save(Authentication auth,@RequestParam Map<String,String> form,RedirectAttributes flash){
        String id=ai.saveService(auth.getName(),form);
        flash.addFlashAttribute("aiMessage","서비스 설정을 저장했습니다. 자동 동기화를 선택했다면 작업 이력에서 진행 상태를 확인하세요.");
        if(Set.of("true","on").contains(form.getOrDefault("enabled","false"))&&!Boolean.TRUE.equals(ai.selected(auth.getName(),id).get("enabled")))
            flash.addFlashAttribute("activationNotice","설정은 저장되었습니다. 연결·인증 또는 모델 생성 테스트가 완료되지 않아 서비스는 비활성 상태로 저장했습니다. 연결 확인 → 모델 활성 및 생성 테스트 → 서비스 활성 순서로 진행해 주세요.");
        return "redirect:/admin/ai-services?serviceId="+id;
    }
    @PostMapping("/{serviceId}/models/save") public String model(Authentication auth,@PathVariable(name="serviceId")String id,@RequestParam Map<String,String> form,RedirectAttributes flash){
        ai.saveModel(auth.getName(),id,form);flash.addFlashAttribute("aiMessage","모델 설정을 저장했습니다.");return "redirect:/admin/ai-services?serviceId="+id;
    }
    @PostMapping("/policy") public String policy(Authentication auth,@RequestParam Map<String,String> form,RedirectAttributes flash){ai.savePolicy(auth.getName(),form);flash.addFlashAttribute("aiMessage","AI 테스트 정책을 저장했습니다.");return "redirect:/admin/ai-services";}
    @PostMapping("/{serviceId}/connection-and-model-sync") public String sync(Authentication auth,@PathVariable(name="serviceId")String id){return redirect(id,ai.start(auth.getName(),id,"SYNC",null,false));}
    @PostMapping("/{serviceId}/models/{modelId}/test-generation") public String generate(Authentication auth,@PathVariable(name="serviceId")String id,@PathVariable(name="modelId")String model,
            @RequestParam(name="confirmGeneration",defaultValue="false")boolean consent){return redirect(id,ai.start(auth.getName(),id,"GENERATION",model,consent));}
    @GetMapping("/{serviceId}/jobs/{jobId}") @ResponseBody public Map<String,Object> status(Authentication auth,@PathVariable(name="serviceId")String id,@PathVariable(name="jobId")String job){return ai.job(auth.getName(),id,job);}
    private String redirect(String id,String job){return "redirect:/admin/ai-services?serviceId="+id+"&jobId="+job;}
}

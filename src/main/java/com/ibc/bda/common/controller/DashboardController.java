package com.ibc.bda.common.controller;

import com.ibc.bda.document.*;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Authentication supplies the user. No dashboard write or approval endpoint exists. */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;
    public DashboardController(DashboardService service){this.service=service;}
    @GetMapping("/summary") public ResponseEntity<?> summary(Authentication a,@RequestParam Map<String,String> f){var data=service.summary(a.getName(),DashboardFilter.from(f));return response(data,data.state());}
    @GetMapping("/my-tasks") public ResponseEntity<?> tasks(Authentication a,@RequestParam Map<String,String> f){var data=service.tasks(a.getName(),DashboardFilter.from(f));return response(data,data.state());}
    @GetMapping("/my-studies") public ResponseEntity<?> studies(Authentication a,@RequestParam Map<String,String> f){var data=service.studies(a.getName(),DashboardFilter.from(f));return response(data,data.state());}
    @GetMapping("/schedules") public ResponseEntity<?> schedules(Authentication a,@RequestParam Map<String,String> f){var data=service.schedules(a.getName(),DashboardFilter.from(f));return response(data,data.state());}
    @GetMapping("/progress") public ResponseEntity<?> progress(Authentication a,@RequestParam Map<String,String> f){var data=service.progress(a.getName(),DashboardFilter.from(f));return response(data,data.state());}
    @GetMapping("/admin/summary") public ResponseEntity<?> admin(Authentication a,@RequestParam Map<String,String> f){var data=service.administration(a.getName(),DashboardFilter.from(f));return response(data,data.state());}
    private static ResponseEntity<?> response(Object data,String state){return ResponseEntity.status(state.equals("ERROR")?503:state.equals("DENIED")?403:200).cacheControl(CacheControl.noStore()).body(data);}
    @ExceptionHandler(DataAccessException.class) public ResponseEntity<?> unavailable(){return ResponseEntity.status(503).cacheControl(CacheControl.noStore()).body(Map.of("state","ERROR","message","현황을 조회하지 못했습니다. 잠시 후 다시 조회하세요."));}
}

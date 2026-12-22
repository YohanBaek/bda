package com.ibc.bda.document;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

/** Presentation filters never carry a user id, role, authorization grant or return URL. */
public record DashboardFilter(String q,String type,String state,String task,String kind,String scope,String range,int days,
        String templates,int taskPage,int studyPage,int schedulePage,int templatePage,int size) {
    public static DashboardFilter from(Map<String,String> input){
        String q=input.getOrDefault("q","").strip();if(q.length()>100)bad();
        return new DashboardFilter(q,choice(input,"type","",Set.of("","MV","SA")),choice(input,"state","",Set.of("","DRAFT","REVIEW","APPROVED")),
            choice(input,"task","",Set.of("","DRAFT","CORRECTION","APPROVAL","WAITING")),choice(input,"kind","",Set.of("","PLAN","REPORT")),
            choice(input,"scope","active",Set.of("active","closed","all")),choice(input,"range","upcoming",Set.of("upcoming","overdue","all")),
            number(input,"days",7,1,90),choice(input,"templates","all",Set.of("all","active","mapping")),
            number(input,"taskPage",1,1,10000),number(input,"studyPage",1,1,10000),number(input,"schedulePage",1,1,10000),number(input,"templatePage",1,1,10000),number(input,"size",10,1,100));
    }
    public String link(String key,String value,String anchor){
        return link(key.isEmpty()?Map.of():Map.of(key,value),anchor);
    }
    public String link(Map<String,String> changes,String anchor){
        var p=new LinkedHashMap<String,String>();p.put("q",q);p.put("type",type);p.put("state",state);p.put("task",task);p.put("kind",kind);p.put("scope",scope);p.put("range",range);p.put("days",String.valueOf(days));p.put("templates",templates);p.put("taskPage",String.valueOf(taskPage));p.put("studyPage",String.valueOf(studyPage));p.put("schedulePage",String.valueOf(schedulePage));p.put("templatePage",String.valueOf(templatePage));p.put("size",String.valueOf(size));
        p.putAll(changes);
        if(changes.keySet().stream().anyMatch(k->!k.endsWith("Page"))){for(String page:List.of("taskPage","studyPage","schedulePage","templatePage"))p.put(page,"1");}
        var uri=UriComponentsBuilder.fromPath("/");p.forEach((k,v)->{if(!v.isEmpty())uri.queryParam(k,v);});if(!anchor.isEmpty())uri.fragment(anchor);return uri.build().encode().toUriString();
    }
    private static String choice(Map<String,String> input,String key,String fallback,Set<String> allowed){String value=input.getOrDefault(key,fallback);if(!allowed.contains(value))bad();return value;}
    private static int number(Map<String,String> input,String key,int fallback,int min,int max){try{int value=Integer.parseInt(input.getOrDefault(key,String.valueOf(fallback)));if(value<min||value>max)bad();return value;}catch(NumberFormatException e){bad();return fallback;}}
    private static void bad(){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"대시보드 검색 조건과 페이지 범위를 확인하세요.");}
}

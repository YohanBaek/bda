package com.ibc.bda.common;

import java.util.*;
import org.springframework.stereotype.Component;

/** Whitelisted SVG symbol names. Legacy font glyphs are rendered using a stable fallback. */
@Component("uiIcons")
public class UiIcons {
    private final Map<String,String> options;
    public UiIcons() {
        var values=new LinkedHashMap<String,String>();
        values.put("grid","격자");values.put("home","대시보드");values.put("users","사용자");
        values.put("menu","메뉴");values.put("key","권한");values.put("code","공통코드");
        values.put("notice","공지");values.put("shield","감사");values.put("history","접속 이력");
        values.put("signature","서명");values.put("lock","비밀번호");
        options=Collections.unmodifiableMap(values);
    }
    public Map<String,String> getOptions(){return options;}
    public String name(String menuId,String stored) {
        if(stored!=null&&options.containsKey(stored))return stored;
        if(menuId==null)return "grid";
        return switch(menuId){
            case "users" -> "users";case "menus" -> "menu";case "permissions" -> "key";
            case "codes" -> "code";case "notices" -> "notice";case "audit-events" -> "shield";
            case "access-logs" -> "history";case "studies","document-templates","document-mappings" -> "signature";case "organizations" -> "users";default -> "grid";
        };
    }
}

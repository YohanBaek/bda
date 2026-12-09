package com.ibc.bda.foundation;

import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class ManagementService {
    private final JdbcTemplate db;
    private final FoundationService foundation;
    public ManagementService(JdbcTemplate db,FoundationService foundation){this.db=db;this.foundation=foundation;}
    public static final Map<String,String> TITLES=Map.of("users","사용자 관리","menus","메뉴 관리","codes","공통코드 관리","notices","공지사항");
    public static final Map<String,String> EXTRA_ROUTES=Map.of("/account/profile","내 정보","/notices","공지사항","/account/signature","내 서명 관리","/account/password","비밀번호 변경","/#account","내 계정 바로가기","/#announcements","공지 바로가기");
    private record Resource(String table,String key,String fields,String search,String order){}
    private Resource resource(String kind){return switch(kind){
        case "users" -> new Resource("users","user_id","user_id,user_name,email,is_active,invitation_pending,must_change_password,row_revision,locked_until,"+UserEmploymentService.FIELDS,"user_id,user_name,email,department_name,team_name,job_duty","user_id");
        case "menus" -> new Resource("system_menus","menu_id","*","menu_group,menu_name,menu_url","sort_order,menu_id");
        case "codes" -> new Resource("system_codes","code_id","*","group_code,group_name,code_value,code_name","group_code,sort_order,code_value");
        case "notices" -> new Resource("system_notices","notice_id","*","title,content","is_pinned DESC,created_at DESC,notice_id");
        default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    };}
    public record Page(List<Map<String,Object>> rows,long total,int page,long pages){}
    private static String term(String value){if(value==null)return "";if(value.length()>100)FoundationService.bad("검색어는 100자 이하입니다.");return "%"+value.toLowerCase(Locale.ROOT).replace("!","!!").replace("%","!%").replace("_","!_")+"%";}
    public Page list(String actor,String kind,String q,String status,int requested){
        foundation.require(actor,kind,"VIEW");var r=resource(kind);StringBuilder where=new StringBuilder(" WHERE 1=1");var args=new ArrayList<Object>();
        if(!q.isBlank()){var conditions=new ArrayList<String>();if(kind.equals("users")){conditions.add("EXISTS(SELECT 1 FROM system_codes hr WHERE (hr.code_id=users.department_code_id OR hr.code_id=users.position_code_id OR hr.code_id=users.grade_code_id) AND LOWER(hr.code_name) LIKE ? ESCAPE '!')");args.add(term(q));}for(String field:r.search.split(",")){conditions.add("LOWER("+field+") LIKE ? ESCAPE '!'");args.add(term(q));}where.append(" AND ("+String.join(" OR ",conditions)+")");}
        if(!status.isBlank()){if(!Set.of("active","inactive","resigned","employed").contains(status))FoundationService.bad("잘못된 상태 조건입니다.");if(kind.equals("users")&&Set.of("resigned","employed").contains(status)){where.append(" AND is_resigned=?");args.add(status.equals("resigned"));}else {if(!Set.of("active","inactive").contains(status))FoundationService.bad("상태를 확인하세요.");where.append(" AND is_active=?");args.add(status.equals("active"));}}
        long total=db.queryForObject("SELECT COUNT(*) FROM "+r.table+where,Long.class,args.toArray());long pages=Math.max(1,(total+24)/25);int page=(int)Math.min(Math.max(0,requested),Math.min(pages-1,1000000));
        args.add(25);args.add(page*25);var rows=db.queryForList("SELECT "+r.fields+" FROM "+r.table+where+" ORDER BY "+r.order+" LIMIT ? OFFSET ?",args.toArray());
        if(kind.equals("users")){
            var ids=new LinkedHashSet<Object>();for(var row:rows)for(String field:List.of("department_code_id","position_code_id","grade_code_id"))if(row.get(field)!=null)ids.add(row.get(field));
            var names=new HashMap<Object,Object>();if(!ids.isEmpty())for(var code:db.queryForList("SELECT code_id,code_name FROM system_codes WHERE code_id IN ("+String.join(",",Collections.nCopies(ids.size(),"?"))+")",ids.toArray()))names.put(code.get("code_id"),code.get("code_name"));
            for(var row:rows){row.put("roles",foundation.roles((String)row.get("user_id")));row.put("position_name",names.getOrDefault(row.get("position_code_id"),""));row.put("grade_name",names.getOrDefault(row.get("grade_code_id"),""));if(row.get("department_code_id")!=null)row.put("department_name",names.getOrDefault(row.get("department_code_id"),row.get("department_name")));}
        }
        if(kind.equals("notices")){var published=foundation.notices().stream().map(n->(String)n.get("notice_id")).collect(java.util.stream.Collectors.toSet());rows.forEach(row->{row.put("author_name",foundation.account((String)row.get("author_id")).get("user_name"));row.put("published",published.contains((String)row.get("notice_id")));});}
        return new Page(rows,total,page,pages);
    }
    public Map<String,Object> form(String actor,String kind,String id){
        foundation.require(actor,kind,"WRITE");var r=resource(kind);
        if(id!=null){var rows=db.queryForList("SELECT "+r.fields+" FROM "+r.table+" WHERE "+r.key+"=?",id);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);var row=rows.get(0);if(kind.equals("users"))row.put("roles",foundation.roles(id));return row;}
        var row=new HashMap<String,Object>();
        for(String key:List.of("user_id","user_name","email","locked_until","menu_id","menu_name","menu_url","required_role","code_id","group_code","group_name","code_value","code_name","notice_id","title","content","end_date"))row.put(key,null);
        row.put("is_resigned",false);for(String key:UserEmploymentService.FIELDS.split(","))if(!key.equals("is_resigned"))row.put(key,null);row.put("is_active",true);row.put("row_revision",0);row.put("sort_order",0);row.put("roles",List.of("USER"));row.put("is_pinned",false);row.put("is_popup",false);row.put("start_date",LocalDate.now(ZoneId.of("Asia/Seoul")));row.put("menu_group","업무 바로가기");row.put("icon","◫");return row;
    }
    @Transactional public void saveMenu(String actor,String menu,String name,String group,String icon,String url,int order,boolean active,boolean create,long rev,String reason){
        db.queryForList("SELECT lock_id FROM management_lock WHERE lock_id=1 FOR UPDATE");foundation.require(actor,"menus","WRITE");
        reason=FoundationService.registrationReason(create,reason);
        FoundationService.checkOrder(order);name=FoundationService.text(name,80,"메뉴명");group=FoundationService.text(group,40,"메뉴 그룹");icon=FoundationService.text(icon,20,"아이콘");
        if(create){
            if(!EXTRA_ROUTES.containsKey(url))FoundationService.bad("구현된 내부 경로만 등록할 수 있습니다.");menu=FoundationService.id().replace("-","").substring(0,30);
            db.update("INSERT INTO system_menus(menu_id,menu_name,menu_url,required_role,sort_order,is_active,menu_group,icon) VALUES(?,?,?,'AUTHENTICATED',?,?,?,?)",menu,name,url,order,active,group,icon);
        }else{
            var old=db.queryForMap("SELECT * FROM system_menus WHERE menu_id=?",menu);foundation.requireStatusPermission(actor,"menus",active,old.get("is_active"));
            if(FoundationService.DOCUMENT_AUTOMATION_MENUS.contains(menu)&&!group.equals("문서 자동화 관리"))FoundationService.bad("문서 자동화 메뉴는 '문서 자동화 관리' 그룹으로 관리하세요.");
            if(FoundationService.SYSTEM_MENUS.contains(menu)&&!old.get("menu_url").equals(url))FoundationService.bad("시스템 메뉴의 고정 경로는 변경할 수 없습니다.");
            if(!FoundationService.SYSTEM_MENUS.contains(menu)&&!EXTRA_ROUTES.containsKey(url))FoundationService.bad("허용되지 않은 경로입니다.");
            if(Set.of("users","menus","permissions").contains(menu)&&!active)FoundationService.bad("핵심 운영 메뉴는 비활성화할 수 없습니다.");
            if(db.update("UPDATE system_menus SET menu_name=?,menu_group=?,icon=?,menu_url=?,sort_order=?,is_active=?,row_revision=row_revision+1 WHERE menu_id=? AND row_revision=?",name,group,icon,url,order,active,menu,rev)!=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"메뉴가 변경되었습니다. 새로고침하세요.");
        }
        foundation.audit(actor,"MENU_SAVE","MENU",menu,"메뉴 등록/수정; revision="+rev,reason);
    }
    public Page access(String actor,LocalDate from,LocalDate to,String user,String event,String result,int requested){
        foundation.require(actor,"access-logs","VIEW");
        if(from==null||to==null||from.isAfter(to)||from.getYear()<1900||to.getYear()>9998)FoundationService.bad("조회 기간을 확인하세요.");
        if(!event.isBlank()&&!Set.of("LOGIN_SUCCESS","LOGIN_FAILURE","LOGOUT","MENU_ACCESS","REAUTH_SUCCESS","REAUTH_FAILURE").contains(event))FoundationService.bad("이벤트 조건을 확인하세요.");
        if(!result.isBlank()&&!Set.of("SUCCESS","FAILURE","DENIED","REDIRECT","ERROR").contains(result))FoundationService.bad("결과 조건을 확인하세요.");
        var start=from.atStartOfDay(ZoneId.of("Asia/Seoul")).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();var end=to.plusDays(1).atStartOfDay(ZoneId.of("Asia/Seoul")).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        StringBuilder where=new StringBuilder(" WHERE l.created_at>=? AND l.created_at<?");var args=new ArrayList<Object>(List.of(start,end));
        if(!user.isBlank()){where.append(" AND (LOWER(l.user_id) LIKE ? ESCAPE '!' OR LOWER(u.user_name) LIKE ? ESCAPE '!')");args.add(term(user));args.add(term(user));}
        if(!event.isBlank()){where.append(" AND l.event_type=?");args.add(event);}if(!result.isBlank()){where.append(" AND l.result=?");args.add(result);}
        String join=" FROM system_access_logs l LEFT JOIN users u ON u.user_id=l.user_id";long total=db.queryForObject("SELECT COUNT(*)"+join+where,Long.class,args.toArray());long pages=Math.max(1,(total+24)/25);int page=(int)Math.min(Math.max(0,requested),Math.min(pages-1,1000000));args.add(25);args.add(page*25);
        var rows=db.query("SELECT l.*,u.user_name"+join+where+" ORDER BY l.created_at DESC,l.log_id DESC LIMIT ? OFFSET ?",(rs,n)->{var row=new org.springframework.jdbc.core.ColumnMapRowMapper().mapRow(rs,n);var time=rs.getObject("created_at",LocalDateTime.class);row.put("kst_time",time.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZoneId.of("Asia/Seoul")).toLocalDateTime());return row;},args.toArray());return new Page(rows,total,page,pages);
    }
}


package com.ibc.bda.foundation;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Component
public class AccountEmail {
    private final TemplateEngine templates;
    public AccountEmail(TemplateEngine templates){this.templates=templates;}
    public record Body(String plain,String html) {}
    public Body render(String name,String user,String link,boolean reset,LocalDateTime dateUtc) {
        String duration=reset?"30분":"24시간";
        String title=reset?"BDA 시스템 비밀번호 초기화 안내":"BDA 시스템 사용자 등록 안내";
        String introduction=reset?"비밀번호 초기화가 요청되었습니다. 아래 버튼을 눌러 새 비밀번호를 설정해 주세요.":"BDA 시스템에 사용자 계정이 등록되었습니다. 아래 정보를 확인한 후 비밀번호를 설정해 주세요.";
        var date=dateUtc.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZoneId.of("Asia/Seoul"));
        var context=new Context(Locale.KOREAN);
        context.setVariable("name",name);context.setVariable("userId",user);context.setVariable("link",link);
        context.setVariable("title",title);context.setVariable("introduction",introduction);context.setVariable("duration",duration);
        context.setVariable("dateLabel",reset?"요청일":"등록일");context.setVariable("date",date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))+" (한국 시간)");
        context.setVariable("button",reset?"비밀번호 변경하기":"비밀번호 설정하기");context.setVariable("reset",reset);context.setVariable("year",date.getYear());
        String plain=title+"\n\n안녕하세요, "+name+" 님.\n"+introduction+"\n사용자 ID: "+user+"\n"+
            "비밀번호 변경: "+link+"\n링크는 "+duration+" 동안 한 번 사용할 수 있습니다.\n본인이 요청하지 않았다면 시스템 관리자에게 문의하세요.\n"+
            (reset?"링크로 변경을 완료하기 전까지 기존 비밀번호는 유지됩니다.\n":"")+"\n본 메일은 시스템에서 자동 발송되며 회신되지 않습니다.\nInvites Biocore · Invites Ecosystem";
        return new Body(plain,templates.process("mail/account-notification",context));
    }
}

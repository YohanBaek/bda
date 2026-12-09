package com.ibc.bda.signature;
import java.awt.image.BufferedImage;
import java.io.*;
import java.security.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.ibc.bda.foundation.FoundationService;
@Service
public class SignatureService {
    private final JdbcTemplate db;
    private final FoundationService foundation;
    public SignatureService(JdbcTemplate db,FoundationService foundation) {
        this.db=db;
        this.foundation=foundation;
    }
    private long eligible(String user) {
        var u=foundation.account(user);
        if(!(Boolean)u.get("is_active") || (Boolean)u.get("must_change_password"))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return ((Number)u.get("auth_epoch")).longValue();
    }
    public List<Map<String,Object>> history(String user) {
        eligible(user);
        return db.queryForList("SELECT signature_id,signature_version,sha256,width_px,height_px,state,reason,created_at FROM user_signature_versions WHERE user_id=? ORDER BY signature_version DESC",user);
    }
    public byte[] image(String user,String id) {
        eligible(user);
        var rows=db.queryForList("SELECT image_data FROM user_signature_versions WHERE user_id=? AND signature_id=?",user,id);
        if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return (byte[])rows.get(0).get("image_data");
    }
    @Transactional public void save(String user,String currentPassword,long expectedRevision,byte[] bytes,String reason) {
        long epoch=eligible(user);
        foundation.checkPassword(user,currentPassword);
        reason=FoundationService.registrationReason(db.queryForObject("SELECT COUNT(*) FROM user_signature_versions WHERE user_id=?",Integer.class,user)==0,reason);
        byte[] png=normalize(bytes);
        int changed=db.update("UPDATE users SET signature_revision=signature_revision+1 WHERE user_id=? AND signature_revision=? AND auth_epoch=? AND is_active=TRUE AND must_change_password=FALSE",user,expectedRevision,epoch);
        if(changed!=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"서명 정보가 변경되었습니다. 새로고침하세요.");
        db.update("UPDATE user_signature_versions SET state='REPLACED' WHERE user_id=? AND state='ACTIVE'",user);
        String id=FoundationService.id();
        try {
            var img=ImageIO.read(new ByteArrayInputStream(png));
            String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png));
            db.update("INSERT INTO user_signature_versions(signature_id,user_id,signature_version,image_data,sha256,width_px,height_px,state,reason) VALUES(?,?,?,?,?,?,?,'ACTIVE',?)",id,user,expectedRevision+1,png,hash,img.getWidth(),img.getHeight(),reason);
            foundation.audit(user,"SIGNATURE_REGISTER","SIGNATURE",id,"서명 버전="+(expectedRevision+1)+"; SHA-256="+hash,reason);
        }
        catch(IOException|NoSuchAlgorithmException e) {
            throw new IllegalStateException("서명 저장에 실패했습니다.",e);
        }
    }
    @Transactional public void revoke(String user,String currentPassword,long expectedRevision,String reason) {
        long epoch=eligible(user);
        foundation.checkPassword(user,currentPassword);
        reason=FoundationService.text(reason,300,"철회 사유");
        if(db.update("UPDATE users SET signature_revision=signature_revision+1 WHERE user_id=? AND signature_revision=? AND auth_epoch=? AND is_active=TRUE AND must_change_password=FALSE",user,expectedRevision,epoch)!=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"서명 정보가 변경되었습니다.");
        var active=db.queryForList("SELECT signature_id FROM user_signature_versions WHERE user_id=? AND state='ACTIVE'",user);
        if(active.size()!=1)FoundationService.bad("철회할 활성 서명이 없습니다.");
        db.update("UPDATE user_signature_versions SET state='REVOKED' WHERE user_id=? AND state='ACTIVE'",user);
        foundation.audit(user,"SIGNATURE_REVOKE","SIGNATURE",(String)active.get(0).get("signature_id"),"활성 서명 철회; 기존 버전 보존",reason);
    }
    public static byte[] normalize(byte[] bytes) {
        if(bytes==null||bytes.length==0||bytes.length>300*1024)FoundationService.bad("PNG 파일은 300KB 이하로 등록하세요.");
        byte[] magic= {
            (byte)137,80,78,71,13,10,26,10
        }
        ;
        if(bytes.length<8 || !Arrays.equals(magic,Arrays.copyOf(bytes,8)))FoundationService.bad("실제 PNG 이미지만 등록할 수 있습니다.");
        try(ImageInputStream input=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers=ImageIO.getImageReaders(input);
            if(!readers.hasNext())throw new IOException();
            var reader=readers.next();
            try {
                reader.setInput(input,true,true);
                int w=reader.getWidth(0),h=reader.getHeight(0);
                if(w<40||h<20||w>1600||h>800||(long)w*h>800000)FoundationService.bad("서명 크기는 40×20 이상, 1600×800 이하, 총 80만 픽셀 이하입니다.");
                BufferedImage img=reader.read(0);
                int ink=0;
                for(int y=0;y<h;y++)for(int x=0;x<w;x++) {
                    int p=img.getRGB(x,y);
                    int alpha=(p>>>24)&255;
                    int brightness=(((p>>>16)&255)+((p>>>8)&255)+(p&255))/3;
                    if(alpha>32&&brightness<220)ink++;
                }
                if(ink<20)FoundationService.bad("빈 서명은 등록할 수 없습니다.");
                var output=new ByteArrayOutputStream();
                ImageIO.write(img,"png",output);
                if(output.size()>300*1024)FoundationService.bad("정규화된 이미지 용량이 제한을 초과합니다.");
                return output.toByteArray();
            }
            finally {
                reader.dispose();
            }
        }
        catch(IOException e) {
            FoundationService.bad("손상된 PNG 이미지입니다.");
            return null;
        }
    }
}

package db.migration;

import java.sql.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import tools.jackson.databind.json.JsonMapper;

/** Adds selectable HR codes; never renames/reactivates existing codes or assigns a default department. */
public class V38__user_employment_codes extends BaseJavaMigration {
    @Override @SuppressWarnings("unchecked") public void migrate(Context context)throws Exception {
        Connection c=context.getConnection();Map<String,Object> seed;
        try(var in=getClass().getResourceAsStream("/db/catalog/user-employment-codes-v1.json")){
            if(in==null)throw new IllegalStateException("HR code seed missing");seed=JsonMapper.builder().build().readValue(in,Map.class);
        }
        try(var s=c.createStatement()){
            s.execute("ALTER TABLE users ADD COLUMN department_code_id VARCHAR(36) NULL");
            s.execute("ALTER TABLE users ADD CONSTRAINT fk_user_department_code FOREIGN KEY(department_code_id) REFERENCES system_codes(code_id)");
        }
        for(var group:(List<Map<String,Object>>)seed.get("groups")){
            String key=group.get("group").toString(),groupName=group.get("name").toString();
            try(var q=c.prepareStatement("SELECT group_name FROM system_codes WHERE group_code=? ORDER BY sort_order,code_id")){
                q.setString(1,key);try(var r=q.executeQuery()){if(r.next())groupName=r.getString(1);}
            }
            int order=0;
            for(var item:(List<Map<String,Object>>)group.get("items")){
                order+=10;String value=item.get("value").toString(),name=item.get("name").toString();
                // A locally registered label already satisfies the choice, even if disabled or differently coded.
                if(exists(c,"SELECT COUNT(*) FROM system_codes WHERE group_code=? AND code_name=?",key,name))continue;
                String available=value;int suffix=0;
                while(exists(c,"SELECT COUNT(*) FROM system_codes WHERE group_code=? AND code_value=?",key,available))available="BDA"+(++suffix==1?"":suffix)+"_"+value;
                String id=UUID.nameUUIDFromBytes(("bda:hr-code:"+key+":"+available).getBytes(StandardCharsets.UTF_8)).toString();
                try(var insert=c.prepareStatement("INSERT INTO system_codes(code_id,group_code,group_name,code_value,code_name,sort_order,is_active) VALUES(?,?,?,?,?,?,TRUE)")){
                    insert.setString(1,id);insert.setString(2,key);insert.setString(3,groupName);insert.setString(4,available);insert.setString(5,name);insert.setInt(6,order);insert.executeUpdate();
                }
            }
        }
        try(var s=c.createStatement()){
            // Match only a unique legacy department label. All original user columns remain unchanged.
            s.executeUpdate("UPDATE users SET department_code_id=(SELECT MIN(code_id) FROM system_codes c WHERE c.group_code='USER_DEPARTMENT' AND c.code_name=users.department_name) WHERE department_code_id IS NULL AND department_name<>'' AND (SELECT COUNT(*) FROM system_codes c WHERE c.group_code='USER_DEPARTMENT' AND c.code_name=users.department_name)=1");
        }
    }
    private static boolean exists(Connection c,String sql,String first,String second)throws SQLException{
        try(var q=c.prepareStatement(sql)){q.setString(1,first);q.setString(2,second);try(var r=q.executeQuery()){r.next();return r.getLong(1)>0;}}
    }
}

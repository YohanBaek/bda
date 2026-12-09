package com.ibc.bda.document;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/** Initial allocation only. Persist the allocated UUID and allocation key across all renames. */
public final class StableFieldIdentity {
    private static final UUID NAMESPACE=UUID.fromString("52d5aaac-0034-520b-aa4e-f5a81013ed44");
    private StableFieldIdentity() {}
    public static String namespaceId(){return NAMESPACE.toString();}
    public static String allocation(String initialFieldKey){
        if(initialFieldKey==null||initialFieldKey.isBlank()||initialFieldKey.length()>100||!initialFieldKey.equals(initialFieldKey.strip()))throw new IllegalArgumentException("Invalid initial field identity");
        return "semantic:"+initialFieldKey;
    }
    public static String id(String initialFieldKey){return uuid(NAMESPACE,allocation(initialFieldKey)).toString();}
    public static UUID uuid(UUID namespace,String allocation){
        try{
            MessageDigest digest=MessageDigest.getInstance("SHA-1");
            digest.update(ByteBuffer.allocate(16).putLong(namespace.getMostSignificantBits()).putLong(namespace.getLeastSignificantBits()).array());
            byte[] hash=digest.digest(allocation.getBytes(StandardCharsets.UTF_8));
            hash[6]=(byte)((hash[6]&0x0f)|0x50);hash[8]=(byte)((hash[8]&0x3f)|0x80);
            ByteBuffer bytes=ByteBuffer.wrap(hash);return new UUID(bytes.getLong(),bytes.getLong());
        }catch(NoSuchAlgorithmException e){throw new IllegalStateException("UUID allocation digest unavailable",e);}
    }
}

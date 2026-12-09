package com.ibc.bda.ai;

import java.nio.file.*;
import java.nio.file.attribute.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;

/** Persistent fallback for direct credentials, kept outside the DB and excluded from source control. */
final class AiLocalKeyStore {
    private AiLocalKeyStore(){}
    static synchronized byte[] load(Path path,boolean create)throws Exception{
        path=path.toAbsolutePath().normalize();Path directory=path.getParent();
        if(!Files.exists(directory)){if(!create)throw new IllegalStateException();Files.createDirectories(directory);restrict(directory,true);}
        if(Files.isSymbolicLink(directory)||Files.isSymbolicLink(path))throw new IllegalStateException();
        Path lockFile=directory.resolve(".ai-key.lock");
        try(var channel=FileChannel.open(lockFile,StandardOpenOption.CREATE,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);var ignored=channel.lock()){
            restrict(lockFile,false);
            if(!Files.exists(path)){
                if(!create)throw new IllegalStateException();
                byte[] key=new byte[32];new SecureRandom().nextBytes(key);
                Path temporary=Files.createTempFile(directory,".ai-key-",".tmp");
                try{restrict(temporary,false);Files.writeString(temporary,Base64.getEncoder().encodeToString(key),StandardCharsets.US_ASCII);Files.move(temporary,path,StandardCopyOption.ATOMIC_MOVE);}finally{Files.deleteIfExists(temporary);}
            }
            if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)||Files.size(path)>512)throw new IllegalStateException();
            restrict(path,false);byte[] decoded=Base64.getDecoder().decode(Files.readString(path,StandardCharsets.US_ASCII).trim());
            if(decoded.length!=32)throw new IllegalStateException();return decoded;
        }
    }
    private static void restrict(Path path,boolean directory)throws Exception{
        var posix=Files.getFileAttributeView(path,PosixFileAttributeView.class,LinkOption.NOFOLLOW_LINKS);
        if(posix!=null){posix.setPermissions(PosixFilePermissions.fromString(directory?"rwx------":"rw-------"));return;}
        var acl=Files.getFileAttributeView(path,AclFileAttributeView.class,LinkOption.NOFOLLOW_LINKS);
        if(acl==null)throw new IllegalStateException();
        var owner=Files.getOwner(path,LinkOption.NOFOLLOW_LINKS);
        var entry=AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(owner).setPermissions(EnumSet.allOf(AclEntryPermission.class));
        if(directory)entry.setFlags(AclEntryFlag.FILE_INHERIT,AclEntryFlag.DIRECTORY_INHERIT);
        acl.setAcl(List.of(entry.build()));
    }
}

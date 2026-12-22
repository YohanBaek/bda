package com.ibc.bda.document;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class DocumentVersions {
    private DocumentVersions(){}
    public static String validate(String label) {
        String value=Objects.toString(label,"").trim();
        if(!value.matches("[0-9]{1,4}")||Integer.parseInt(value)==0)
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"문서 버전은 01, 02와 같은 1~9999 범위의 숫자로 입력하세요.");
        return value;
    }
    public static String label(Map<String,?> document) {
        return Objects.toString(document.get("version_label"),Objects.toString(document.get("version_no"),""));
    }
}
